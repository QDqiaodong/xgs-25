<template>
  <div v-loading="loading">
    <el-page-header content="应急事件详情" @back="$router.push('/emergency-event')" style="margin-bottom: 16px" />

    <el-card v-if="event" style="margin-bottom: 16px">
      <template #header>
        <div class="flex justify-between items-center">
          <div>
            <span style="font-size: 16px; font-weight: bold; margin-right: 10px">{{ event.eventName }}</span>
            <el-tag :type="EVENT_STATUS_MAP[event.status]?.type">{{ EVENT_STATUS_MAP[event.status]?.text }}</el-tag>
            <el-tag v-if="event.status === 'ROLLED_BACK' && (event.conflictCount || 0) > 0 && event.conflictConfirmed !== 1"
                    type="warning" style="margin-left: 8px">存在待确认冲突</el-tag>
          </div>
          <div>
            <el-button v-if="event.status === 'DRAFT'" type="danger" @click="activate">启用接管</el-button>
            <el-button v-if="event.status === 'ACTIVE'" type="warning" @click="rollback">执行回切</el-button>
            <el-button
              v-if="event.status === 'ROLLED_BACK' && (event.conflictCount || 0) > 0 && event.conflictConfirmed !== 1"
              type="warning" @click="confirmConflicts">
              确认“保留人工调整”并完成
            </el-button>
            <el-button
              v-if="event.status === 'ROLLED_BACK' && ((event.conflictCount || 0) === 0 || event.conflictConfirmed === 1)"
              type="success" @click="complete">完成事件
            </el-button>
          </div>
        </div>
      </template>

      <el-row :gutter="16">
        <el-col :span="6">
          <el-descriptions :column="1" border size="small">
            <el-descriptions-item label="事件ID">#{{ event.id }}</el-descriptions-item>
            <el-descriptions-item label="操作人">{{ event.operator }}</el-descriptions-item>
            <el-descriptions-item label="停办原因">{{ event.reason }}</el-descriptions-item>
          </el-descriptions>
        </el-col>
        <el-col :span="6">
          <el-descriptions :column="1" border size="small">
            <el-descriptions-item label="停办分组">
              <el-tag type="danger" effect="plain">{{ event.suspendedGroupName }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="备用分组">
              <el-tag type="success" effect="plain">{{ event.backupGroupName }}</el-tag>
            </el-descriptions-item>
          </el-descriptions>
        </el-col>
        <el-col :span="12">
          <el-descriptions :column="1" border size="small">
            <el-descriptions-item label="创建时间">{{ event.createdAt }}</el-descriptions-item>
            <el-descriptions-item label="启用时间">{{ event.activatedAt || '—' }}</el-descriptions-item>
            <el-descriptions-item label="回切时间">{{ event.rolledBackAt || '—' }}</el-descriptions-item>
            <el-descriptions-item label="完成时间">{{ event.completedAt || '—' }}</el-descriptions-item>
          </el-descriptions>
        </el-col>
      </el-row>

      <el-row :gutter="12" style="margin-top: 16px">
        <el-col :span="6">
          <el-statistic title="成功接管" :value="event.takenCount || 0" />
        </el-col>
        <el-col :span="6">
          <el-statistic title="离线未接管" :value="event.notTakenCount || 0" />
        </el-col>
        <el-col :span="6">
          <el-statistic title="回切已恢复" :value="event.restoredCount || 0" />
        </el-col>
        <el-col :span="6">
          <el-statistic title="冲突保留（需确认）" :value="event.conflictCount || 0" />
        </el-col>
      </el-row>

      <el-alert
        v-if="event.status === 'ROLLED_BACK' && (event.conflictCount || 0) > 0 && event.conflictConfirmed !== 1"
        type="warning" show-icon :closable="false" style="margin-top: 16px"
        title="回切发现冲突设备"
        description="下列设备在事件期间被人工调整到其他分组，系统已保留其现状。必须确认“保留人工调整”后事件才能标记为已完成。" />
    </el-card>

    <el-card v-if="event">
      <template #header>
        <div class="flex justify-between items-center">
          <span>逐台设备快照与处置结果</span>
          <el-radio-group v-model="resultFilter" size="small">
            <el-radio-button label="">全部</el-radio-button>
            <el-radio-button label="TAKEN_OVER">已接管</el-radio-button>
            <el-radio-button label="NOT_TAKEN_OFFLINE">离线未接管</el-radio-button>
            <el-radio-button label="RESTORED">已恢复</el-radio-button>
            <el-radio-button label="CONFLICT_KEPT">冲突保留</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <el-table :data="filteredDevices" border>
        <el-table-column prop="id" label="快照ID" width="80" />
        <el-table-column prop="deviceCode" label="设备编号" width="120" />
        <el-table-column prop="deviceName" label="设备名称" min-width="150" show-overflow-tooltip />
        <el-table-column label="接管前分组（快照）" width="170">
          <template #default="{ row }">
            <el-tag type="danger" effect="plain">{{ row.originalWindowGroupName || '未分配' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="备用分组（快照）" width="170">
          <template #default="{ row }">
            <el-tag type="success" effect="plain">{{ row.targetWindowGroupName || '未分配' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="启用时状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.deviceStatus === 1 ? 'success' : 'info'">
              {{ row.deviceStatus === 1 ? '在线' : '离线' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="处置结果" width="130">
          <template #default="{ row }">
            <el-tag :type="TAKEOVER_RESULT_MAP[row.takeoverResult]?.type">
              {{ TAKEOVER_RESULT_MAP[row.takeoverResult]?.text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="restoredAt" label="恢复时间" width="170">
          <template #default="{ row }">{{ row.restoredAt || '—' }}</template>
        </el-table-column>
        <el-table-column label="说明" min-width="220">
          <template #default="{ row }">
            <span v-if="row.takeoverResult === 'TAKEN_OVER'">设备已由【{{ row.originalWindowGroupName }}】接管至【{{ row.targetWindowGroupName }}】，等待回切</span>
            <span v-else-if="row.takeoverResult === 'NOT_TAKEN_OFFLINE'">启用时设备离线，未迁移，留在【{{ row.originalWindowGroupName }}】，请线下处置后再安排窗口调整</span>
            <span v-else-if="row.takeoverResult === 'RESTORED'">回切时仍处于备用分组且未被人工调整，已迁回【{{ row.originalWindowGroupName }}】</span>
            <span v-else-if="row.takeoverResult === 'CONFLICT_KEPT'">事件期间被人工调整（或设备/原分组已删除），已保留现状，确认后维持人工调整结果</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { emergencyEventApi } from '../api'
import { EVENT_STATUS_MAP, TAKEOVER_RESULT_MAP, handleResult } from '../utils/emergency'

const route = useRoute()
const eventId = route.params.id
const event = ref(null)
const loading = ref(false)
const resultFilter = ref('')

const filteredDevices = computed(() => {
  if (!event.value || !event.value.devices) return []
  if (!resultFilter.value) return event.value.devices
  return event.value.devices.filter(d => d.takeoverResult === resultFilter.value)
})

const loadDetail = async () => {
  loading.value = true
  try {
    const result = await emergencyEventApi.getById(eventId)
    if (result.data.code === 200) {
      event.value = result.data.data
    } else {
      ElMessage.error(result.data.message || '加载失败')
    }
  } catch (error) {
    ElMessage.error('加载事件详情失败')
  } finally {
    loading.value = false
  }
}

const activate = async () => {
  try {
    await ElMessageBox.confirm(
      `确定启用该事件？停办分组内全部在线设备将一次性接管至【${event.value.backupGroupName}】，离线设备列入未接管清单。`,
      '启用确认',
      { type: 'warning', confirmButtonText: '确定启用', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  const data = await handleResult(emergencyEventApi.activate(eventId, event.value.operator), false)
  if (data) {
    ElMessage.success(`接管成功 ${data.takenCount} 台，离线未接管 ${data.notTakenCount} 台`)
    loadDetail()
  }
}

const rollback = async () => {
  try {
    await ElMessageBox.confirm(
      `确定执行回切？仍在备用分组且未被人工调整的设备将迁回原分组，人工调整过的设备保留现状并列为冲突项。`,
      '回切确认',
      { type: 'warning', confirmButtonText: '确定回切', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  const data = await handleResult(emergencyEventApi.rollback(eventId, event.value.operator), false)
  if (data) {
    if (data.conflictCount > 0) {
      ElMessage.warning(`回切完成：恢复 ${data.restoredCount} 台，冲突保留 ${data.conflictCount} 台，需确认后才能完成事件`)
    } else {
      ElMessage.success(`回切完成：恢复 ${data.restoredCount} 台，可直接完成事件`)
    }
    loadDetail()
  }
}

const confirmConflicts = async () => {
  try {
    await ElMessageBox.confirm(
      `共有 ${event.value.conflictCount} 台冲突设备。确认“保留人工调整”后这些设备维持现状，事件将标记为已完成。`,
      '冲突确认',
      { type: 'warning', confirmButtonText: '确认保留并完成', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  const data = await handleResult(emergencyEventApi.confirmConflicts(eventId, event.value.operator))
  if (data) loadDetail()
}

const complete = async () => {
  try {
    await ElMessageBox.confirm('确定完成该事件？完成后不能再次启用或回切。', '完成确认', {
      type: 'warning',
      confirmButtonText: '确定完成',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  const data = await handleResult(emergencyEventApi.complete(eventId, event.value.operator))
  if (data) loadDetail()
}

loadDetail()
</script>

<style scoped>
.flex { display: flex; }
.justify-between { justify-content: space-between; }
.items-center { align-items: center; }
</style>
