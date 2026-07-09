<template>
  <div>
    <el-card>
      <template #header>
        <div class="flex justify-between items-center">
          <span>窗口分组列表</span>
          <el-button type="primary" @click="showAddDialog = true">添加分组</el-button>
        </div>
      </template>

      <el-table :data="windowGroups" border>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="groupCode" label="分组编码" />
        <el-table-column prop="groupName" label="分组名称" />
        <el-table-column prop="description" label="描述" />
        <el-table-column prop="hallName" label="所属大厅" />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sortOrder" label="排序" width="80" />
        <el-table-column prop="createdAt" label="创建时间" width="180" />
        <el-table-column label="操作" width="200">
          <template #default="{ row }">
            <el-button size="small" @click="showEditDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" @click="deleteGroup(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="showAddDialog" title="添加窗口分组" width="500px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="分组编码" prop="groupCode">
          <el-input v-model="form.groupCode" />
        </el-form-item>
        <el-form-item label="分组名称" prop="groupName">
          <el-input v-model="form.groupName" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input type="textarea" v-model="form.description" />
        </el-form-item>
        <el-form-item label="所属大厅">
          <el-input v-model="form.hallName" />
        </el-form-item>
        <el-form-item label="排序号">
          <el-input-number v-model="form.sortOrder" :min="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status">
            <el-option label="启用" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddDialog = false">取消</el-button>
        <el-button type="primary" @click="saveGroup">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { windowGroupApi } from '../api'

const windowGroups = ref([])
const showAddDialog = ref(false)
const formRef = ref(null)

const form = reactive({
  id: null,
  groupCode: '',
  groupName: '',
  description: '',
  hallName: '',
  sortOrder: 0,
  status: 1
})

const rules = {
  groupCode: [{ required: true, message: '请输入分组编码', trigger: 'blur' }],
  groupName: [{ required: true, message: '请输入分组名称', trigger: 'blur' }]
}

const loadWindowGroups = async () => {
  try {
    const result = await windowGroupApi.getAll()
    windowGroups.value = result.data.data
  } catch (error) {
    ElMessage.error('加载失败')
  }
}

const showEditDialog = (row) => {
  Object.assign(form, row)
  showAddDialog.value = true
}

const saveGroup = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    try {
      if (form.id) {
        await windowGroupApi.update(form)
        ElMessage.success('更新成功')
      } else {
        await windowGroupApi.create(form)
        ElMessage.success('创建成功')
      }
      showAddDialog.value = false
      loadWindowGroups()
      resetForm()
    } catch (error) {
      ElMessage.error('操作失败')
    }
  })
}

const resetForm = () => {
  form.id = null
  form.groupCode = ''
  form.groupName = ''
  form.description = ''
  form.hallName = ''
  form.sortOrder = 0
  form.status = 1
}

const deleteGroup = async (row) => {
  await ElMessageBox.confirm('确定删除该分组？', '提示', { type: 'warning' })
  try {
    await windowGroupApi.delete(row.id)
    ElMessage.success('删除成功')
    loadWindowGroups()
  } catch (error) {
    ElMessage.error('删除失败')
  }
}

onMounted(() => {
  loadWindowGroups()
})
</script>