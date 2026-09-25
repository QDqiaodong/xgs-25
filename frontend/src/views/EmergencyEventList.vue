<template>
  <div>
    <el-card>
      <template #header>
        <div class="flex justify-between items-center">
          <span>窗口停办应急接管</span>
          <el-button type="danger" :icon="WarningFilled" @click="openCreateDialog">新建应急事件</el-button>
        </div>
      </template>

      <el-form :inline="true" :model="searchForm" class="mb-4">
        <el-form-item label="事件名称">
          <el-input v-model="searchForm.eventName" placeholder="请输入事件名称" clearable @keyup.enter="loadEvents" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="全部状态" clearable style="width: 140px">
            <el-option v-for="(item, key) in EVENT_STATUS_MAP" :key="key" :label="item.text" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadEvents">搜索</el-button>
          <el-button @click="resetSearch">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="events" border v-loading="loading">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="eventName" label="事件名称" min-width="200" show-overflow-tooltip />
        <el-table-column label="停办分组" width="130">
          <template #default="{ row }">
            <el-tag type="danger" effect="plain">{{ row.suspendedGroupName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="备用分组" width="130">
          <template #default="{ row }">
            <el-tag type="success" effect="plain">{{ row.backupGroupName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="EVENT_STATUS_MAP[row.status]?.type">{{ EVENT_STATUS_MAP[row.status]?.text }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="接管统计" width="220">
          <template #default="{ row }">
            <span>接管 <b>{{ row.takenCount || 0 }}</b></span>
            <el-divider direction="vertical" />
            <span class="text-gray">未接管 <b>{{ row.notTakenCount || 0 }}</b></span>
            <el-divider direction="vertical" />
            <span class="text-green">恢复 <b>{{ row.restoredCount || 0 }}</b></span>
            <el-divider direction="vertical" />
            <span class="text-orange">冲突 <b>{{ row.conflictCount || 0 }}</b></span>
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="停办原因" min-width="160" show-overflow-tooltip />
        <el-table-column prop="operator" label="操作人" width="100" />
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="goDetail(row)">详情</el-button>
            <el-button v-if="row.status === 'DRAFT'" size="small" type="danger" @click="activate(row)">启用</el-button>
            <el-button v-if="row.status === 'ACTIVE'" size="small" type="warning" @click="rollback(row)">回切</el-button>
            <el-button
              v-if="row.status === 'ROLLED_BACK' && (row.conflictCount || 0) > 0 && row.conflictConfirmed !== 1"
              size="small" type="warning" @click="confirmConflicts(row)">
              确认冲突并完成
            </el-button>
            <el-button
              v-if="row.status === 'ROLLED_BACK' && ((row.conflictCount || 0) === 0 || row.conflictConfirmed === 1)"
              size="small" type="success" @click="complete(row)">
              完成事件
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="showCreateDialog" title="新建窗口停办应急事件" width="560px">
      <el-form :model="createForm" :rules="createRules" ref="formRef" label-width="110px">
        <el-form-item label="事件名称">
          <el-input v-model="createForm.eventName" placeholder="留空将按停办分组自动生成" />
        </el-form-item>
        <el-form-item label="停办分组" prop="suspendedGroupId">
          <el-select v-model="createForm.suspendedGroupId" placeholder="请选择整组停办的分组" style="width: 100%">
            <el-option
              v-for="group in allGroups"
              :key="group.id"
              :label="group.groupName + (group.status === 0 ? '（已停用）' : '')"
              :value="group.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="备用分组" prop="backupGroupId">
          <el-select v-model="createForm.backupGroupId" placeholder="请选择接管设备的备用分组" style="width: 100%">
            <el-option
              v-for="group in enabledGroups"
              :key="group.id"
              :label="group.groupName"
              :value="group.id" />
          </el-select>
          <div class="form-tip">仅可选择启用状态的分组，且不能与停办分组相同</div>
        </el-form-item>
        <el-form-item label="停办原因" prop="reason">
          <el-select v-model="createForm.reason" placeholder="请选择原因" style="width: 100%; margin-bottom: 8px">
            <el-option label="装修施工" value="装修施工" />
            <el-option label="断电" value="断电" />
            <el-option label="临时管控" value="临时管控" />
            <el-option label="其他" value="其他" />
          </el-select>
          <el-input v-model="createForm.reasonDetail" type="textarea" :rows="2" placeholder="补充说明（选填）" />
        </el-form-item>
        <el-form-item label="操作人" prop="operator">
          <el-input v-model="createForm.operator" placeholder="请输入操作人姓名" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="danger" :loading="submitting" @click="createEvent">创建事件</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { WarningFilled } from '@element-plus/icons-vue'
import { emergencyEventApi, windowGroupApi } from '../api'
import { EVENT_STATUS_MAP, handleResult } from '../utils/emergency'

const router = useRouter()
const events = ref([])
const allGroups = ref([])
const loading = ref(false)
const showCreateDialog = ref(false)
const submitting = ref(false)
const formRef = ref(null)

const searchForm = reactive({
  eventName: '',
  status: ''
})

const enabledGroups = computed(() => allGroups.value.filter(g => g.status === 1))

const createForm = reactive({
  eventName: '',
  suspendedGroupId: null,
  backupGroupId: null,
  reason: '',
  reasonDetail: '',
  operator: ''
})

const createRules = {
  suspendedGroupId: [{ required: true, message: '请选择停办分组', trigger: 'change' }],
  backupGroupId: [{ required: true, message: '请选择备用分组', trigger: 'change' }],
  reason: [{ required: true, message: '请选择停办原因', trigger: 'change' }],
  operator: [{ required: true, message: '请填写操作人', trigger: 'blur' }]
}

const loadEvents = async () => {
  loading.value = true
  try {
    const params = {}
    if (searchForm.eventName) params.eventName = searchForm.eventName
    if (searchForm.status) params.status = searchForm.status
    const result = await emergencyEventApi.getList(params)
    events.value = result.data.data
  } catch (error) {
    ElMessage.error('加载事件列表失败')
  } finally {
    loading.value = false
  }
}

const loadGroups = async () => {
  try {
    const result = await windowGroupApi.getAll()
    allGroups.value = result.data.data
  } catch (error) {
    ElMessage.error('加载窗口分组失败')
  }
}

const resetSearch = () => {
  searchForm.eventName = ''
  searchForm.status = ''
  loadEvents()
}

const goDetail = (row) => {
  router.push(`/emergency-event/${row.id}`)
}

const openCreateDialog = () => {
  createForm.eventName = ''
  createForm.suspendedGroupId = null
  createForm.backupGroupId = null
  createForm.reason = ''
  createForm.reasonDetail = ''
  createForm.operator = ''
  showCreateDialog.value = true
}

const createEvent = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    if (createForm.suspendedGroupId === createForm.backupGroupId) {
      ElMessage.error('备用分组不能与停办分组相同')
      return
    }
    submitting.value = true
    try {
      const reason = createForm.reasonDetail
        ? `${createForm.reason}：${createForm.reasonDetail}`
        : createForm.reason
      const data = await handleResult(
        emergencyEventApi.create({
          eventName: createForm.eventName || undefined,
          suspendedGroupId: createForm.suspendedGroupId,
          backupGroupId: createForm.backupGroupId,
          reason,
          operator: createForm.operator
        }),
        '应急事件创建成功'
      )
      if (data) {
        showCreateDialog.value = false
        loadEvents()
      }
    } finally {
      submitting.value = false
    }
  })
}

const activate = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定启用事件「${row.eventName}」？\n启用后【${row.suspendedGroupName}】内全部在线自助填表机将一次性接管至【${row.backupGroupName}】，离线设备列入未接管清单。`,
      '启用确认',
      { type: 'warning', confirmButtonText: '确定启用', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  const data = await handleResult(emergencyEventApi.activate(row.id, row.operator))
  if (data) {
    ElMessage.success(`接管成功 ${data.takenCount} 台，离线未接管 ${data.notTakenCount} 台`)
    loadEvents()
  }
}

const rollback = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定回切事件「${row.eventName}」？\n仍处于【${row.backupGroupName}】且未被人工调整的设备将迁回【${row.suspendedGroupName}】；人工调整过的设备保留现状并列为冲突项。`,
      '回切确认',
      { type: 'warning', confirmButtonText: '确定回切', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  const data = await handleResult(emergencyEventApi.rollback(row.id, row.operator), false)
  if (data) {
    if (data.conflictCount > 0) {
      ElMessage.warning(`回切完成：恢复 ${data.restoredCount} 台，冲突保留 ${data.conflictCount} 台，需确认后才能完成事件`)
    } else {
      ElMessage.success(`回切完成：恢复 ${data.restoredCount} 台`)
    }
    loadEvents()
  }
}

const confirmConflicts = async (row) => {
  try {
    await ElMessageBox.confirm(
      `该事件有 ${row.conflictCount} 台设备在事件期间被人工调整。\n确认“保留人工调整”后，这些设备维持现状，事件将标记为已完成。`,
      '冲突确认',
      { type: 'warning', confirmButtonText: '确认保留并完成', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  const data = await handleResult(emergencyEventApi.confirmConflicts(row.id, row.operator))
  if (data) {
    ElMessage.success('已确认保留人工调整，事件完成')
    loadEvents()
  }
}

const complete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定完成事件「${row.eventName}」？完成后不能再次启用或回切。`, '完成确认', {
      type: 'warning',
      confirmButtonText: '确定完成',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  const data = await handleResult(emergencyEventApi.complete(row.id, row.operator))
  if (data) {
    loadEvents()
  }
}

onMounted(() => {
  loadEvents()
  loadGroups()
})
</script>

<style scoped>
.text-gray { color: #909399; }
.text-green { color: #67c23a; }
.text-orange { color: #e6a23c; }
.form-tip { font-size: 12px; color: #909399; line-height: 1.4; }
.mb-4 { margin-bottom: 16px; }
</style>
