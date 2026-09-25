<template>
  <div>
    <el-card>
      <template #header>
        <span>窗口变更台账</span>
      </template>

      <el-form :inline="true" :model="searchForm" class="mb-4">
        <el-form-item label="设备编号">
          <el-input v-model="searchForm.deviceCode" placeholder="请输入设备编号" @keyup.enter="loadLogs" />
        </el-form-item>
        <el-form-item label="操作人">
          <el-input v-model="searchForm.operator" placeholder="请输入操作人" @keyup.enter="loadLogs" />
        </el-form-item>
        <el-form-item label="变更类型">
          <el-select v-model="searchForm.changeType" placeholder="全部类型" clearable style="width: 150px">
            <el-option v-for="(item, key) in CHANGE_TYPE_MAP" :key="key" :label="item.text" :value="key" />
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
        <el-table-column label="变更类型" width="120">
          <template #default="{ row }">
            <el-tag :type="(CHANGE_TYPE_MAP[row.changeType || 'MANUAL'] || {}).type || 'info'">
              {{ (CHANGE_TYPE_MAP[row.changeType || 'MANUAL'] || {}).text || '人工变更' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="oldWindowGroupName" label="变更前分组">
          <template #default="{ row }">
            <el-tag type="info">{{ row.oldWindowGroupName || '未分配' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="newWindowGroupName" label="变更后分组">
          <template #default="{ row }">
            <el-tag type="success">{{ row.newWindowGroupName || '未分配' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="changeReason" label="变更原因" min-width="200" show-overflow-tooltip />
        <el-table-column prop="operator" label="操作人" width="100" />
        <el-table-column label="关联应急事件" width="130">
          <template #default="{ row }">
            <el-button
              v-if="row.emergencyEventId"
              link type="primary" size="small"
              @click="$router.push(`/emergency-event/${row.emergencyEventId}`)">
              事件#{{ row.emergencyEventId }}
            </el-button>
            <span v-else class="text-gray">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="变更时间" width="180" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { windowChangeLogApi } from '../api'
import { CHANGE_TYPE_MAP } from '../utils/emergency'

const changeLogs = ref([])

const searchForm = reactive({
  deviceCode: '',
  operator: '',
  changeType: ''
})

const loadLogs = async () => {
  try {
    const params = {}
    if (searchForm.deviceCode) params.deviceCode = searchForm.deviceCode
    if (searchForm.operator) params.operator = searchForm.operator
    if (searchForm.changeType) params.changeType = searchForm.changeType
    const result = await windowChangeLogApi.getList(params)
    changeLogs.value = result.data.data
  } catch (error) {
    ElMessage.error('加载失败')
  }
}

const resetSearch = () => {
  searchForm.deviceCode = ''
  searchForm.operator = ''
  searchForm.changeType = ''
  loadLogs()
}

onMounted(() => {
  loadLogs()
})
</script>

<style scoped>
.text-gray { color: #c0c4cc; }
.mb-4 { margin-bottom: 16px; }
</style>
