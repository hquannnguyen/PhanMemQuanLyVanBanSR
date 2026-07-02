<template>
  <div class="documents-layout">
    <!-- Left panel: Folder Tree -->
    <div class="directory-tree-pane">
      <el-card class="sidebar-card">
        <template #header>
          <div class="sidebar-header">
            <span class="sidebar-title">Thư mục</span>
          </div>
        </template>
        
        <div
          class="all-docs-btn"
          :class="{ 'is-active': !filters.categoryId }"
          @click="handleSelectAll"
        >
          <el-icon class="all-icon"><Files /></el-icon>
          <span>Tất cả tài liệu</span>
        </div>

        <el-input
          v-model="treeFilterText"
          placeholder="Tìm nhanh thư mục..."
          clearable
          size="small"
          style="margin: 10px 0;"
        />

        <el-tree
          ref="treeRef"
          :data="categoryOptions"
          node-key="id"
          default-expand-all
          :expand-on-click-node="false"
          :props="cascaderProps"
          :filter-node-method="filterNode"
          class="custom-sidebar-tree"
          highlight-current
          @node-click="handleTreeClick"
        >
          <template #default="{ node }">
            <span class="tree-node-item">
              <el-icon class="folder-icon"><Folder /></el-icon>
              <span class="node-label">{{ node.label }}</span>
            </span>
          </template>
        </el-tree>
      </el-card>
    </div>

    <!-- Right panel: main container -->
    <div class="documents-main-pane">
      <!-- Breadcrumb path -->
      <div v-if="filters.categoryId" class="breadcrumb-card">
        <el-breadcrumb separator="/">
          <el-breadcrumb-item @click="handleSelectAll" style="cursor: pointer;">
            Root
          </el-breadcrumb-item>
          <el-breadcrumb-item v-for="crumb in breadcrumbs" :key="crumb.id" @click="handleBreadcrumbClick(crumb)" style="cursor: pointer;">
            {{ crumb.name }}
          </el-breadcrumb-item>
        </el-breadcrumb>
      </div>
    <!-- Advanced Filter Bar -->
    <el-card class="filter-card">
      <el-form :inline="true" :model="filters" class="filter-form">
        <el-form-item label="Mã văn bản">
          <el-input
            v-model="filters.code"
            placeholder="Mã văn bản..."
            clearable
            @clear="handleSearch"
            style="width: 160px"
          />
        </el-form-item>
        
        <el-form-item label="Tên văn bản">
          <el-input
            v-model="filters.title"
            placeholder="Tên văn bản..."
            clearable
            @clear="handleSearch"
            style="width: 180px"
          />
        </el-form-item>

        <el-form-item v-if="authStore.isAdmin" label="Người phụ trách">
          <el-select
            v-model="filters.responsibleUserId"
            placeholder="Tất cả"
            clearable
            style="width: 180px"
            @change="handleSearch"
          >
            <el-option
              v-for="user in activeUsers"
              :key="user.id"
              :label="user.fullName"
              :value="user.id"
            />
          </el-select>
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
            <el-option label="Cần xử lý gấp" value="CRITICAL" />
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
        <el-table-column prop="responsibleFullName" label="Người phụ trách" width="150" show-overflow-tooltip />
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
        <!-- Auto-fill Document File Upload (only for create mode) -->
        <el-form-item label="Tệp đính kèm" v-if="dialogType === 'create'">
          <el-upload
            class="upload-autofill"
            drag
            action=""
            :http-request="handleAutoFillUpload"
            :show-file-list="true"
            :limit="10"
            multiple
            :on-remove="handleRemoveUploadedFile"
            :on-preview="handlePreviewUploadedFile"
            ref="createUploadRef"
          >
            <el-icon class="el-icon--upload"><upload-filled /></el-icon>
            <div class="el-upload__text">
              Kéo thả tệp vào đây hoặc <em>nhấp để tải lên</em> để tự động trích xuất thông tin
            </div>
            <template #tip>
              <div class="el-upload__tip">
                Hỗ trợ PDF, DOCX hoặc Ảnh (PNG, JPG, JPEG). Tối đa 10MB.
              </div>
            </template>
          </el-upload>
          
          <div v-if="imagePreviewUrl" class="image-preview-container" style="margin-top: 10px; width: 100%;">
            <p style="margin: 5px 0; font-size: 13px; color: #606266; font-weight: bold;">Xem trước ảnh đính kèm:</p>
            <el-image
              style="max-width: 100%; max-height: 180px; border-radius: 6px; border: 1px solid #dcdfe6;"
              :src="imagePreviewUrl"
              fit="contain"
              :preview-src-list="[imagePreviewUrl]"
            />
          </div>
          <div v-if="pdfPreviewUrl" class="pdf-preview-container" style="margin-top: 10px; width: 100%;">
            <p style="margin: 5px 0; font-size: 13px; color: #606266; font-weight: bold;">Xem trước PDF đính kèm:</p>
            <iframe
              style="width: 100%; height: 350px; border-radius: 6px; border: 1px solid #dcdfe6;"
              :src="pdfPreviewUrl"
            ></iframe>
          </div>
        </el-form-item>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="Mã văn bản" prop="code">
              <el-input
                v-model="form.code"
                placeholder="Ví dụ: DOC-001"
                :disabled="dialogType === 'edit'"
                :class="{ 'suggested-input': isSuggested.code }"
                @input="isSuggested.code = false"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Loại văn bản" prop="documentType">
              <el-select
                v-model="form.documentType"
                placeholder="Chọn loại"
                :class="{ 'suggested-input': isSuggested.documentType }"
                @change="isSuggested.documentType = false"
                style="width: 100%"
              >
                <el-option label="Văn bản (VANBAN)" value="VANBAN" />
                <el-option label="Yêu cầu dịch vụ (SR)" value="SR" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="Tiêu đề" prop="title">
          <el-input
            v-model="form.title"
            placeholder="Nhập tiêu đề văn bản"
            :class="{ 'suggested-input': isSuggested.title }"
            @input="isSuggested.title = false"
          />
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
            <el-form-item label="Ngày hiệu lực" prop="effectiveDate" :class="{ 'suggested-input-date': isSuggested.effectiveDate }">
              <el-date-picker
                v-model="form.effectiveDate"
                type="date"
                placeholder="Chọn ngày"
                value-format="YYYY-MM-DD"
                style="width: 100%"
                @change="isSuggested.effectiveDate = false"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Ngày hết hạn" prop="expirationDate" :class="{ 'suggested-input-date': isSuggested.expirationDate }">
              <el-date-picker
                v-model="form.expirationDate"
                type="date"
                placeholder="Chọn ngày"
                value-format="YYYY-MM-DD"
                style="width: 100%"
                @change="isSuggested.expirationDate = false"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="Đơn vị ban hành" prop="issuingOrg">
              <el-input
                v-model="form.issuingOrg"
                placeholder="Tên cơ quan ban hành"
                :class="{ 'suggested-input': isSuggested.issuingOrg }"
                @input="isSuggested.issuingOrg = false"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Ngày ký" prop="signDate" :class="{ 'suggested-input-date': isSuggested.signDate }">
              <el-date-picker
                v-model="form.signDate"
                type="date"
                placeholder="Chọn ngày ký"
                value-format="YYYY-MM-DD"
                style="width: 100%"
                @change="isSuggested.signDate = false"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="Người ký" prop="signUser">
              <el-input
                v-model="form.signUser"
                placeholder="Tên người ký"
                :class="{ 'suggested-input': isSuggested.signUser }"
                @input="isSuggested.signUser = false"
              />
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
          <el-input
            v-model="form.effectiveType"
            placeholder="Ví dụ: Văn bản giấy, File số hóa..."
            :class="{ 'suggested-input': isSuggested.effectiveType }"
            @input="isSuggested.effectiveType = false"
          />
        </el-form-item>

        <el-form-item label="Mô tả" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            placeholder="Mô tả tóm tắt nội dung văn bản..."
            :class="{ 'suggested-input': isSuggested.description }"
            @input="isSuggested.description = false"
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

    <!-- Upload File Preview Dialog -->
    <el-dialog
      v-model="previewUploadDialogVisible"
      :title="'Xem trước: ' + previewUploadFileName"
      width="800px"
      destroy-on-close
      align-center
    >
      <div style="text-align: center;">
        <div v-if="previewUploadFileType === 'image'" class="image-preview">
          <el-image :src="previewUploadFileUrl" fit="contain" style="max-width: 100%; max-height: 500px; border-radius: 6px; border: 1px solid #dcdfe6;" />
        </div>
        <div v-else-if="previewUploadFileType === 'pdf'" class="pdf-preview">
          <iframe :src="previewUploadFileUrl" width="100%" height="600px" style="border: 1px solid #dcdfe6; border-radius: 6px;"></iframe>
        </div>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="previewUploadDialogVisible = false">Đóng</el-button>
        </div>
      </template>
    </el-dialog>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import axios from '../api/axios'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import dayjs from 'dayjs'

const router = useRouter()
const route = useRoute()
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

// Sidebar tree filtering & breadcrumbs
const treeFilterText = ref('')
const treeRef = ref<any>(null)

watch(treeFilterText, (val) => {
  treeRef.value?.filter(val)
})

watch(() => route.query.status, (newStatus) => {
  filters.status = (newStatus as string) || ''
  handleSearch()
})

const filterNode = (value: string, data: any) => {
  if (!value) return true
  return data.name.toLowerCase().includes(value.toLowerCase())
}

const breadcrumbs = computed(() => {
  if (!filters.categoryId) return []
  const path: any[] = []
  const findPath = (nodes: any[], targetId: number, currentPath: any[]): boolean => {
    for (const node of nodes) {
      const newPath = [...currentPath, { id: node.id, name: node.name }]
      if (node.id === targetId) {
        path.push(...newPath)
        return true
      }
      if (node.children && node.children.length > 0) {
        if (findPath(node.children, targetId, newPath)) {
          return true
        }
      }
    }
    return false
  }
  findPath(categoryOptions.value, filters.categoryId, [])
  return path
})

const handleTreeClick = (data: any) => {
  filters.categoryId = data.id
  handleSearch()
}

const handleSelectAll = () => {
  filters.categoryId = null
  if (treeRef.value) {
    treeRef.value.setCurrentKey(null)
  }
  handleSearch()
}

const handleBreadcrumbClick = (crumb: any) => {
  filters.categoryId = crumb.id
  if (treeRef.value) {
    treeRef.value.setCurrentKey(crumb.id)
  }
  handleSearch()
}

// Table & Pagination
const loading = ref(false)
const exportLoading = ref(false)
const tableData = ref<any[]>([])

const filters = reactive({
  code: '',
  title: '',
  documentType: '',
  status: '',
  categoryId: null as number | null,
  responsibleUserId: null as number | null,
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

const isSuggested = reactive({
  code: false,
  title: false,
  signDate: false,
  effectiveDate: false,
  expirationDate: false,
  issuingOrg: false,
  signUser: false,
  effectiveType: false,
  description: false,
  documentType: false,
})

const imagePreviewUrl = ref('')
const pdfPreviewUrl = ref('')
const uploadedFilesList = ref<any[]>([])
const createUploadRef = ref<any>(null)

// Preview variables for uploading files list
const previewUploadDialogVisible = ref(false)
const previewUploadFileUrl = ref('')
const previewUploadFileType = ref('')
const previewUploadFileName = ref('')

const handlePreviewUploadedFile = (file: any) => {
  const rawFile = file.raw || file
  if (!rawFile) return

  previewUploadFileName.value = rawFile.name || file.name
  if (rawFile.type.startsWith('image/')) {
    previewUploadFileType.value = 'image'
    previewUploadFileUrl.value = URL.createObjectURL(rawFile)
    previewUploadDialogVisible.value = true
  } else if (rawFile.type === 'application/pdf') {
    previewUploadFileType.value = 'pdf'
    previewUploadFileUrl.value = URL.createObjectURL(rawFile)
    previewUploadDialogVisible.value = true
  } else {
    ElMessage.info('Không hỗ trợ xem trước định dạng này.')
  }
}

const handleAutoFillUpload = async (options: any) => {
  const file = options.file
  const isLt10M = file.size / 1024 / 1024 < 10
  if (!isLt10M) {
    ElMessage.error(`Dung lượng tệp ${file.name} không được vượt quá 10MB!`)
    return
  }

  if (file.type.startsWith('image/')) {
    imagePreviewUrl.value = URL.createObjectURL(file)
    pdfPreviewUrl.value = ''
  } else if (file.type === 'application/pdf') {
    pdfPreviewUrl.value = URL.createObjectURL(file)
    imagePreviewUrl.value = ''
  }

  const formData = new FormData()
  formData.append('file', file)

  try {
    const res = await axios.post('/api/v1/documents/suggest', formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    })

    const data = res.data.data
    uploadedFilesList.value.push({
      fileName: data.fileName,
      storedName: data.storedName,
      fileSize: data.fileSize,
      mimeType: data.mimeType,
      uid: file.uid
    })

    // Code suggestion: prioritize code from text over code from filename
    if (data.suggestedCodeFromText) {
      form.code = data.suggestedCodeFromText
      isSuggested.code = true
    } else if (data.code) {
      form.code = data.code
      isSuggested.code = true
    }

    if (data.title) {
      form.title = data.title
      isSuggested.title = true
    }

    // Sign/Issued Date suggestion: prioritize sign date from text
    if (data.suggestedSignDate) {
      form.signDate = data.suggestedSignDate
      isSuggested.signDate = true
    } else if (data.issuedDate) {
      form.signDate = data.issuedDate
      isSuggested.signDate = true
    }

    if (data.effectiveDate) {
      form.effectiveDate = data.effectiveDate
      isSuggested.effectiveDate = true
    } else if (data.suggestedSignDate) {
      form.effectiveDate = data.suggestedSignDate
      isSuggested.effectiveDate = true
    }

    // Expiry Date suggestion: prioritize expiry date from text
    if (data.suggestedExpiryDate) {
      form.expirationDate = data.suggestedExpiryDate
      isSuggested.expirationDate = true
    } else if (data.expirationDate) {
      form.expirationDate = data.expirationDate
      isSuggested.expirationDate = true
    }

    // Issuing Org suggestion: prioritize issuing org from text
    if (data.suggestedIssuingOrg) {
      form.issuingOrg = data.suggestedIssuingOrg
      isSuggested.issuingOrg = true
    } else if (data.issuingOrg) {
      form.issuingOrg = data.issuingOrg
      isSuggested.issuingOrg = true
    }

    if (data.signUser) {
      form.signUser = data.signUser
      isSuggested.signUser = true
    }
    if (data.effectiveType) {
      form.effectiveType = data.effectiveType
      isSuggested.effectiveType = true
    }
    if (data.notes) {
      form.description = data.notes
      isSuggested.description = true
    }
    if (data.documentType) {
      form.documentType = data.documentType
      isSuggested.documentType = true
    }

    ElMessage.success(`Tải lên và trích xuất gợi ý cho tệp ${file.name} thành công!`)
  } catch (err: any) {
    ElMessage.error(err.response?.data?.message || 'Trích xuất metadata thất bại')
    console.error(err)
  }
}

const handleRemoveUploadedFile = (file: any) => {
  uploadedFilesList.value = uploadedFilesList.value.filter(
    f => f.uid !== file.uid && f.fileName !== file.name
  )
  
  if (uploadedFilesList.value.length === 0) {
    imagePreviewUrl.value = ''
    pdfPreviewUrl.value = ''
    isSuggested.code = false
    isSuggested.title = false
    isSuggested.signDate = false
    isSuggested.effectiveDate = false
    isSuggested.expirationDate = false
    isSuggested.issuingOrg = false
    isSuggested.signUser = false
    isSuggested.effectiveType = false
    isSuggested.description = false
    isSuggested.documentType = false
  }
}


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
    { pattern: /^[A-Za-z0-9_\-\/\.\p{L}]+$/u, message: 'Mã văn bản chỉ chứa chữ cái, số, gạch ngang, gạch dưới, gạch chéo, dấu chấm', trigger: 'blur' },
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
    case 'CRITICAL': return 'Cần xử lý gấp'
    case 'EXPIRED': return 'Đã hết hạn'
    default: return status
  }
}

const getStatusClass = (status: string) => {
  switch (status) {
    case 'UPCOMING': return 'status-upcoming'
    case 'ACTIVE': return 'status-active'
    case 'EXPIRING': return 'status-expiring'
    case 'CRITICAL': return 'status-critical'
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

    if (filters.code) params.code = filters.code
    if (filters.title) params.title = filters.title
    if (filters.documentType) params.documentType = filters.documentType
    if (filters.status) params.status = filters.status
    if (filters.categoryId) params.categoryId = filters.categoryId
    if (filters.responsibleUserId) params.responsibleUserId = filters.responsibleUserId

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
  filters.code = ''
  filters.title = ''
  filters.documentType = ''
  filters.status = ''
  filters.categoryId = null
  filters.responsibleUserId = null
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
  form.categoryId = filters.categoryId
  form.responsibleUserId = null
  form.issuingOrg = ''
  form.signDate = ''
  form.signUser = ''
  form.effectiveType = ''
  form.alertDays = null
  
  uploadedFilesList.value = []
  imagePreviewUrl.value = ''
  pdfPreviewUrl.value = ''
  isSuggested.code = false
  isSuggested.title = false
  isSuggested.signDate = false
  isSuggested.effectiveDate = false
  isSuggested.expirationDate = false
  isSuggested.issuingOrg = false
  isSuggested.signUser = false
  isSuggested.effectiveType = false
  isSuggested.description = false
  isSuggested.documentType = false
  if (createUploadRef.value) {
    createUploadRef.value.clearFiles()
  }
  
  dialogVisible.value = true
}

const openEditDialog = (row: any) => {
  dialogType.value = 'edit'
  form.id = row.id
  form.code = row.code
  form.title = row.title
  form.documentType = row.documentType
  form.description = row.notes
  form.effectiveDate = row.effectiveDate
  form.expirationDate = row.expirationDate
  form.categoryId = row.categoryId
  form.responsibleUserId = row.responsibleUserId
  form.issuingOrg = row.issuingOrg
  form.signDate = row.issuedDate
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
        const payload = {
          code: form.code,
          title: form.title,
          documentType: form.documentType,
          notes: form.description,
          effectiveDate: form.effectiveDate,
          expirationDate: form.expirationDate,
          categoryId: form.categoryId,
          responsibleUserId: form.responsibleUserId,
          issuingOrg: form.issuingOrg,
          issuedDate: form.signDate,
          alertDays: form.alertDays,
          signUser: form.signUser,
          effectiveType: form.effectiveType,
          
          attachmentFileName: uploadedFilesList.value[0]?.fileName || null,
          attachmentStoredName: uploadedFilesList.value[0]?.storedName || null,
          attachmentFileSize: uploadedFilesList.value[0]?.fileSize || null,
          attachmentMimeType: uploadedFilesList.value[0]?.mimeType || null,
          attachments: uploadedFilesList.value.map(file => ({
            fileName: file.fileName,
            storedName: file.storedName,
            fileSize: file.fileSize,
            mimeType: file.mimeType,
          })),
        }

        if (dialogType.value === 'create') {
          await axios.post('/api/v1/documents', payload)
          ElMessage.success('Tạo văn bản thành công')
        } else {
          await axios.put(`/api/v1/documents/${form.id}`, payload)
          ElMessage.success('Cập nhật văn bản thành công')
        }
        dialogVisible.value = false
        fetchDocuments()
      } catch (err: any) {
        console.error(err)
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
    if (filters.code) params.code = filters.code
    if (filters.title) params.title = filters.title
    if (filters.documentType) params.documentType = filters.documentType
    if (filters.status) params.status = filters.status
    if (filters.categoryId) params.categoryId = filters.categoryId
    if (filters.responsibleUserId) params.responsibleUserId = filters.responsibleUserId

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
  
  if (route.query.status) {
    filters.status = route.query.status as string
  }
  
  fetchDocuments()
})
</script>

<style scoped>
.documents-layout {
  display: flex;
  gap: 20px;
  align-items: flex-start;
  min-height: calc(100vh - 120px);
}

.directory-tree-pane {
  width: 280px;
  flex-shrink: 0;
  position: sticky;
  top: 20px;
}

.documents-main-pane {
  flex-grow: 1;
  display: flex;
  flex-direction: column;
  gap: 20px;
  overflow: hidden;
}

.sidebar-card {
  border-radius: 12px;
  border: 1px solid #e2e8f0;
  box-shadow: 0 4px 6px -1px rgb(0 0 0 / 0.05), 0 2px 4px -2px rgb(0 0 0 / 0.05);
}

.sidebar-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.sidebar-title {
  font-size: 15px;
  font-weight: 700;
  color: #0f172a;
}

.all-docs-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  margin-bottom: 12px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 14px;
  color: #475569;
  font-weight: 500;
  transition: all 0.2s ease;
  background-color: #f8fafc;
  border: 1px solid #e2e8f0;
}

.all-docs-btn:hover {
  background-color: #f1f5f9;
  color: #1e293b;
}

.all-docs-btn.is-active {
  background-color: #eff6ff;
  color: #1d4ed8;
  border-color: #bfdbfe;
  font-weight: 600;
}

.all-icon {
  font-size: 16px;
}

.custom-sidebar-tree {
  margin-top: 5px;
  --el-tree-node-hover-bg-color: #f8fafc;
}

.tree-node-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #334155;
  width: 100%;
}

.folder-icon {
  color: #f59e0b;
  font-size: 16px;
}

.node-label {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.breadcrumb-card {
  padding: 12px 20px;
  background-color: #ffffff;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  box-shadow: 0 1px 3px 0 rgb(0 0 0 / 0.05);
}

.filter-card {
  padding: 8px;
  border-radius: 12px;
  border: 1px solid #e2e8f0;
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

.suggested-input :deep(.el-input__wrapper),
.suggested-input :deep(.el-textarea__inner),
.suggested-input :deep(.el-select__wrapper) {
  background-color: #fffbeb !important;
  box-shadow: 0 0 0 1px #ffe58f inset !important;
}

.suggested-input-date :deep(.el-input__wrapper) {
  background-color: #fffbeb !important;
  box-shadow: 0 0 0 1px #ffe58f inset !important;
}

.upload-autofill {
  width: 100%;
}

.upload-autofill :deep(.el-upload-dragger) {
  padding: 20px 10px;
}
</style>
