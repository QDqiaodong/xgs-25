package com.example.device.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 应急接管功能表结构幂等初始化。
 * docker-entrypoint-initdb.d 只在数据库卷首次创建时执行，
 * 对已有数据库卷，启动时补充新表和新列，保证环境升级后功能可用。
 */
@Component
public class SchemaInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SchemaInitializer.class);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        try {
            createEmergencyTables();
            ensureColumn("t_device", "active_emergency_event_id",
                    "ALTER TABLE t_device ADD COLUMN active_emergency_event_id BIGINT DEFAULT NULL COMMENT '当前接管该设备的应急事件ID（NULL表示未被接管）'");
            addIndexIfMissing("t_device", "idx_active_emergency_event_id",
                    "ALTER TABLE t_device ADD INDEX idx_active_emergency_event_id (active_emergency_event_id)");
            ensureColumn("t_window_change_log", "change_type",
                    "ALTER TABLE t_window_change_log ADD COLUMN change_type VARCHAR(20) NOT NULL DEFAULT 'MANUAL' COMMENT '变更类型：MANUAL人工变更，EMERGENCY_TAKEOVER应急接管，EMERGENCY_ROLLBACK应急回切'");
            ensureColumn("t_window_change_log", "emergency_event_id",
                    "ALTER TABLE t_window_change_log ADD COLUMN emergency_event_id BIGINT DEFAULT NULL COMMENT '关联应急事件ID'");
            addIndexIfMissing("t_window_change_log", "idx_emergency_event_id",
                    "ALTER TABLE t_window_change_log ADD INDEX idx_emergency_event_id (emergency_event_id)");
        } catch (Exception e) {
            log.error("应急接管表结构初始化失败，请检查数据库账号权限或手动执行01_schema.sql", e);
        }
    }

    private boolean tableExists(String tableName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?",
                Integer.class, tableName);
        return count != null && count > 0;
    }

    private boolean columnExists(String tableName, String columnName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                Integer.class, tableName, columnName);
        return count != null && count > 0;
    }

    private boolean indexExists(String tableName, String indexName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND INDEX_NAME = ?",
                Integer.class, tableName, indexName);
        return count != null && count > 0;
    }

    private void ensureColumn(String table, String column, String alterSql) {
        if (!columnExists(table, column)) {
            jdbcTemplate.execute(alterSql);
            log.info("已为 {} 补充列 {}", table, column);
        }
    }

    private void addIndexIfMissing(String table, String index, String alterSql) {
        if (!indexExists(table, index)) {
            jdbcTemplate.execute(alterSql);
            log.info("已为 {} 补充索引 {}", table, index);
        }
    }

    private void createEmergencyTables() {
        if (!tableExists("t_emergency_event")) {
            jdbcTemplate.execute(
                    "CREATE TABLE t_emergency_event (" +
                            "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
                            "event_name VARCHAR(200) NOT NULL COMMENT '事件名称', " +
                            "suspended_group_id BIGINT NOT NULL COMMENT '停办分组ID', " +
                            "suspended_group_name VARCHAR(100) NOT NULL COMMENT '停办分组名称快照', " +
                            "backup_group_id BIGINT NOT NULL COMMENT '备用分组ID', " +
                            "backup_group_name VARCHAR(100) NOT NULL COMMENT '备用分组名称快照', " +
                            "reason VARCHAR(500) NOT NULL COMMENT '停办原因', " +
                            "operator VARCHAR(100) NOT NULL COMMENT '操作人', " +
                            "status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态', " +
                            "conflict_confirmed TINYINT NOT NULL DEFAULT 0 COMMENT '冲突保留已确认', " +
                            "taken_count INT NOT NULL DEFAULT 0 COMMENT '成功接管设备数', " +
                            "not_taken_count INT NOT NULL DEFAULT 0 COMMENT '未接管设备数', " +
                            "restored_count INT NOT NULL DEFAULT 0 COMMENT '已恢复设备数', " +
                            "conflict_count INT NOT NULL DEFAULT 0 COMMENT '冲突保留设备数', " +
                            "activated_at DATETIME DEFAULT NULL COMMENT '启用时间', " +
                            "rolled_back_at DATETIME DEFAULT NULL COMMENT '回切时间', " +
                            "completed_at DATETIME DEFAULT NULL COMMENT '完成时间', " +
                            "created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间', " +
                            "updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间', " +
                            "INDEX idx_status (status), " +
                            "INDEX idx_suspended_group_id (suspended_group_id), " +
                            "INDEX idx_backup_group_id (backup_group_id)" +
                            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='窗口停办应急事件表'");
            log.info("已创建表 t_emergency_event");
        }
        if (!tableExists("t_emergency_event_device")) {
            jdbcTemplate.execute(
                    "CREATE TABLE t_emergency_event_device (" +
                            "id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
                            "event_id BIGINT NOT NULL COMMENT '应急事件ID', " +
                            "device_id BIGINT NOT NULL COMMENT '设备ID', " +
                            "device_code VARCHAR(100) NOT NULL COMMENT '设备编号快照', " +
                            "device_name VARCHAR(200) DEFAULT NULL COMMENT '设备名称快照', " +
                            "original_window_group_id BIGINT DEFAULT NULL COMMENT '接管前窗口分组ID快照', " +
                            "original_window_group_name VARCHAR(100) DEFAULT NULL COMMENT '接管前窗口分组名称快照', " +
                            "target_window_group_id BIGINT DEFAULT NULL COMMENT '接管目标分组ID快照', " +
                            "target_window_group_name VARCHAR(100) DEFAULT NULL COMMENT '接管目标分组名称快照', " +
                            "device_status TINYINT DEFAULT 1 COMMENT '启用时设备状态', " +
                            "takeover_result VARCHAR(20) NOT NULL COMMENT '逐台结果', " +
                            "restored_at DATETIME DEFAULT NULL COMMENT '恢复时间', " +
                            "created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间', " +
                            "updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间', " +
                            "active_takeover_device_id BIGINT GENERATED ALWAYS AS (IF(takeover_result = 'TAKEN_OVER', device_id, NULL)) STORED COMMENT '进行中接管占用标记', " +
                            "UNIQUE KEY uk_active_takeover (active_takeover_device_id), " +
                            "INDEX idx_event_id (event_id), " +
                            "INDEX idx_device_id (device_id)" +
                            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应急事件设备逐台快照表'");
            log.info("已创建表 t_emergency_event_device");
        }
    }
}
