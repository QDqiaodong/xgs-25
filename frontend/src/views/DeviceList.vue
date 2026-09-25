<template>
  <div>
    <el-card>
      <template #header>
        <div class="flex justify-between items-center">
          <span>设备列表</span>
          <el-button type="primary" @click="showAddDialog = true">添加设备</el-button>
        </div>
      </template>
      
      <el-form :inline="true" :model="searchForm" class="mb-4">
        <el-form-item label="设备编号">
          <el-input v-model="searchForm.deviceCode" placeholder="请输入设备编号" @keyup.enter="loadDevices" />
        </el-form-item>
        <el-form-item label="窗口分组">
          <el-select v-model="searchForm.windowGroupId" placeholder="请选择窗口分组">
            <el-option label="全部" :value="''" />
            <el-option v-for="group in windowGroups" :key="group.id" :label="group.groupName" :value="group.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="业务标签">
          <el-select v-model="searchTagId" placeholder="按业务标签筛选">
            <el-option label="全部" :value="''" />
            <el-option v-for="tag in businessTags" :key="tag.id" :label="tag.tagName" :value="tag.id" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadDevices">搜索</el-button>
          <el-button @click="resetSearch">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="devices" border>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="deviceCode" label="设备编号" />
        <el-table-column prop="deviceName" label="设备名称" />
        <el-table-column prop="screenSpec" label="屏幕规格" />
        <el-table-column prop="hallName" label="所属大厅" />
        <el-table-column prop="windowGroupName" label="窗口分组">
          <template #default="{ row }">
            <span>{{ row.windowGroupName || '未分配' }}</span>
            <el-tooltip v-if="row.emergencyStatus" placement="top">
              <template #content>
                <span v-if="row.emergencyStatus === 'TAKEN_OVER'">
                  应急接管中：事件 {{ row.emergencyEventNo }}（停办分组 {{ row.emergencyStopGroupName }}）
                </span>
                <span v-else-if="row.emergencyStatus === 'NOT_TAKEN_OVER'">
                  事件 {{ row.emergencyEventNo }} 范围内设备，启用时离线未接管，待后续处置
                </span>
                <span v-else>
                  事件 {{ row.emergencyEventNo }} 回切存在冲突，待确认「保留人工调整」
                </span>
              </template>
              <el-tag :type="badgeType(row.emergencyStatus)"
                      size="small" effect="dark" style="margin-left: 6px;">
                {{ badgeText(row.emergencyStatus) }}
              </el-tag>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'">
              {{ row.status === 1 ? '在线' : '离线' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="tags" label="业务标签">
          <template #default="{ row }">
            <el-tag v-for="tag in row.tags" :key="tag.id" :style="{ backgroundColor: tag.tagColor, color: '#fff' }">
              {{ tag.tagName }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="180" />
        <el-table-column label="操作" width="280">
          <template #default="{ row }">
            <el-button size="small" @click="showEditDialog(row)">编辑</el-button>
            <el-button size="small" @click="openBindTagDialog(row)">绑定标签</el-button>
            <el-button size="small" @click="openChangeWindowDialog(row)">变更窗口</el-button>
            <el-button size="small" type="danger" @click="deleteDevice(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="showAddDialog" title="添加设备" width="500px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="设备编号" prop="deviceCode">
          <el-input v-model="form.deviceCode" />
        </el-form-item>
        <el-form-item label="设备名称" prop="deviceName">
          <el-input v-model="form.deviceName" />
        </el-form-item>
        <el-form-item label="屏幕规格">
          <el-input v-model="form.screenSpec" />
        </el-form-item>
        <el-form-item label="所属大厅">
          <el-input v-model="form.hallName" />
        </el-form-item>
        <el-form-item label="窗口分组">
          <el-select v-model="form.windowGroupId" placeholder="请选择窗口分组" :disabled="!!form.id">
            <el-option v-for="group in windowGroups" :key="group.id" :label="group.groupName" :value="group.id" />
          </el-select>
          <div v-if="form.id" style="color: #e6a23c; font-size: 12px; line-height: 1.4;">
            编辑设备不直接修改窗口分组，请使用“变更窗口”（会记录台账并与应急接管联动）
          </div>
        </el-form-item>
        <el-form-item label="硬件规格">
          <el-input type="textarea" v-model="form.hardwareSpec" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status">
            <el-option label="在线" :value="1" />
            <el-option label="离线" :value="0" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddDialog = false">取消</el-button>
        <el-button type="primary" @click="saveDevice">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showBindTagDialog" title="绑定业务标签" width="500px">
      <el-form label-width="100px">
        <el-form-item label="设备信息">
          <el-tag type="info">{{ bindTagForm.deviceCode }} - {{ bindTagForm.deviceName }}</el-tag>
        </el-form-item>
        <el-form-item label="业务标签">
          <el-checkbox-group v-model="bindTagForm.tagIds">
            <el-checkbox v-for="tag in businessTags" :key="tag.id" :label="tag.id">
              <span :style="{ color: tag.tagColor }">{{ tag.tagName }}</span>
            </el-checkbox>
          </el-checkbox-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showBindTagDialog = false">取消</el-button>
        <el-button type="primary" @click="bindTags">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showChangeWindowDialog" title="变更窗口分组" width="500px">
      <el-form :model="changeWindowForm" label-width="100px">
        <el-form-item label="设备信息">
          <el-tag type="info">{{ changeWindowForm.deviceCode }}</el-tag>
        </el-form-item>
        <el-form-item v-if="changeWindowForm.emergencyStatus" label="应急状态">
          <el-tag :type="changeWindowForm.emergencyStatus === 'TAKEN_OVER' ? 'danger' : 'warning'">
            {{ changeWindowForm.emergencyStatus === 'TAKEN_OVER' ? '应急接管中'
              : (changeWindowForm.emergencyStatus === 'NOT_TAKEN_OVER' ? '应急未接管' : '待回切确认') }}
            （事件 {{ changeWindowForm.emergencyEventNo }}）
          </el-tag>
        </el-form-item>
        <el-form-item label="当前分组">
          <el-tag type="warning">{{ changeWindowForm.currentWindowGroup }}</el-tag>
        </el-form-item>
        <el-form-item label="新窗口分组">
          <el-select v-model="changeWindowForm.newWindowGroupId" placeholder="请选择新窗口分组">
            <el-option v-for="group in windowGroups" :key="group.id" :label="group.groupName" :value="group.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="变更原因">
          <el-input type="textarea" v-model="changeWindowForm.changeReason" />
        </el-form-item>
        <el-form-item label="操作人">
          <el-input v-model="changeWindowForm.operator" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showChangeWindowDialog = false">取消</el-button>
        <el-button type="primary" @click="changeWindowGroup">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deviceApi, windowGroupApi, businessTagApi, windowChangeLogApi } from '../api'

const devices = ref([])
const windowGroups = ref([])
const businessTags = ref([])

const badgeType = (s) => ({
  TAKEN_OVER: 'danger',
  CONFLICT_PENDING: 'warning',
  NOT_TAKEN_OVER: 'info'
}[s] || 'info')
const badgeText = (s) => ({
  TAKEN_OVER: '应急接管中',
  CONFLICT_PENDING: '待回切确认',
  NOT_TAKEN_OVER: '应急未接管'
}[s] || '应急')

const showAddDialog = ref(false)
const showBindTagDialog = ref(false)
const showChangeWindowDialog = ref(false)

const searchForm = reactive({
  deviceCode: '',
  windowGroupId: ''
})

const searchTagId = ref('')

const formRef = ref(null)
const form = reactive({
  id: null,
  deviceCode: '',
  deviceName: '',
  screenSpec: '',
  hallName: '',
  windowGroupId: null,
  hardwareSpec: '',
  status: 1
})

const bindTagForm = reactive({
  deviceId: null,
  deviceCode: '',
  deviceName: '',
  tagIds: []
})

const changeWindowForm = reactive({
  deviceId: null,
  deviceCode: '',
  currentWindowGroup: '',
  newWindowGroupId: null,
  changeReason: '',
  operator: '',
  emergencyStatus: '',
  emergencyEventNo: ''
})

const rules = {
  deviceCode: [{ required: true, message: '请输入设备编号', trigger: 'blur' }],
  deviceName: [{ required: true, message: '请输入设备名称', trigger: 'blur' }]
}

const loadDevices = async () => {
  try {
    let result
    if (searchTagId.value) {
      result = await deviceApi.getByTag(searchTagId.value)
    } else {
      const params = {}
      if (searchForm.deviceCode) params.deviceCode = searchForm.deviceCode
      if (searchForm.windowGroupId) params.windowGroupId = searchForm.windowGroupId
      result = await deviceApi.getList(params)
    }
    devices.value = result.data.data
  } catch (error) {
    ElMessage.error('加载失败')
  }
}

const loadWindowGroups = async () => {
  try {
    const result = await windowGroupApi.getList()
    windowGroups.value = result.data.data
  } catch (error) {
    ElMessage.error('加载窗口分组失败')
  }
}

const loadBusinessTags = async () => {
  try {
    const result = await businessTagApi.getList()
    businessTags.value = result.data.data
  } catch (error) {
    ElMessage.error('加载业务标签失败')
  }
}

const resetSearch = () => {
  searchForm.deviceCode = ''
  searchForm.windowGroupId = ''
  searchTagId.value = ''
  loadDevices()
}

const showEditDialog = (row) => {
  Object.assign(form, row)
  showAddDialog.value = true
}

const saveDevice = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    try {
      if (form.id) {
        await deviceApi.update(form)
        ElMessage.success('更新成功')
      } else {
        await deviceApi.create(form)
        ElMessage.success('创建成功')
      }
      showAddDialog.value = false
      loadDevices()
      resetForm()
    } catch (error) {
      ElMessage.error('操作失败')
    }
  })
}

const resetForm = () => {
  form.id = null
  form.deviceCode = ''
  form.deviceName = ''
  form.screenSpec = ''
  form.hallName = ''
  form.windowGroupId = null
  form.hardwareSpec = ''
  form.status = 1
}

const openBindTagDialog = async (row) => {
  bindTagForm.deviceId = row.id
  bindTagForm.deviceCode = row.deviceCode
  bindTagForm.deviceName = row.deviceName
  bindTagForm.tagIds = row.tags.map(t => t.id)
  showBindTagDialog.value = true
}

const bindTags = async () => {
  try {
    await businessTagApi.bind(bindTagForm.deviceId, bindTagForm.tagIds)
    ElMessage.success('绑定成功')
    showBindTagDialog.value = false
    loadDevices()
  } catch (error) {
    ElMessage.error('绑定失败')
  }
}

const openChangeWindowDialog = (row) => {
  changeWindowForm.deviceId = row.id
  changeWindowForm.deviceCode = row.deviceCode
  changeWindowForm.currentWindowGroup = row.windowGroupName || '未分配'
  changeWindowForm.newWindowGroupId = row.windowGroupId
  changeWindowForm.changeReason = ''
  changeWindowForm.operator = ''
  changeWindowForm.emergencyStatus = row.emergencyStatus || ''
  changeWindowForm.emergencyEventNo = row.emergencyEventNo || ''
  showChangeWindowDialog.value = true
}

const doChange = async (force) => {
  return windowChangeLogApi.change({
    deviceId: changeWindowForm.deviceId,
    newWindowGroupId: changeWindowForm.newWindowGroupId,
    changeReason: changeWindowForm.changeReason,
    operator: changeWindowForm.operator || 'admin',
    force
  })
}

const changeWindowGroup = async () => {
  try {
    const res = await doChange(false)
    const body = res.data
    if (body.code === 4091) {
      // 设备处于应急接管中：不静默覆盖，需要工作人员显式确认
      try {
        await ElMessageBox.confirm(body.message, '应急接管期间人工调整', {
          type: 'warning',
          confirmButtonText: '确认人工调整（回切时列为冲突保留）',
          cancelButtonText: '取消',
          distinguishCancelAndClose: true
        })
      } catch (e) {
        return
      }
      try {
        const res2 = await doChange(true)
        if (res2.data.code !== 200) {
          ElMessage.error(res2.data.message || '变更失败')
          return
        }
        ElMessage.warning('已按人工调整执行，该设备回切时将列为冲突项并保留现状')
        showChangeWindowDialog.value = false
        loadDevices()
      } catch (e2) {
        ElMessage.error(e2.response?.data?.message || '变更失败')
      }
      return
    }
    if (body.code !== 200) {
      ElMessage.error(body.message || '变更失败')
      return
    }
    ElMessage.success('变更成功')
    showChangeWindowDialog.value = false
    loadDevices()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '变更失败')
  }
}

const deleteDevice = async (row) => {
  await ElMessageBox.confirm('确定删除该设备？', '提示', { type: 'warning' })
  try {
    await deviceApi.delete(row.id)
    ElMessage.success('删除成功')
    loadDevices()
  } catch (error) {
    ElMessage.error('删除失败')
  }
}

onMounted(() => {
  loadDevices()
  loadWindowGroups()
  loadBusinessTags()
})
</script>