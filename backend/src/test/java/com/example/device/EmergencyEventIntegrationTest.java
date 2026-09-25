package com.example.device;

import com.example.device.common.BusinessException;
import com.example.device.common.EmergencyConstants;
import com.example.device.dto.EmergencyEventCreateRequest;
import com.example.device.dto.ManualChangeResult;
import com.example.device.entity.Device;
import com.example.device.entity.EmergencyDevice;
import com.example.device.entity.EmergencyEvent;
import com.example.device.entity.WindowChangeLog;
import com.example.device.entity.WindowGroup;
import com.example.device.mapper.DeviceMapper;
import com.example.device.mapper.EmergencyDeviceMapper;
import com.example.device.mapper.EmergencyEventMapper;
import com.example.device.mapper.WindowChangeLogMapper;
import com.example.device.mapper.WindowGroupMapper;
import com.example.device.service.DeviceService;
import com.example.device.service.EmergencyEventService;
import com.example.device.service.WindowChangeLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 窗口停办应急接管功能验收测试：
 * 状态机、逐台快照、离线未接管、启用原子性、并发只生效一次、
 * 回切冲突保留与确认完成、事件期间人工调整不静默覆盖快照。
 */
@SpringBootTest
@EnableAutoConfiguration(exclude = RedisRepositoriesAutoConfiguration.class)
@Import(TestRedisConfig.class)
class EmergencyEventIntegrationTest {

    @Autowired
    private EmergencyEventService emergencyEventService;

    @Autowired
    private WindowChangeLogService windowChangeLogService;

    @Autowired
    private DeviceService deviceService;

    @Autowired
    private WindowGroupMapper windowGroupMapper;

    @Autowired
    private DeviceMapper deviceMapper;

    @Autowired
    private WindowChangeLogMapper windowChangeLogMapper;

    @Autowired
    private EmergencyEventMapper emergencyEventMapper;

    @Autowired
    private EmergencyDeviceMapper emergencyDeviceMapper;

    // Redis 由 TestRedisConfig 提供桩件，测试不依赖真实 Redis

    private Long stopGroupId;
    private Long backupGroupId;
    private Long otherGroupId;

    @BeforeEach
    void setUp() {
        // 清理（单测内存库）
        windowChangeLogMapper.delete(null);
        emergencyDeviceMapper.delete(null);
        emergencyEventMapper.delete(null);
        deviceMapper.delete(null);
        windowGroupMapper.delete(null);

        stopGroupId = createGroup("停办测试组", "STOP_G", 1);
        backupGroupId = createGroup("备用测试组", "BACKUP_G", 1);
        otherGroupId = createGroup("其他组", "OTHER_G", 1);

        createDevice("T-001", "设备1", stopGroupId, 1);
        createDevice("T-002", "设备2", stopGroupId, 1);
        createDevice("T-003", "设备3-离线", stopGroupId, 0);
    }

    // ===================== 创建校验 =====================

    @Test
    void create_rejectsSameGroupAndDisabledBackup() {
        EmergencyEventCreateRequest req = baseRequest(stopGroupId, stopGroupId);
        assertThrows(BusinessException.class, () -> emergencyEventService.createEvent(req));

        Long disabledId = createGroup("停用备用组", "DISABLED_G", 0);
        assertThrows(BusinessException.class,
                () -> emergencyEventService.createEvent(baseRequest(stopGroupId, disabledId)));
    }

    // ===================== 启用：逐台接管 + 离线清单 + 快照 =====================

    @Test
    void activate_movesOnlineDevices_snapshotsOffline_writesLogsAndSnapshotNames() {
        EmergencyEvent event = emergencyEventService.createEvent(baseRequest(stopGroupId, backupGroupId));

        EmergencyEvent activated = emergencyEventService.activate(event.getId(), "zhangsan");
        assertEquals(EmergencyConstants.STATUS_ACTIVE, activated.getStatus());
        assertEquals(2, activated.getTakeoverCount());
        assertEquals(1, activated.getNotTakeoverCount());
        assertNotNull(activated.getActivatedAt());

        List<Device> devices = deviceMapper.selectList(null);
        Device online1 = findDevice(devices, "T-001");
        Device online2 = findDevice(devices, "T-002");
        Device offline = findDevice(devices, "T-003");
        assertEquals(backupGroupId, online1.getWindowGroupId());
        assertEquals(backupGroupId, online2.getWindowGroupId());
        // 离线设备不得迁移
        assertEquals(stopGroupId, offline.getWindowGroupId());

        List<EmergencyDevice> snapshots = emergencyEventService.getEventDevices(event.getId());
        assertEquals(3, snapshots.size());
        assertEquals(2, countResult(snapshots, EmergencyConstants.RESULT_TAKEOVER));
        assertEquals(1, countResult(snapshots, EmergencyConstants.RESULT_NOT_TAKEOVER));
        EmergencyDevice snap1 = snapshots.stream().filter(s -> "T-001".equals(s.getDeviceCode())).findFirst().get();
        assertEquals(stopGroupId, snap1.getOriginGroupId());
        assertEquals("停办测试组", snap1.getOriginGroupName());
        assertEquals(backupGroupId, snap1.getBackupGroupId());
        assertEquals("备用测试组", snap1.getBackupGroupName());

        // 台账：两条应急接管记录，类型与事件归属清晰
        List<WindowChangeLog> logs = windowChangeLogService.getLogs(java.util.Map.of());
        long takeoverLogs = logs.stream()
                .filter(l -> EmergencyConstants.TYPE_EMERGENCY_TAKEOVER.equals(l.getChangeType())
                        && event.getEventNo().equals(l.getEmergencyEventNo()))
                .count();
        assertEquals(2, takeoverLogs);
    }

    // ===================== 重复/并发启用只生效一次 =====================

    @Test
    void duplicateActivate_rejected() {
        EmergencyEvent event = emergencyEventService.createEvent(baseRequest(stopGroupId, backupGroupId));
        emergencyEventService.activate(event.getId(), "zhangsan");
        assertThrows(BusinessException.class, () -> emergencyEventService.activate(event.getId(), "lisi"));
    }

    @Test
    void concurrentActivate_onlyOneSucceeds() throws InterruptedException {
        EmergencyEvent event = emergencyEventService.createEvent(baseRequest(stopGroupId, backupGroupId));
        int threads = 2;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger failure = new AtomicInteger();
        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    emergencyEventService.activate(event.getId(), "concurrent");
                    success.incrementAndGet();
                } catch (Exception e) {
                    failure.incrementAndGet();
                }
            });
        }
        start.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS));
        assertEquals(1, success.get());
        assertEquals(threads - 1, failure.get());
        // 设备只被迁移一次，仍在备用分组（无重复台账）
        long takeLogs = windowChangeLogService.getLogs(java.util.Map.of()).stream()
                .filter(l -> EmergencyConstants.TYPE_EMERGENCY_TAKEOVER.equals(l.getChangeType())).count();
        assertEquals(2, takeLogs);
    }

    // ===================== 启用原子性：失败不留中间状态 =====================

    @Test
    void activate_whenBackupDisabled_rejectedWholeTransaction() {
        EmergencyEvent event = emergencyEventService.createEvent(baseRequest(stopGroupId, backupGroupId));
        WindowGroup backup = windowGroupMapper.selectById(backupGroupId);
        backup.setStatus(0);
        windowGroupMapper.updateById(backup);

        assertThrows(BusinessException.class,
                () -> emergencyEventService.activate(event.getId(), "zhangsan"));

        EmergencyEvent reloaded = emergencyEventService.getById(event.getId());
        assertEquals(EmergencyConstants.STATUS_PENDING, reloaded.getStatus());
        assertEquals(0, reloaded.getTakeoverCount());
        // 无设备被迁移、无快照、无台账
        deviceMapper.selectList(null).forEach(d -> {
            if (List.of("T-001", "T-002", "T-003").contains(d.getDeviceCode())) {
                assertEquals(stopGroupId, d.getWindowGroupId());
            }
        });
        assertEquals(0, emergencyEventService.getEventDevices(event.getId()).size());
        assertEquals(0, windowChangeLogService.getLogs(java.util.Map.of()).size());
    }

    @Test
    void activate_whenNoOnlineDevice_rejected() {
        Long emptyGroup = createGroup("空组", "EMPTY_G", 1);
        EmergencyEvent event = emergencyEventService.createEvent(baseRequest(emptyGroup, backupGroupId));
        assertThrows(BusinessException.class,
                () -> emergencyEventService.activate(event.getId(), "zhangsan"));
        assertEquals(EmergencyConstants.STATUS_PENDING, emergencyEventService.getById(event.getId()).getStatus());
    }

    // ===================== 同一设备不能被两个进行中事件接管 =====================

    @Test
    void secondActiveEvent_cannotTakeOverSameDevices() {
        EmergencyEvent first = emergencyEventService.createEvent(baseRequest(stopGroupId, backupGroupId));
        emergencyEventService.activate(first.getId(), "zhangsan");

        // 备用组此刻承载被接管设备；再以备用组为停办组启用第二个事件，必须拒绝
        EmergencyEvent second = emergencyEventService.createEvent(baseRequest(backupGroupId, otherGroupId));
        assertThrows(BusinessException.class, () -> emergencyEventService.activate(second.getId(), "lisi"));
        assertEquals(EmergencyConstants.STATUS_PENDING, emergencyEventService.getById(second.getId()).getStatus());
    }

    // ===================== 无冲突回切 + 完成态不可逆 =====================

    @Test
    void rollback_restoresDevices_andCompletesEvent() {
        EmergencyEvent event = emergencyEventService.createEvent(baseRequest(stopGroupId, backupGroupId));
        emergencyEventService.activate(event.getId(), "zhangsan");

        EmergencyEvent rolled = emergencyEventService.rollback(event.getId(), "zhangsan");
        assertEquals(EmergencyConstants.STATUS_COMPLETED, rolled.getStatus());
        assertEquals(2, rolled.getRestoredCount());
        assertEquals(0, rolled.getConflictCount());
        assertNotNull(rolled.getCompletedAt());

        assertEquals(stopGroupId, findDevice(deviceMapper.selectList(null), "T-001").getWindowGroupId());
        assertEquals(stopGroupId, findDevice(deviceMapper.selectList(null), "T-002").getWindowGroupId());

        List<EmergencyDevice> snapshots = emergencyEventService.getEventDevices(event.getId());
        assertEquals(2, countResult(snapshots, EmergencyConstants.RESULT_RESTORED));
        assertEquals(1, countResult(snapshots, EmergencyConstants.RESULT_NOT_TAKEOVER));
        long rollbackLogs = windowChangeLogService.getLogs(java.util.Map.of()).stream()
                .filter(l -> EmergencyConstants.TYPE_EMERGENCY_ROLLBACK.equals(l.getChangeType())).count();
        assertEquals(2, rollbackLogs);

        // 已完成事件不得再次启用或回切
        assertThrows(BusinessException.class, () -> emergencyEventService.activate(event.getId(), "x"));
        assertThrows(BusinessException.class, () -> emergencyEventService.rollback(event.getId(), "x"));
        // 历史仍可查
        assertEquals(3, emergencyEventService.getEventDevices(event.getId()).size());
    }

    // ===================== 冲突回切：人工调整保留 + 必须确认才能完成 =====================

    @Test
    void rollback_withManualChange_conflictsAndRequiresConfirmation() {
        EmergencyEvent event = emergencyEventService.createEvent(baseRequest(stopGroupId, backupGroupId));
        emergencyEventService.activate(event.getId(), "zhangsan");

        Device d1 = findDevice(deviceMapper.selectList(null), "T-001");

        // 事件期间人工调整：未确认前拒绝，不静默执行
        ManualChangeResult firstAttempt = windowChangeLogService.changeWindowGroup(
                d1.getId(), otherGroupId, "临时业务需要", "wangwu", false);
        assertFalse(firstAttempt.getSuccess());
        assertTrue(firstAttempt.getNeedConfirm());
        assertEquals(backupGroupId, findDevice(deviceMapper.selectList(null), "T-001").getWindowGroupId());

        // 显式确认后执行人工调整，台账标记 MANUAL_EVENT；快照不被修改
        ManualChangeResult forced = windowChangeLogService.changeWindowGroup(
                d1.getId(), otherGroupId, "临时业务需要", "wangwu", true);
        assertTrue(forced.getSuccess());
        assertEquals(otherGroupId, findDevice(deviceMapper.selectList(null), "T-001").getWindowGroupId());
        EmergencyDevice snap1 = emergencyEventService.getEventDevices(event.getId()).stream()
                .filter(s -> "T-001".equals(s.getDeviceCode())).findFirst().get();
        assertEquals(stopGroupId, snap1.getOriginGroupId());
        assertEquals("停办测试组", snap1.getOriginGroupName());

        WindowChangeLog manualLog = windowChangeLogService.getLogs(java.util.Map.of()).stream()
                .filter(l -> EmergencyConstants.TYPE_MANUAL_EVENT.equals(l.getChangeType())).findFirst().get();
        assertEquals(event.getEventNo(), manualLog.getEmergencyEventNo());

        // 回切：T-002 恢复，T-001 冲突保留现状，事件不得完成
        EmergencyEvent rolled = emergencyEventService.rollback(event.getId(), "zhangsan");
        assertEquals(EmergencyConstants.STATUS_CONFIRMING, rolled.getStatus());
        assertEquals(1, rolled.getRestoredCount());
        assertEquals(1, rolled.getConflictCount());
        assertEquals(otherGroupId, findDevice(deviceMapper.selectList(null), "T-001").getWindowGroupId());
        assertEquals(stopGroupId, findDevice(deviceMapper.selectList(null), "T-002").getWindowGroupId());

        // CONFIRMING 状态重复回切幂等返回（不抛错、不重复恢复）；确认“保留人工调整”后完成
        EmergencyEvent repeat = emergencyEventService.rollback(event.getId(), "x");
        assertEquals(EmergencyConstants.STATUS_CONFIRMING, repeat.getStatus());
        EmergencyEvent confirmed = emergencyEventService.confirmRetain(event.getId(), "zhangsan");
        assertEquals(EmergencyConstants.STATUS_COMPLETED, confirmed.getStatus());
        assertEquals(1, confirmed.getRetainManualConfirmed());
        // 完成后冲突设备仍保留人工调整结果
        assertEquals(otherGroupId, findDevice(deviceMapper.selectList(null), "T-001").getWindowGroupId());
        // 再次确认/回切均被拒绝
        assertThrows(BusinessException.class, () -> emergencyEventService.confirmRetain(event.getId(), "x"));
        assertThrows(BusinessException.class, () -> emergencyEventService.rollback(event.getId(), "x"));
    }

    @Test
    void rollback_isIdempotentInConfirmingState() {
        EmergencyEvent event = emergencyEventService.createEvent(baseRequest(stopGroupId, backupGroupId));
        emergencyEventService.activate(event.getId(), "zhangsan");
        Device d1 = findDevice(deviceMapper.selectList(null), "T-001");
        windowChangeLogService.changeWindowGroup(d1.getId(), otherGroupId, null, "wangwu", true);
        EmergencyEvent first = emergencyEventService.rollback(event.getId(), "zhangsan");
        assertEquals(EmergencyConstants.STATUS_CONFIRMING, first.getStatus());
        // 重复回切幂等返回，不产生重复恢复
        EmergencyEvent again = emergencyEventService.rollback(event.getId(), "zhangsan");
        assertEquals(EmergencyConstants.STATUS_CONFIRMING, again.getStatus());
        long rollbackLogs = windowChangeLogService.getLogs(java.util.Map.of()).stream()
                .filter(l -> EmergencyConstants.TYPE_EMERGENCY_ROLLBACK.equals(l.getChangeType())).count();
        assertEquals(1, rollbackLogs);
    }

    @Test
    void snapshotNamesSurviveLaterGroupRenaming() {
        EmergencyEvent event = emergencyEventService.createEvent(baseRequest(stopGroupId, backupGroupId));
        emergencyEventService.activate(event.getId(), "zhangsan");

        // 事后重命名分组：历史快照与台账必须保留启用时的名称
        WindowGroup renamed = windowGroupMapper.selectById(stopGroupId);
        renamed.setGroupName("停办组-已改名");
        windowGroupMapper.updateById(renamed);
        WindowGroup backupRenamed = windowGroupMapper.selectById(backupGroupId);
        backupRenamed.setGroupName("备用组-已改名");
        windowGroupMapper.updateById(backupRenamed);

        EmergencyEvent stored = emergencyEventService.getById(event.getId());
        assertEquals("停办测试组", stored.getStopWindowGroupName());
        assertEquals("备用测试组", stored.getBackupWindowGroupName());
        emergencyEventService.getEventDevices(event.getId()).forEach(s -> {
            if (EmergencyConstants.RESULT_TAKEOVER.equals(s.getResult())) {
                assertEquals("停办测试组", s.getOriginGroupName());
                assertEquals("备用测试组", s.getBackupGroupName());
            }
        });
        windowChangeLogService.getLogs(java.util.Map.of()).stream()
                .filter(l -> EmergencyConstants.TYPE_EMERGENCY_TAKEOVER.equals(l.getChangeType()))
                .forEach(l -> {
                    assertEquals("停办测试组", l.getOldWindowGroupName());
                    assertEquals("备用测试组", l.getNewWindowGroupName());
                });
    }

    // ===================== 设备列表识别应急状态 + 通用编辑不越权改分组 =====================

    @Test
    void deviceListShowsEmergencyStatus_andGenericEditNeverChangesGroup() {
        EmergencyEvent event = emergencyEventService.createEvent(baseRequest(stopGroupId, backupGroupId));
        emergencyEventService.activate(event.getId(), "zhangsan");

        List<Device> list = deviceService.getDevicesWithTags(java.util.Map.of());
        Device online1 = list.stream().filter(d -> "T-001".equals(d.getDeviceCode())).findFirst().get();
        Device offline = list.stream().filter(d -> "T-003".equals(d.getDeviceCode())).findFirst().get();
        // 接管中的在线设备明确标识
        assertEquals("TAKEN_OVER", online1.getEmergencyStatus());
        assertEquals(event.getEventNo(), online1.getEmergencyEventNo());
        assertEquals("备用测试组", online1.getWindowGroupName());
        // 离线未接管设备也在设备列表标识，便于后续处置
        assertEquals("NOT_TAKEN_OVER", offline.getEmergencyStatus());

        // 通用设备编辑即使携带 windowGroupId，也不得改动分组（避免应急期间静默覆盖）
        Device attempted = new Device();
        attempted.setId(online1.getId());
        attempted.setDeviceName("被改名设备");
        attempted.setWindowGroupId(otherGroupId);
        deviceService.updateDevice(attempted);
        Device reloaded = deviceMapper.selectById(online1.getId());
        assertEquals(backupGroupId, reloaded.getWindowGroupId());
        assertEquals("被改名设备", reloaded.getDeviceName());
    }

    // ===================== 辅助 =====================

    private EmergencyEventCreateRequest baseRequest(Long stop, Long backup) {
        EmergencyEventCreateRequest req = new EmergencyEventCreateRequest();
        req.setStopWindowGroupId(stop);
        req.setBackupWindowGroupId(backup);
        req.setStartReason("装修");
        req.setOperator("zhangsan");
        return req;
    }

    private Long createGroup(String name, String code, int status) {
        WindowGroup g = new WindowGroup();
        g.setGroupName(name);
        g.setGroupCode(code + "-" + System.nanoTime());
        g.setHallName("测试大厅");
        g.setStatus(status);
        g.setSortOrder(0);
        windowGroupMapper.insert(g);
        return g.getId();
    }

    private void createDevice(String code, String name, Long groupId, int status) {
        Device d = new Device();
        d.setDeviceCode(code + "-" + System.nanoTime());
        d.setDeviceName(name);
        d.setHallName("测试大厅");
        d.setWindowGroupId(groupId);
        d.setStatus(status);
        deviceMapper.insert(d);
        // 用稳定编号覆盖以便断言
        d.setDeviceCode(code);
        deviceMapper.updateById(d);
    }

    private Device findDevice(List<Device> devices, String code) {
        return devices.stream().filter(d -> code.equals(d.getDeviceCode())).findFirst().orElseThrow();
    }

    private long countResult(List<EmergencyDevice> snapshots, String result) {
        return snapshots.stream().filter(s -> result.equals(s.getResult())).count();
    }
}
