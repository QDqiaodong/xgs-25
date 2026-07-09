<template>
  <div>
    <el-card>
      <template #header>
        <div class="flex justify-between items-center">
          <span>业务备注标签列表</span>
          <el-button type="primary" @click="showAddDialog = true">添加标签</el-button>
        </div>
      </template>

      <el-table :data="businessTags" border>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="tagCode" label="标签编码" />
        <el-table-column prop="tagName" label="标签名称" />
        <el-table-column prop="tagColor" label="标签颜色" width="120">
          <template #default="{ row }">
            <span class="color-box" :style="{ backgroundColor: row.tagColor }"></span>
            {{ row.tagColor }}
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" />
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
            <el-button size="small" type="danger" @click="deleteTag(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="showAddDialog" title="添加业务标签" width="500px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="标签编码" prop="tagCode">
          <el-input v-model="form.tagCode" />
        </el-form-item>
        <el-form-item label="标签名称" prop="tagName">
          <el-input v-model="form.tagName" />
        </el-form-item>
        <el-form-item label="标签颜色">
          <el-color-picker v-model="form.tagColor" show-alpha />
        </el-form-item>
        <el-form-item label="描述">
          <el-input type="textarea" v-model="form.description" />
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
        <el-button type="primary" @click="saveTag">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { businessTagApi } from '../api'

const businessTags = ref([])
const showAddDialog = ref(false)
const formRef = ref(null)

const form = reactive({
  id: null,
  tagCode: '',
  tagName: '',
  tagColor: '#409EFF',
  description: '',
  sortOrder: 0,
  status: 1
})

const rules = {
  tagCode: [{ required: true, message: '请输入标签编码', trigger: 'blur' }],
  tagName: [{ required: true, message: '请输入标签名称', trigger: 'blur' }]
}

const loadBusinessTags = async () => {
  try {
    const result = await businessTagApi.getAll()
    businessTags.value = result.data.data
  } catch (error) {
    ElMessage.error('加载失败')
  }
}

const showEditDialog = (row) => {
  Object.assign(form, row)
  showAddDialog.value = true
}

const saveTag = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    try {
      if (form.id) {
        await businessTagApi.update(form)
        ElMessage.success('更新成功')
      } else {
        await businessTagApi.create(form)
        ElMessage.success('创建成功')
      }
      showAddDialog.value = false
      loadBusinessTags()
      resetForm()
    } catch (error) {
      ElMessage.error('操作失败')
    }
  })
}

const resetForm = () => {
  form.id = null
  form.tagCode = ''
  form.tagName = ''
  form.tagColor = '#409EFF'
  form.description = ''
  form.sortOrder = 0
  form.status = 1
}

const deleteTag = async (row) => {
  await ElMessageBox.confirm('确定删除该标签？', '提示', { type: 'warning' })
  try {
    await businessTagApi.delete(row.id)
    ElMessage.success('删除成功')
    loadBusinessTags()
  } catch (error) {
    ElMessage.error('删除失败')
  }
}

onMounted(() => {
  loadBusinessTags()
})
</script>

<style scoped>
.color-box {
  display: inline-block;
  width: 20px;
  height: 20px;
  border-radius: 4px;
  margin-right: 8px;
  vertical-align: middle;
}
</style>