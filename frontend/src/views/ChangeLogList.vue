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
        <el-form-item>
          <el-button type="primary" @click="loadLogs">搜索</el-button>
          <el-button @click="resetSearch">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="changeLogs" border>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="deviceCode" label="设备编号" />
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
        <el-table-column prop="changeReason" label="变更原因" />
        <el-table-column prop="operator" label="操作人" />
        <el-table-column prop="createdAt" label="变更时间" width="180" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { windowChangeLogApi } from '../api'

const changeLogs = ref([])

const searchForm = reactive({
  deviceCode: '',
  operator: ''
})

const loadLogs = async () => {
  try {
    const params = {}
    if (searchForm.deviceCode) params.deviceCode = searchForm.deviceCode
    if (searchForm.operator) params.operator = searchForm.operator
    const result = await windowChangeLogApi.getList(params)
    changeLogs.value = result.data.data
  } catch (error) {
    ElMessage.error('加载失败')
  }
}

const resetSearch = () => {
  searchForm.deviceCode = ''
  searchForm.operator = ''
  loadLogs()
}

onMounted(() => {
  loadLogs()
})
</script>