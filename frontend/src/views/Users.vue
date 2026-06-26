<template>
  <div class="users-container">
    <el-card class="table-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">Quản lý người dùng hệ thống</span>
          <el-button type="primary" @click="openCreateDialog">
            <el-icon><Plus /></el-icon> Thêm người dùng mới
          </el-button>
        </div>
      </template>

      <!-- Users Table -->
      <el-table v-loading="loading" :data="tableData" border stripe style="width: 100%">
        <el-table-column prop="username" label="Tên tài khoản" width="150" />
        <el-table-column prop="fullName" label="Họ và tên" min-width="180" show-overflow-tooltip />
        <el-table-column prop="email" label="Email" min-width="200" show-overflow-tooltip />
        <el-table-column prop="department" label="Phòng ban" width="150" show-overflow-tooltip />
        <el-table-column prop="roles" label="Vai trò" width="180">
          <template #default="{ row }">
            <el-tag
              v-for="role in row.roles"
              :key="role"
              :type="getRoleTagType(role)"
              class="role-tag"
            >
              {{ getRoleLabel(role) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="enabled" label="Trạng thái" width="120" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.enabled"
              active-text="Mở"
              inactive-text="Khóa"
              inline-prompt
              @change="handleToggleStatus(row)"
            />
          </template>
        </el-table-column>
        <el-table-column label="Thao tác" width="220" fixed="right" align="center">
          <template #default="{ row }">
            <el-button size="small" type="warning" @click="openEditDialog(row)">
              Sửa
            </el-button>
            <el-button size="small" type="danger" @click="handleResetPassword(row.id, row.username)">
              Reset Pass
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- Pagination -->
      <div class="pagination-container">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.size"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="pagination.total"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>

    <!-- Create/Edit Dialog -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogType === 'create' ? 'Tạo tài khoản người dùng' : 'Cập nhật tài khoản'"
      width="500px"
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="formRules"
        label-position="top"
      >
        <el-form-item v-if="dialogType === 'create'" label="Tên tài khoản (Username)" prop="username">
          <el-input v-model="form.username" placeholder="Nhập tên đăng nhập viết liền không dấu" />
        </el-form-item>

        <el-form-item v-if="dialogType === 'create'" label="Mật khẩu khởi tạo" prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="Nhập mật khẩu (tối thiểu 6 ký tự)" />
        </el-form-item>

        <el-form-item label="Họ và tên" prop="fullName">
          <el-input v-model="form.fullName" placeholder="Nhập họ và tên đầy đủ" />
        </el-form-item>

        <el-form-item label="Email" prop="email">
          <el-input v-model="form.email" placeholder="Nhập địa chỉ email liên hệ" />
        </el-form-item>

        <el-form-item label="Phòng ban" prop="department">
          <el-input v-model="form.department" placeholder="Ví dụ: Phòng Kế hoạch, Phòng Nhân sự..." />
        </el-form-item>

        <el-form-item label="Phân quyền vai trò" prop="roles">
          <el-select
            v-model="form.roles"
            multiple
            placeholder="Chọn ít nhất một vai trò"
            style="width: 100%"
          >
            <el-option label="Quản trị viên (ADMIN)" value="ROLE_ADMIN" />
            <el-option label="Quản lý (MANAGER)" value="ROLE_MANAGER" />
            <el-option label="Nhân viên (USER)" value="ROLE_USER" />
          </el-select>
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
import { ref, reactive, onMounted } from 'vue'
import axios from '../api/axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'

const loading = ref(false)
const tableData = ref<any[]>([])

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0,
})

// Dialog
const dialogVisible = ref(false)
const dialogType = ref<'create' | 'edit'>('create')
const submitLoading = ref(false)
const formRef = ref<FormInstance>()

const form = reactive({
  id: null as number | null,
  username: '',
  password: '',
  fullName: '',
  email: '',
  department: '',
  roles: [] as string[],
})

const formRules = reactive<FormRules>({
  username: [
    { required: true, message: 'Vui lòng nhập tên tài khoản', trigger: 'blur' },
    { min: 3, max: 50, message: 'Độ dài từ 3 đến 50 ký tự', trigger: 'blur' }
  ],
  password: [
    { required: true, message: 'Vui lòng nhập mật khẩu', trigger: 'blur' },
    { min: 6, message: 'Độ dài tối thiểu 6 ký tự', trigger: 'blur' }
  ],
  fullName: [
    { required: true, message: 'Vui lòng nhập họ tên', trigger: 'blur' }
  ],
  email: [
    { required: true, message: 'Vui lòng nhập email', trigger: 'blur' },
    { type: 'email', message: 'Định dạng email không chính xác', trigger: 'blur' }
  ],
  roles: [
    { required: true, message: 'Vui lòng chọn ít nhất một vai trò', trigger: 'change' }
  ]
})

// Format helpers
const getRoleLabel = (role: string) => {
  switch (role) {
    case 'ROLE_ADMIN': return 'Admin'
    case 'ROLE_MANAGER': return 'Manager'
    case 'ROLE_USER': return 'User'
    default: return role
  }
}

const getRoleTagType = (role: string) => {
  switch (role) {
    case 'ROLE_ADMIN': return 'danger'
    case 'ROLE_MANAGER': return 'warning'
    case 'ROLE_USER': return 'success'
    default: return 'info'
  }
}

// Fetch users list
const fetchUsers = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/users', {
      params: {
        page: pagination.page - 1, // backend is 0-indexed
        size: pagination.size,
      }
    })
    const pageData = res.data.data
    tableData.value = pageData.content
    pagination.total = pageData.totalElements
  } catch (err) {
    ElMessage.error('Không thể lấy danh sách người dùng')
    console.error(err)
  } finally {
    loading.value = false
  }
}

const handleSizeChange = (val: number) => {
  pagination.size = val
  pagination.page = 1
  fetchUsers()
}

const handleCurrentChange = (val: number) => {
  pagination.page = val
  fetchUsers()
}

// Toggle enabled status
const handleToggleStatus = async (row: any) => {
  try {
    const res = await axios.patch(`/api/v1/users/${row.id}/toggle-status`)
    ElMessage.success(`Đã ${res.data.data.enabled ? 'mở' : 'khóa'} tài khoản ${row.username}`)
  } catch (err: any) {
    // Revert status switch visually on failure
    row.enabled = !row.enabled
    ElMessage.error(err.response?.data?.message || 'Không thể đổi trạng thái tài khoản')
  }
}

// Reset password
const handleResetPassword = (id: number, username: string) => {
  ElMessageBox.confirm(
    `Bạn có chắc chắn muốn reset mật khẩu cho tài khoản "${username}" về mặc định không?`,
    'Xác nhận reset mật khẩu',
    {
      confirmButtonText: 'Đồng ý',
      cancelButtonText: 'Hủy bỏ',
      type: 'warning',
    }
  ).then(async () => {
    try {
      const res = await axios.patch(`/api/v1/users/${id}/reset-password`)
      ElMessageBox.alert(
        res.data.message || 'Mật khẩu đã được reset về mặc định: Reset@123456',
        'Reset thành công',
        {
          confirmButtonText: 'Đã hiểu',
          type: 'success',
        }
      )
    } catch (err: any) {
      ElMessage.error(err.response?.data?.message || 'Reset mật khẩu thất bại')
    }
  }).catch(() => {})
}

// Dialog open handlers
const openCreateDialog = () => {
  dialogType.value = 'create'
  form.id = null
  form.username = ''
  form.password = ''
  form.fullName = ''
  form.email = ''
  form.department = ''
  form.roles = []
  
  dialogVisible.value = true
}

const openEditDialog = (row: any) => {
  dialogType.value = 'edit'
  form.id = row.id
  form.username = row.username
  form.password = ''
  form.fullName = row.fullName
  form.email = row.email
  form.department = row.department
  form.roles = [...row.roles]

  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true
      try {
        if (dialogType.value === 'create') {
          const payload = {
            username: form.username,
            password: form.password,
            email: form.email,
            fullName: form.fullName,
            department: form.department,
            roles: form.roles,
          }
          await axios.post('/api/v1/users', payload)
          ElMessage.success('Tạo người dùng thành công')
        } else {
          const payload = {
            email: form.email,
            fullName: form.fullName,
            department: form.department,
            roles: form.roles,
          }
          await axios.put(`/api/v1/users/${form.id}`, payload)
          ElMessage.success('Cập nhật người dùng thành công')
        }
        dialogVisible.value = false
        fetchUsers()
      } catch (err: any) {
        ElMessage.error(err.response?.data?.message || 'Không thể lưu tài khoản')
      } finally {
        submitLoading.value = false
      }
    }
  })
}

onMounted(() => {
  fetchUsers()
})
</script>

<style scoped>
.users-container {
  padding: 10px 0;
}

.table-card {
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

.role-tag {
  margin-right: 5px;
  margin-bottom: 5px;
}

.pagination-container {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
