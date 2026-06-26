<template>
  <div class="documents-container">
    <!-- Advanced Filter Bar -->
    <el-card class="filter-card">
      <el-form :inline="true" :model="filters" class="filter-form">
        <el-form-item label="Từ khóa">
          <el-input
            v-model="filters.searchKey"
            placeholder="Mã hoặc tiêu đề..."
            clearable
            @clear="handleSearch"
            style="width: 200px"
          />
        </el-form-item>
        
        <el-form-item label="Loại văn bản">
          <el-select v-model="filters.documentType" placeholder="Tất cả" clearable style="width: 140px">
            <el-option label="Văn bản (VANBAN)" value="VANBAN" />
            <el-option label="Yêu cầu dịch vụ (SR)" value="SR" />
          </el-select>
        </el-form-item>

        <el-form-item label="Trạng thái">
          <el-select v-model="filters.status" placeholder="Tất cả" clearable style="width: 140px">
            <el-option label="Chưa hiệu lực" value="UPCOMING" />
            <el-option label="Đang hoạt động" value="ACTIVE" />
            <el-option label="Sắp hết hạn" value="EXPIRING" />
            <el-option label="Đã hết hạn" value="EXPIRED" />
          </el-select>
        </el-form-item>

        <el-form-item label="Danh mục">
          <el-cascader
            v-model="filters.categoryId"
            :options="categoryOptions"
            :props="cascaderProps"
            placeholder="Tất cả"
            clearable
            style="width: 180px"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon> Tìm kiếm
          </el-button>
          <el-button @click="handleReset">
            <el-icon><Refresh /></el-icon> Đặt lại
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- Content Card -->
    <el-card class="table-card">
      <template #header>
        <div class="table-header">
          <span class="table-title">Danh sách văn bản tài liệu</span>
          <div class="actions">
            <el-button
              v-if="hasWritePermission"
              type="success"
              @click="handleExport"
              :loading="exportLoading"
            >
              <el-icon><Download /></el-icon> Xuất Excel
            </el-button>
            <el-button
              v-if="hasWritePermission"
              type="primary"
              @click="openCreateDialog"
            >
              <el-icon><Plus /></el-icon> Tạo văn bản mới
            </el-button>
          </div>
        </div>
      </template>

      <el-table
        v-loading="loading"
        :data="tableData"
        style="width: 100%"
        border
        stripe
      >
        <el-table-column prop="code" label="Mã văn bản" width="140" show-overflow-tooltip />
        <el-table-column prop="title" label="Tiêu đề" min-width="200" show-overflow-tooltip />
        <el-table-column prop="documentType" label="Phân loại" width="100">
          <template #default="{ row }">
            <el-tag :type="row.documentType === 'VANBAN' ? 'info' : 'primary'">
              {{ row.documentType }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="categoryName" label="Danh mục" width="150" show-overflow-tooltip />
        <el-table-column prop="status" label="Trạng thái" width="140" align="center">
          <template #default="{ row }">
            <span :class="['status-badge', getStatusClass(row.status)]">
              {{ getStatusLabel(row.status) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="effectiveDate" label="Ngày hiệu lực" width="120" align="center">
          <template #default="{ row }">
            {{ formatDate(row.effectiveDate) }}
          </template>
        </el-table-column>
        <el-table-column prop="expirationDate" label="Ngày hết hạn" width="120" align="center">
          <template #default="{ row }">
            {{ formatDate(row.expirationDate) }}
          </template>
        </el-table-column>
        <el-table-column prop="responsibleUserFullName" label="Người phụ trách" width="150" show-overflow-tooltip />
        <el-table-column label="Thao tác" width="220" fixed="right" align="center">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="handleViewDetail(row.id)">
              Chi tiết
            </el-button>
            <el-button
              v-if="hasWritePermission"
              size="small"
              type="warning"
              @click="openEditDialog(row)"
            >
              Sửa
            </el-button>
            <el-popconfirm
              v-if="hasWritePermission"
              title="Bạn chắc chắn muốn xoá mềm văn bản này?"
              confirm-button-text="Xóa"
              cancel-button-text="Hủy"
              @confirm="handleDelete(row.id)"
            >
              <template #reference>
                <el-button size="small" type="danger">Xóa</el-button>
              </template>
            </el-popconfirm>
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
      :title="dialogType === 'create' ? 'Thêm văn bản mới' : 'Cập nhật văn bản'"
      width="680px"
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="formRules"
        label-width="150px"
        label-position="right"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="Mã văn bản" prop="code">
              <el-input
                v-model="form.code"
                placeholder="Ví dụ: DOC-001"
                :disabled="dialogType === 'edit'"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Loại văn bản" prop="documentType">
              <el-select v-model="form.documentType" placeholder="Chọn loại">
                <el-option label="Văn bản (VANBAN)" value="VANBAN" />
                <el-option label="Yêu cầu dịch vụ (SR)" value="SR" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="Tiêu đề" prop="title">
          <el-input v-model="form.title" placeholder="Nhập tiêu đề văn bản" />
        </el-form-item>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="Danh mục" prop="categoryId">
              <el-cascader
                v-model="form.categoryId"
                :options="categoryOptions"
                :props="cascaderProps"
                placeholder="Chọn danh mục"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Người phụ trách" prop="responsibleUserId">
              <el-select
                v-model="form.responsibleUserId"
                placeholder="Chọn người phụ trách"
                style="width: 100%"
                filterable
              >
                <el-option
                  v-for="user in activeUsers"
                  :key="user.id"
                  :label="user.fullName + ' (' + user.department + ')'"
                  :value="user.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="Ngày hiệu lực" prop="effectiveDate">
              <el-date-picker
                v-model="form.effectiveDate"
                type="date"
                placeholder="Chọn ngày"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Ngày hết hạn" prop="expirationDate">
              <el-date-picker
                v-model="form.expirationDate"
                type="date"
                placeholder="Chọn ngày"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="Đơn vị ban hành" prop="issuingOrg">
              <el-input v-model="form.issuingOrg" placeholder="Tên cơ quan ban hành" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Ngày ký" prop="signDate">
              <el-date-picker
                v-model="form.signDate"
                type="date"
                placeholder="Chọn ngày ký"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="Người ký" prop="signUser">
              <el-input v-model="form.signUser" placeholder="Tên người ký" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Mốc báo trước" prop="alertDays">
              <el-input-number
                v-model="form.alertDays"
                :min="1"
                :max="365"
                placeholder="Ví dụ: 30"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="Hình thức hiệu lực" prop="effectiveType">
          <el-input v-model="form.effectiveType" placeholder="Ví dụ: Văn bản giấy, File số hóa..." />
        </el-form-item>

        <el-form-item label="Mô tả" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            placeholder="Mô tả tóm tắt nội dung văn bản..."
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">Hủy bỏ</el-button>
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
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import axios from '../api/axios'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import dayjs from 'dayjs'

const router = useRouter()
const authStore = useAuthStore()

// Role checks
const hasWritePermission = computed(() => {
  return authStore.isAdmin || authStore.isManager
})

// Options
const categoryOptions = ref<any[]>([])
const activeUsers = ref<any[]>([])

// Cascader props to map values properly
const cascaderProps = {
  value: 'id',
  label: 'name',
  children: 'children',
  emitPath: false,
  checkStrictly: true,
}

// Table & Pagination
const loading = ref(false)
const exportLoading = ref(false)
const tableData = ref<any[]>([])

const filters = reactive({
  searchKey: '',
  documentType: '',
  status: '',
  categoryId: null as number | null,
})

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
  code: '',
  title: '',
  documentType: 'VANBAN',
  description: '',
  effectiveDate: '',
  expirationDate: '',
  categoryId: null as number | null,
  responsibleUserId: null as number | null,
  issuingOrg: '',
  signDate: '',
  signUser: '',
  effectiveType: '',
  alertDays: null as number | null,
})

// BR-02 Date validation
const validateDates = (_rule: any, _value: any, callback: any) => {
  if (form.effectiveDate && form.expirationDate) {
    const start = dayjs(form.effectiveDate)
    const end = dayjs(form.expirationDate)
    if (!end.isAfter(start)) {
      callback(new Error('Ngày hết hạn phải sau ngày hiệu lực'))
    } else {
      callback()
    }
  } else {
    callback()
  }
}

const checkDuplicateCode = async (_rule: any, value: any, callback: any) => {
  if (!value) {
    callback()
    return
  }
  try {
    const res = await axios.get('/api/v1/documents/check-code', {
      params: {
        code: value,
        excludeId: form.id || undefined
      }
    })
    if (res.data.data === true) {
      callback(new Error('Mã văn bản này đã tồn tại trong hệ thống!'))
    } else {
      callback()
    }
  } catch (err) {
    console.error('Lỗi check trùng mã:', err)
    callback()
  }
}

const formRules = reactive<FormRules>({
  code: [
    { required: true, message: 'Vui lòng nhập mã văn bản', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_-]+$/, message: 'Mã văn bản chỉ chứa chữ cái, số, gạch ngang, gạch dưới', trigger: 'blur' },
    { validator: checkDuplicateCode, trigger: 'blur' }
  ],
  title: [
    { required: true, message: 'Vui lòng nhập tiêu đề', trigger: 'blur' }
  ],
  documentType: [
    { required: true, message: 'Vui lòng chọn loại văn bản', trigger: 'change' }
  ],
  categoryId: [
    { required: true, message: 'Vui lòng chọn danh mục', trigger: 'change' }
  ],
  effectiveDate: [
    { required: true, message: 'Vui lòng chọn ngày hiệu lực', trigger: 'change' },
    { validator: validateDates, trigger: 'change' }
  ],
  expirationDate: [
    { required: true, message: 'Vui lòng chọn ngày hết hạn', trigger: 'change' },
    { validator: validateDates, trigger: 'change' }
  ],
  responsibleUserId: [
    { required: true, message: 'Vui lòng chọn người phụ trách', trigger: 'change' }
  ],
})

// Methods
const getStatusLabel = (status: string) => {
  switch (status) {
    case 'UPCOMING': return 'Chưa hiệu lực'
    case 'ACTIVE': return 'Đang hoạt động'
    case 'EXPIRING': return 'Sắp hết hạn'
    case 'EXPIRED': return 'Đã hết hạn'
    default: return status
  }
}

const getStatusClass = (status: string) => {
  switch (status) {
    case 'UPCOMING': return 'status-upcoming'
    case 'ACTIVE': return 'status-active'
    case 'EXPIRING': return 'status-expiring'
    case 'EXPIRED': return 'status-expired'
    default: return ''
  }
}

const formatDate = (dateStr: string) => {
  if (!dateStr) return '-'
  return dayjs(dateStr).format('DD/MM/YYYY')
}

// Fetch categories
const fetchCategories = async () => {
  try {
    const res = await axios.get('/api/v1/categories/tree')
    categoryOptions.value = res.data.data
  } catch (err) {
    console.error('Lỗi khi fetch danh mục:', err)
  }
}

// Fetch active users for assignment
const fetchActiveUsers = async () => {
  try {
    const res = await axios.get('/api/v1/users/active')
    activeUsers.value = res.data.data
  } catch (err) {
    console.error('Lỗi khi fetch người dùng:', err)
  }
}

// Fetch documents list
const fetchDocuments = async () => {
  loading.value = true
  try {
    const params: any = {
      page: pagination.page - 1, // backend is 0-indexed
      size: pagination.size,
    }

    if (filters.searchKey) params.searchKey = filters.searchKey
    if (filters.documentType) params.documentType = filters.documentType
    if (filters.status) params.status = filters.status
    if (filters.categoryId) params.categoryId = filters.categoryId

    const res = await axios.get('/api/v1/documents', { params })
    const pageData = res.data.data
    tableData.value = pageData.content
    pagination.total = pageData.totalElements
  } catch (err) {
    ElMessage.error('Không thể lấy danh sách văn bản')
    console.error(err)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.page = 1
  fetchDocuments()
}

const handleReset = () => {
  filters.searchKey = ''
  filters.documentType = ''
  filters.status = ''
  filters.categoryId = null
  pagination.page = 1
  fetchDocuments()
}

const handleSizeChange = (val: number) => {
  pagination.size = val
  pagination.page = 1
  fetchDocuments()
}

const handleCurrentChange = (val: number) => {
  pagination.page = val
  fetchDocuments()
}

// Detail redirection
const handleViewDetail = (id: number) => {
  router.push(`/documents/${id}`)
}

// Dialog open handlers
const openCreateDialog = () => {
  dialogType.value = 'create'
  form.id = null
  form.code = ''
  form.title = ''
  form.documentType = 'VANBAN'
  form.description = ''
  form.effectiveDate = ''
  form.expirationDate = ''
  form.categoryId = null
  form.responsibleUserId = null
  form.issuingOrg = ''
  form.signDate = ''
  form.signUser = ''
  form.effectiveType = ''
  form.alertDays = null
  
  dialogVisible.value = true
}

const openEditDialog = (row: any) => {
  dialogType.value = 'edit'
  form.id = row.id
  form.code = row.code
  form.title = row.title
  form.documentType = row.documentType
  form.description = row.description
  form.effectiveDate = row.effectiveDate
  form.expirationDate = row.expirationDate
  form.categoryId = row.categoryId
  form.responsibleUserId = row.responsibleUserId
  form.issuingOrg = row.issuingOrg
  form.signDate = row.signDate
  form.signUser = row.signUser
  form.effectiveType = row.effectiveType
  form.alertDays = row.alertDays

  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true
      try {
        if (dialogType.value === 'create') {
          await axios.post('/api/v1/documents', form)
          ElMessage.success('Tạo văn bản thành công')
        } else {
          await axios.put(`/api/v1/documents/${form.id}`, form)
          ElMessage.success('Cập nhật văn bản thành công')
        }
        dialogVisible.value = false
        fetchDocuments()
      } catch (err: any) {
        console.error(err)
        // Handle BR-01 code unique violation (Unprocessable Entity 422)
        const errMsg = err.response?.data?.message || 'Có lỗi xảy ra khi lưu văn bản'
        ElMessage.error(errMsg)
      } finally {
        submitLoading.value = false
      }
    }
  })
}

const handleDelete = async (id: number) => {
  try {
    await axios.delete(`/api/v1/documents/${id}`)
    ElMessage.success('Xóa mềm văn bản thành công')
    fetchDocuments()
  } catch (err: any) {
    ElMessage.error(err.response?.data?.message || 'Không thể xóa văn bản')
  }
}

const handleExport = async () => {
  exportLoading.value = true
  try {
    const params: any = {}
    if (filters.searchKey) params.searchKey = filters.searchKey
    if (filters.documentType) params.documentType = filters.documentType
    if (filters.status) params.status = filters.status
    if (filters.categoryId) params.categoryId = filters.categoryId

    const res = await axios.get('/api/v1/documents/export', {
      params,
      responseType: 'blob'
    })
    
    // Create download link
    const blob = new Blob([res.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    const link = document.createElement('a')
    link.href = window.URL.createObjectURL(blob)
    link.download = `documents_export_${dayjs().format('YYYYMMDD_HHmmss')}.xlsx`
    link.click()
    window.URL.revokeObjectURL(link.href)
    ElMessage.success('Xuất file báo cáo thành công')
  } catch (err) {
    ElMessage.error('Xuất báo cáo thất bại')
    console.error(err)
  } finally {
    exportLoading.value = false
  }
}

onMounted(() => {
  fetchCategories()
  fetchActiveUsers()
  fetchDocuments()
})
</script>

<style scoped>
.documents-container {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.filter-card {
  padding: 8px;
}

.filter-form :deep(.el-form-item) {
  margin-bottom: 8px;
  margin-right: 18px;
}

.table-card {
  flex-grow: 1;
}

.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.table-title {
  font-size: 16px;
  font-weight: 700;
  color: #1e293b;
}

.actions {
  display: flex;
  gap: 12px;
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
