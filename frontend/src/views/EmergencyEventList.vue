<template>
  <div>
    <el-card>
      <template #header>
        <div class="flex justify-between items-center">
          <span>窗口停办应急接管事件</span>
          <el-button type="danger" plain :icon="Warning" @click="openCreateDialog">新建应急事件</el-button>
        </div>
      </template>

      <el-alert type="warning" :closable="false" show-icon style="margin-bottom: 12px;">
        <template #title>
          某窗口分组因装修、断电或临时管控整组停办时，可在此新建事件并启用：系统将一次性把停办分组内在线设备接管至备用分组，
          离线设备不迁移但列入未接管清单；停办结束后按逐台快照回切，事件期间人工调整的设备将列为冲突项，需确认「保留人工调整」后事件才完成。
        </template>
      </el-alert>

      <el-form :inline="true" :model="searchForm" class="mb-4">
        <el-form-item label="事件编号">
          <el-input v-model="searchForm.eventNo" placeholder="请输入事件编号" clearable @keyup.enter="loadEvents" />
        </el-form-item>
        <el-form-item label="事件状态">
          <el-select v-model="searchForm.status" placeholder="全部状态" clearable style="width: 150px;">
            <el-option label="待启用" value="PENDING" />
            <el-option label="进行中" value="ACTIVE" />
            <el-option label="待确认冲突" value="CONFIRMING" />
            <el-option label="已完成" value="COMPLETED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadEvents">搜索</el-button>
          <el-button @click="resetSearch">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="events" border v-loading="loading">
        <el-table-column prop="eventNo" label="事件编号" width="190" />
        <el-table-column label="停办分组" width="130">
          <template #default="{ row }">
            <el-tag type="danger" effect="plain">{{ row.stopWindowGroupName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="备用分组" width="130">
          <template #default="{ row }">
            <el-tag type="success" effect="plain">{{ row.backupWindowGroupName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="startReason" label="开始原因" min-width="120" show-overflow-tooltip />
        <el-table-column prop="operator" label="操作人" width="100" />
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="接管/未接管" width="110">
          <template #default="{ row }">
            <span>{{ row.takeoverCount || 0 }} / {{ row.notTakeoverCount || 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="恢复/冲突" width="100">
          <template #default="{ row }">
            <span :class="{ 'conflict-num': (row.conflictCount || 0) > 0 }">
              {{ row.restoredCount || 0 }} / {{ row.conflictCount || 0 }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170" />
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="openDetail(row)">详情</el-button>
            <el-button v-if="row.status === 'PENDING'" size="small" type="primary" @click="activate(row)">启用</el-button>
            <el-button v-if="row.status === 'ACTIVE'" size="small" type="warning" @click="rollback(row)">回切</el-button>
            <el-button v-if="row.status === 'PENDING'" size="small" type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 新建应急事件 -->
    <el-dialog v-model="createVisible" title="新建窗口停办应急事件" width="560px">
      <el-form :model="createForm" :rules="createRules" ref="createFormRef" label-width="110px">
        <el-form-item label="停办分组" prop="stopWindowGroupId">
          <el-select v-model="createForm.stopWindowGroupId" placeholder="请选择整组停办的分组" style="width: 100%;"
                     @change="onStopGroupChange">
            <el-option v-for="g in stopGroupOptions" :key="g.id"
                       :label="g.groupName" :value="g.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="备用分组" prop="backupWindowGroupId">
          <el-select v-model="createForm.backupWindowGroupId" placeholder="请选择接管设备的备用分组" style="width: 100%;">
            <el-option v-for="g in backupGroupOptions" :key="g.id"
                       :label="g.groupName + (g.status === 1 ? '' : '（已停用）')"
                       :value="g.id" :disabled="g.status !== 1 || g.id === createForm.stopWindowGroupId" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始原因" prop="startReason">
          <el-select v-model="createForm.startReason" placeholder="请选择或输入原因" style="width: 100%;" allow-create
                     filterable>
            <el-option label="装修" value="装修" />
            <el-option label="断电" value="断电" />
            <el-option label="临时管控" value="临时管控" />
            <el-option label="设备故障" value="设备故障" />
            <el-option label="其他" value="其他" />
          </el-select>
        </el-form-item>
        <el-form-item label="操作人" prop="operator">
          <el-input v-model="createForm.operator" placeholder="请输入操作人" />
        </el-form-item>
        <el-form-item label="接管预检">
          <el-alert v-if="preview" type="info" :closable="false" style="width: 100%;">
            <template #title>
              停办分组内当前在线 <b>{{ preview.onlineCount }}</b> 台可接管，离线
              <b>{{ preview.offlineCount }}</b> 台不会迁移（启用后列入未接管清单）。
              若启用时无在线设备，启用将被整体拒绝。
            </template>
          </el-alert>
          <span v-else style="color: #999;">选择停办分组后自动预检</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="danger" :loading="creating" @click="submitCreate">创建事件（待启用）</el-button>
      </template>
    </el-dialog>

    <!-- 事件详情 -->
    <el-drawer v-model="detailVisible" size="78%" :title="detailTitle" destroy-on-close>
      <div v-if="detail" v-loading="detailLoading">
        <el-descriptions :column="3" border style="margin-bottom: 16px;">
          <el-descriptions-item label="事件编号">{{ detail.eventNo }}</el-descriptions-item>
          <el-descriptions-item label="事件状态">
            <el-tag :type="statusTagType(detail.status)">{{ statusText(detail.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="操作人">{{ detail.operator }}</el-descriptions-item>
          <el-descriptions-item label="停办分组">
            <el-tag type="danger" effect="plain">{{ detail.stopWindowGroupName }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="备用分组">
            <el-tag type="success" effect="plain">{{ detail.backupWindowGroupName }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="开始原因">{{ detail.startReason }}</el-descriptions-item>
          <el-descriptions-item label="成功接管">{{ detail.takeoverCount || 0 }} 台</el-descriptions-item>
          <el-descriptions-item label="未接管（离线）">{{ detail.notTakeoverCount || 0 }} 台</el-descriptions-item>
          <el-descriptions-item label="已恢复">{{ detail.restoredCount || 0 }} 台</el-descriptions-item>
          <el-descriptions-item label="冲突保留">
            <span :class="{ 'conflict-num': (detail.conflictCount || 0) > 0 }">{{ detail.conflictCount || 0 }} 台</span>
          </el-descriptions-item>
          <el-descriptions-item label="启用时间">{{ detail.activatedAt || '—' }}</el-descriptions-item>
          <el-descriptions-item label="回切时间">{{ detail.rolledBackAt || '—' }}</el-descriptions-item>
          <el-descriptions-item label="完成时间">{{ detail.completedAt || '—' }}</el-descriptions-item>
        </el-descriptions>

        <el-alert v-if="detail.status === 'CONFIRMING'" type="error" show-icon :closable="false" style="margin-bottom: 12px;">
          <template #title>
            存在 {{ detail.conflictCount }} 台设备在事件期间被人工调整至其他分组，回切时已保留现状。
            请核对下方“冲突保留”清单，确认「保留人工调整」后事件才能完成。
          </template>
        </el-alert>
        <el-alert v-if="detail.status === 'PENDING'" type="info" :closable="false" style="margin-bottom: 12px;">
          <template #title>事件已创建但尚未启用。启用是一次性原子操作：备用分组停用、与停办分组相同或范围内无在线设备时将整体拒绝，不会产生部分迁移。</template>
        </el-alert>

        <el-tabs v-model="activeResultTab">
          <el-tab-pane :label="`全部 (${eventDevices.length})`" name="ALL" />
          <el-tab-pane :label="`接管成功 (${detail.takeoverCount || 0})`" name="TAKEOVER" />
          <el-tab-pane :label="`未接管 (${detail.notTakeoverCount || 0})`" name="NOT_TAKEOVER" />
          <el-tab-pane :label="`已恢复 (${detail.restoredCount || 0})`" name="RESTORED" />
          <el-tab-pane :label="`冲突保留 (${detail.conflictCount || 0})`" name="CONFLICT" />
        </el-tabs>

        <el-table :data="filteredDevices" border size="small">
          <el-table-column prop="deviceCode" label="设备编号" width="120" />
          <el-table-column prop="deviceName" label="设备名称" min-width="140" show-overflow-tooltip />
          <el-table-column label="接管前分组（快照）" width="160">
            <template #default="{ row }">{{ row.originGroupName || '未分配' }}</template>
          </el-table-column>
          <el-table-column label="备用分组（快照）" width="140">
            <template #default="{ row }">{{ row.backupGroupName }}</template>
          </el-table-column>
          <el-table-column label="结果确认时所在分组" width="160">
            <template #default="{ row }">
              <span>{{ row.currentGroupName || (row.currentGroupId ? '分组ID:' + row.currentGroupId : '未分配') }}</span>
            </template>
          </el-table-column>
          <el-table-column label="设备状态" width="90">
            <template #default="{ row }">
              <el-tag v-if="row.deviceStatus !== null && row.deviceStatus !== undefined"
                      :type="row.deviceStatus === 1 ? 'success' : 'info'" size="small">
                {{ row.deviceStatus === 1 ? '在线' : '离线' }}
              </el-tag>
              <span v-else>—</span>
            </template>
          </el-table-column>
          <el-table-column label="逐台结果" width="110">
            <template #default="{ row }">
              <el-tag :type="resultTagType(row.result)" size="small">{{ resultText(row.result) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="200" show-overflow-tooltip />
        </el-table>

        <div style="margin-top: 20px; text-align: right;">
          <el-button v-if="detail.status === 'PENDING'" type="primary" :loading="actionLoading" @click="activate(detail)">
            启用应急接管
          </el-button>
          <el-button v-if="detail.status === 'ACTIVE'" type="warning" :loading="actionLoading" @click="rollback(detail)">
            执行回切
          </el-button>
          <el-button v-if="detail.status === 'ACTIVE'" @click="goChangeLog(detail)">
            查看本事件台账
          </el-button>
          <el-button v-if="detail.status === 'CONFIRMING'" type="warning" :loading="actionLoading" @click="rollback(detail)">
            重新回切
          </el-button>
          <el-button v-if="detail.status === 'CONFIRMING'" type="danger" :loading="actionLoading" @click="confirmRetain(detail)">
            确认保留人工调整并完成事件
          </el-button>
          <el-button v-if="detail.status === 'COMPLETED'" @click="goChangeLog(detail)">查看本事件台账</el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Warning } from '@element-plus/icons-vue'
import { emergencyEventApi, windowGroupApi } from '../api'

const route = useRoute()
const router = useRouter()

const events = ref([])
const loading = ref(false)
const allGroups = ref([])
const searchForm = reactive({ eventNo: '', status: '' })

const statusText = (s) => ({
  PENDING: '待启用',
  ACTIVE: '进行中',
  CONFIRMING: '待确认冲突',
  COMPLETED: '已完成'
}[s] || s)
const statusTagType = (s) => ({
  PENDING: 'info',
  ACTIVE: 'danger',
  CONFIRMING: 'warning',
  COMPLETED: 'success'
}[s] || 'info')
const resultText = (r) => ({
  NOT_TAKEOVER: '未接管',
  TAKEOVER: '接管成功',
  RESTORED: '已恢复',
  CONFLICT: '冲突保留'
}[r] || r)
const resultTagType = (r) => ({
  NOT_TAKEOVER: 'info',
  TAKEOVER: 'danger',
  RESTORED: 'success',
  CONFLICT: 'warning'
}[r] || 'info')

// 业务异常仍以 HTTP 200 返回，统一校验响应体 code
const checkBody = (res) => {
  const body = res.data
  if (body.code !== 200) {
    throw new Error(body.message || '操作失败')
  }
  return body
}

const loadEvents = async () => {
  loading.value = true
  try {
    const params = {}
    if (searchForm.eventNo) params.eventNo = searchForm.eventNo
    if (searchForm.status) params.status = searchForm.status
    const res = await emergencyEventApi.getList(params)
    checkBody(res)
    events.value = res.data.data
  } catch (e) {
    ElMessage.error('事件列表加载失败')
  } finally {
    loading.value = false
  }
}

const resetSearch = () => {
  searchForm.eventNo = ''
  searchForm.status = ''
  loadEvents()
}

// ============ 创建 ============
const createVisible = ref(false)
const creating = ref(false)
const createFormRef = ref(null)
const preview = ref(null)
const createForm = reactive({
  stopWindowGroupId: null,
  backupWindowGroupId: null,
  startReason: '',
  operator: ''
})
const createRules = {
  stopWindowGroupId: [{ required: true, message: '请选择停办分组', trigger: 'change' }],
  backupWindowGroupId: [{ required: true, message: '请选择备用分组', trigger: 'change' }],
  startReason: [{ required: true, message: '请选择开始原因', trigger: 'change' }],
  operator: [{ required: true, message: '请输入操作人', trigger: 'blur' }]
}

// 停办分组只能选当前启用的分组；备用分组展示全部分组（停用的禁用）
const stopGroupOptions = computed(() => allGroups.value.filter(g => g.status === 1))
const backupGroupOptions = computed(() => allGroups.value)

const loadGroups = async () => {
  try {
    const res = await windowGroupApi.getAll()
    checkBody(res)
    allGroups.value = res.data.data
  } catch (e) {
    ElMessage.error('窗口分组加载失败')
  }
}

const openCreateDialog = () => {
  Object.assign(createForm, {
    stopWindowGroupId: null,
    backupWindowGroupId: null,
    startReason: '',
    operator: ''
  })
  preview.value = null
  createVisible.value = true
}

const onStopGroupChange = async (id) => {
  if (!id) {
    preview.value = null
    return
  }
  try {
    const res = await emergencyEventApi.preview(id)
    checkBody(res)
    preview.value = res.data.data
  } catch (e) {
    preview.value = null
  }
}

const submitCreate = async () => {
  if (!createFormRef.value) return
  await createFormRef.value.validate(async (valid) => {
    if (!valid) return
    if (createForm.stopWindowGroupId === createForm.backupWindowGroupId) {
      ElMessage.error('备用分组不能与停办分组相同')
      return
    }
    creating.value = true
    try {
      const res = await emergencyEventApi.create({ ...createForm })
      checkBody(res)
      ElMessage.success('应急事件已创建（待启用），请在详情中执行启用')
      createVisible.value = false
      await loadEvents()
      openDetail(res.data.data)
    } catch (e) {
      ElMessage.error(e.message || '创建失败')
    } finally {
      creating.value = false
    }
  })
}

// ============ 启用 / 回切 / 确认 ============
const activate = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确认启用事件 ${row.eventNo}？系统将把停办分组「${row.stopWindowGroupName}」内当前在线的设备一次性接管至「${row.backupWindowGroupName}」，离线设备不迁移并列入未接管清单。`,
      '启用应急接管',
      { type: 'warning', confirmButtonText: '确认启用', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  try {
    const res = await emergencyEventApi.activate(row.id, { operator: row.operator })
    checkBody(res)
    ElMessage.success(res.data.message || '应急接管已启用')
    await loadEvents()
    if (detailVisible.value && detail.value && detail.value.id === row.id) {
      await loadDetail(row.id)
    }
  } catch (e) {
    ElMessage.error(e.message || '启用失败，整个操作已回滚，未产生部分迁移')
  }
}

const rollback = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确认对事件 ${row.eventNo} 执行回切？仅会恢复当前仍在备用分组「${row.backupWindowGroupName}」且未被人工再次调整的设备；事件期间被人工改到其他分组的设备保留现状并列为冲突项。`,
      '停办结束回切',
      { type: 'warning', confirmButtonText: '执行回切', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  try {
    const res = await emergencyEventApi.rollback(row.id, { operator: row.operator })
    checkBody(res)
    if (res.data.data.status === 'CONFIRMING') {
      ElMessageBox.alert(res.data.message, '回切完成，存在冲突', { type: 'warning' })
    } else {
      ElMessage.success(res.data.message || '回切完成')
    }
    await loadEvents()
    if (detailVisible.value && detail.value && detail.value.id === row.id) {
      await loadDetail(row.id)
    }
  } catch (e) {
    ElMessage.error(e.message || '回切失败')
  }
}

const confirmRetain = async (row) => {
  try {
    await ElMessageBox.confirm(
      '确认保留冲突设备的人工调整结果？确认后这些设备不会被强制回切，事件将标记为已完成；已完成事件不能再次启用或回切，逐台结果仍可在详情中查看。',
      '确认保留人工调整',
      {
        type: 'warning',
        confirmButtonText: '确认保留并完成事件',
        cancelButtonText: '取消',
        distinguishCancelAndClose: true
      }
    )
  } catch (e) {
    return
  }
  try {
    const res = await emergencyEventApi.confirm(row.id, { operator: row.operator })
    checkBody(res)
    ElMessage.success(res.data.message || '事件已完成')
    await loadEvents()
    await loadDetail(row.id)
  } catch (e) {
    ElMessage.error(e.message || '确认失败')
  }
}

const remove = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除待启用事件 ${row.eventNo}？启用后的事件不可删除。`, '提示', { type: 'warning' })
    await emergencyEventApi.delete(row.id)
    ElMessage.success('删除成功')
    loadEvents()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '删除失败')
  }
}

// ============ 详情 ============
const detailVisible = ref(false)
const detailLoading = ref(false)
const actionLoading = ref(false)
const detail = ref(null)
const eventDevices = ref([])
const activeResultTab = ref('ALL')

const detailTitle = computed(() => detail.value ? `应急事件详情 - ${detail.value.eventNo}` : '应急事件详情')

const filteredDevices = computed(() => {
  if (activeResultTab.value === 'ALL') return eventDevices.value
  return eventDevices.value.filter(d => d.result === activeResultTab.value)
})

const openDetail = async (row) => {
  detailVisible.value = true
  await loadDetail(row.id)
}

const loadDetail = async (id) => {
  detailLoading.value = true
  try {
    const [evRes, devRes] = await Promise.all([
      emergencyEventApi.getById(id),
      emergencyEventApi.getDevices(id)
    ])
    checkBody(evRes)
    checkBody(devRes)
    detail.value = evRes.data.data
    eventDevices.value = devRes.data.data
    activeResultTab.value = 'ALL'
  } catch (e) {
    ElMessage.error(e.message || '详情加载失败')
  } finally {
    detailLoading.value = false
  }
}

const goChangeLog = (row) => {
  router.push({ path: '/change-log', query: { emergencyEventId: row.id } })
}

onMounted(async () => {
  await loadGroups()
  await loadEvents()
  if (route.query.eventId) {
    openDetail({ id: Number(route.query.eventId) })
  }
})
</script>

<style scoped>
.conflict-num {
  color: #e6a23c;
  font-weight: 600;
}
.mb-4 {
  margin-bottom: 12px;
}
</style>
