<template>
  <div class="categories-container" v-loading="loading">
    <el-card class="tree-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">Cấu trúc cây danh mục văn bản</span>
          <el-button v-if="hasWritePermission" type="primary" @click="openCreateRootDialog">
            <el-icon><Plus /></el-icon> Thêm danh mục gốc
          </el-button>
        </div>
      </template>

      <!-- Category Tree -->
      <el-tree
        :data="categoryTree"
        node-key="id"
        default-expand-all
        :expand-on-click-node="false"
        :props="defaultProps"
        class="custom-tree"
      >
        <template #default="{ data }">
          <span class="custom-tree-node">
            <span class="node-label">
              <el-icon class="folder-icon"><Folder /></el-icon>
              <span>{{ data.name }}</span>
              <span v-if="data.description" class="node-desc">({{ data.description }})</span>
            </span>
            <span v-if="hasWritePermission" class="node-actions">
              <el-button
                type="text"
                size="small"
                @click="openAddChildDialog(data)"
              >
                Thêm con
              </el-button>
              <el-button
                type="text"
                size="small"
                style="color: #e6a23c;"
                @click="openEditDialog(data)"
              >
                Sửa
              </el-button>
              <el-popconfirm
                title="Bạn chắc chắn muốn xoá danh mục này?"
                confirm-button-text="Xóa"
                cancel-button-text="Hủy"
                @confirm="handleDelete(data.id)"
              >
                <template #reference>
                  <el-button type="text" size="small" style="color: #f56c6c;">
                    Xóa
                  </el-button>
                </template>
              </el-popconfirm>
            </span>
          </span>
        </template>
      </el-tree>
    </el-card>

    <!-- Create/Edit Dialog -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="450px"
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
      >
        <el-form-item v-if="parentCategoryName" label="Danh mục cha">
          <el-input v-model="parentCategoryName" disabled />
        </el-form-item>

        <el-form-item label="Tên danh mục" prop="name">
          <el-input v-model="form.name" placeholder="Ví dụ: Tài liệu Pháp lý, Hợp đồng..." />
        </el-form-item>

        <el-form-item label="Mô tả" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            placeholder="Mô tả ngắn gọn về loại tài liệu trong danh mục này..."
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">Hủy</el-button>
          <el-button type="primary" :loading="submitLoading" @click="handleSubmit">
            Lưu
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import axios from '../api/axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { useAuthStore } from '../stores/auth'

const authStore = useAuthStore()
const hasWritePermission = computed(() => {
  return authStore.isAdmin || authStore.isManager
})

const loading = ref(false)
const categoryTree = ref<any[]>([])
const defaultProps = {
  children: 'children',
  label: 'name',
}

// Dialog
const dialogVisible = ref(false)
const dialogType = ref<'create_root' | 'create_child' | 'edit'>('create_root')
const submitLoading = ref(false)
const formRef = ref<FormInstance>()

const parentCategoryName = ref('')
const currentParentNode = ref<any>(null)
const currentEditNode = ref<any>(null)

const form = reactive({
  name: '',
  description: '',
  parentId: null as number | null,
})

// Check sibling duplicates in UI
const validateSiblingName = (_rule: any, value: any, callback: any) => {
  let siblings: any[] = []
  if (dialogType.value === 'create_root') {
    siblings = categoryTree.value
  } else if (dialogType.value === 'create_child' && currentParentNode.value) {
    siblings = currentParentNode.value.children || []
  } else if (dialogType.value === 'edit' && currentEditNode.value) {
    // Find siblings of current node
    const parentId = currentEditNode.value.parentId
    if (!parentId) {
      siblings = categoryTree.value
    } else {
      const parent = findNodeById(categoryTree.value, parentId)
      siblings = parent ? (parent.children || []) : []
    }
  }

  const isDuplicate = siblings.some(node => {
    // Skip checking self in edit mode
    if (dialogType.value === 'edit' && node.id === currentEditNode.value.id) {
      return false
    }
    return node.name.toLowerCase().trim() === value.toLowerCase().trim()
  })

  if (isDuplicate) {
    callback(new Error('Tên danh mục đã tồn tại trong cùng cấp thư mục này!'))
  } else {
    callback()
  }
}

const rules = reactive<FormRules>({
  name: [
    { required: true, message: 'Vui lòng nhập tên danh mục', trigger: 'blur' },
    { max: 150, message: 'Tên danh mục không được dài quá 150 ký tự', trigger: 'blur' },
    { validator: validateSiblingName, trigger: 'blur' }
  ]
})

const dialogTitle = computed(() => {
  if (dialogType.value === 'create_root') return 'Thêm danh mục gốc'
  if (dialogType.value === 'create_child') return 'Thêm danh mục con'
  return 'Chỉnh sửa danh mục'
})

// Helper: Traverse tree to find node by ID
const findNodeById = (nodes: any[], id: number): any => {
  for (const node of nodes) {
    if (node.id === id) return node
    if (node.children && node.children.length > 0) {
      const found = findNodeById(node.children, id)
      if (found) return found
    }
  }
  return null
}

const loadCategoryTree = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/categories/tree')
    categoryTree.value = res.data.data
  } catch (err) {
    ElMessage.error('Không thể lấy danh sách cây danh mục')
    console.error(err)
  } finally {
    loading.value = false
  }
}

const openCreateRootDialog = () => {
  dialogType.value = 'create_root'
  parentCategoryName.value = ''
  currentParentNode.value = null
  currentEditNode.value = null
  
  form.name = ''
  form.description = ''
  form.parentId = null
  
  dialogVisible.value = true
}

const openAddChildDialog = (parentData: any) => {
  dialogType.value = 'create_child'
  parentCategoryName.value = parentData.name
  currentParentNode.value = parentData
  currentEditNode.value = null
  
  form.name = ''
  form.description = ''
  form.parentId = parentData.id
  
  dialogVisible.value = true
}

const openEditDialog = (data: any) => {
  dialogType.value = 'edit'
  currentEditNode.value = data
  currentParentNode.value = null
  
  if (data.parentId) {
    const parent = findNodeById(categoryTree.value, data.parentId)
    parentCategoryName.value = parent ? parent.name : ''
  } else {
    parentCategoryName.value = ''
  }

  form.name = data.name
  form.description = data.description
  form.parentId = data.parentId

  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true
      try {
        if (dialogType.value === 'create_root' || dialogType.value === 'create_child') {
          await axios.post('/api/v1/categories', form)
          ElMessage.success('Tạo danh mục thành công')
        } else {
          await axios.put(`/api/v1/categories/${currentEditNode.value.id}`, form)
          ElMessage.success('Cập nhật danh mục thành công')
        }
        dialogVisible.value = false
        loadCategoryTree()
      } catch (err: any) {
        ElMessage.error(err.response?.data?.message || 'Có lỗi xảy ra khi lưu danh mục')
      } finally {
        submitLoading.value = false
      }
    }
  })
}

const handleDelete = async (id: number) => {
  try {
    await axios.delete(`/api/v1/categories/${id}`)
    ElMessage.success('Xóa danh mục thành công')
    loadCategoryTree()
  } catch (err: any) {
    // BR-03 will be triggered here if there are active children or active docs
    const errMsg = err.response?.data?.message || 'Không thể xóa danh mục'
    ElMessageBox.alert(errMsg, 'Lỗi ràng buộc logic (BR-03)', {
      confirmButtonText: 'Đã hiểu',
      type: 'error',
    })
  }
}

onMounted(() => {
  loadCategoryTree()
})
</script>

<style scoped>
.categories-container {
  padding: 10px 0;
}

.tree-card {
  padding: 12px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  font-size: 16px;
  font-weight: 700;
  color: #1e293b;
}

.custom-tree {
  margin-top: 10px;
}

.custom-tree-node {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 14px;
  padding-right: 8px;
}

.node-label {
  display: flex;
  align-items: center;
  gap: 8px;
}

.folder-icon {
  color: #f59e0b;
}

.node-desc {
  font-size: 12px;
  color: #94a3b8;
  margin-left: 8px;
}

.node-actions {
  display: flex;
  gap: 16px;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
