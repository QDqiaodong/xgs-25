<template>
  <div>
    <el-card>
      <template #header>
        <div class="flex justify-between items-center">
          <span>窗口变更台账</span>
          <el-button size="small" @click="goEmergency">前往应急接管</el-button>
        </div>
      </template>

      <el-alert v-if="filterEmergencyEventId" type="warning" :closable="false" show-icon style="margin-bottom: 12px;">
        <template #title>
          当前仅展示应急事件 #{{ filterEmergencyEventId }} 相关台账（含应急接管、回切与事件期间人工调整）。
          <el-button link type="primary" @click="clearEventFilter">查看全部台账</el-button>
        </template>
      </el-alert>

      <el-form :inline="true" :model="searchForm" class="mb-4">
        <el-form-item label="设备编号">
          <el-input v-model="searchForm.deviceCode" placeholder="请输入设备编号" @keyup.enter="loadLogs" />
        </el-form-item>
        <el-form-item label="操作人">
          <el-input v-model="searchForm.operator" placeholder="请输入操作人" @keyup.enter="loadLogs" />
        </el-form-item>
        <el-form-item label="变更类型">
          <el-select v-model="searchForm.changeType" placeholder="全部类型" clearable style="width: 170px;">
            <el-option label="普通变更" value="NORMAL" />
            <el-option label="应急接管" value="EMERGENCY_TAKEOVER" />
            <el-option label="应急回切" value="EMERGENCY_ROLLBACK" />
            <el-option label="事件期间人工调整" value="MANUAL_EVENT" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadLogs">搜索</el-button>
          <el-button @click="resetSearch">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="changeLogs" border>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="deviceCode" label="设备编号" width="110" />
        <el-table-column label="变更类型" width="140">
          <template #default="{ row }">
            <el-tag :type="typeTag(row.changeType)" size="small" effect="plain">
              {{ typeText(row.changeType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="emergencyEventNo" label="应急事件" width="180">
          <template #default="{ row }">
            <el-link v-if="row.emergencyEventNo" type="primary"
                     @click="goEvent(row.emergencyEventId)">{{ row.emergencyEventNo }}</el-link>
            <span v-else>—</span>
          </template>
        </el-table-column>
        <el-table-column prop="oldWindowGroupName" label="变更前分组">
          <template #default="{ row }">
            <el-tag type="info">{{ row.oldWindowGroupName || '未分配' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="newWindowGroupName" label="变更后分组">
          <template #default="{ row }">
            <el-tag :type="row.changeType === 'MANUAL_EVENT' ? 'warning' : 'success'">
              {{ row.newWindowGroupName || '未分配' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="changeReason" label="变更原因" min-width="260" show-overflow-tooltip />
        <el-table-column prop="operator" label="操作人" width="100" />
        <el-table-column prop="createdAt" label="变更时间" width="170" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { windowChangeLogApi } from '../api'

const route = useRoute()
const router = useRouter()

const changeLogs = ref([])
const filterEmergencyEventId = ref('')

const searchForm = reactive({
  deviceCode: '',
  operator: '',
  changeType: ''
})

const typeText = (t) => ({
  NORMAL: '普通变更',
  EMERGENCY_TAKEOVER: '应急接管',
  EMERGENCY_ROLLBACK: '应急回切',
  MANUAL_EVENT: '事件期间人工调整'
}[t] || '普通变更')

const typeTag = (t) => ({
  NORMAL: 'info',
  EMERGENCY_TAKEOVER: 'danger',
  EMERGENCY_ROLLBACK: 'success',
  MANUAL_EVENT: 'warning'
}[t] || 'info')

const loadLogs = async () => {
  try {
    const params = {}
    if (searchForm.deviceCode) params.deviceCode = searchForm.deviceCode
    if (searchForm.operator) params.operator = searchForm.operator
    if (searchForm.changeType) params.changeType = searchForm.changeType
    if (filterEmergencyEventId.value) params.emergencyEventId = filterEmergencyEventId.value
    const result = await windowChangeLogApi.getList(params)
    if (result.data.code !== 200) {
      ElMessage.error(result.data.message || '加载失败')
      return
    }
    changeLogs.value = result.data.data
  } catch (error) {
    ElMessage.error('加载失败')
  }
}

const resetSearch = () => {
  searchForm.deviceCode = ''
  searchForm.operator = ''
  searchForm.changeType = ''
  filterEmergencyEventId.value = ''
  loadLogs()
}

const clearEventFilter = () => {
  filterEmergencyEventId.value = ''
  loadLogs()
}

const goEvent = (eventId) => {
  if (eventId) router.push({ path: '/emergency-event', query: { eventId } })
}

const goEmergency = () => {
  router.push('/emergency-event')
}

onMounted(() => {
  if (route.query.emergencyEventId) {
    filterEmergencyEventId.value = route.query.emergencyEventId
  }
  loadLogs()
})
</script>

<style scoped>
.mb-4 {
  margin-bottom: 12px;
}
</style>
