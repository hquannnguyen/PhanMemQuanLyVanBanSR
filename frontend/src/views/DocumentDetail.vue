<template>
  <div class="document-detail-container" v-loading="loading">
    <div v-if="document" class="detail-wrapper">
      <!-- Header Area -->
      <div class="detail-header">
        <div class="header-left">
          <el-button @click="goBack" class="back-btn">
            <el-icon><ArrowLeft /></el-icon> Quay lại
          </el-button>
          <div class="title-section">
            <h2>{{ document.title }}</h2>
            <div class="tags">
              <el-tag :type="document.documentType === 'VANBAN' ? 'info' : 'primary'">
                {{ document.documentType }}
              </el-tag>
              <span :class="['status-badge', getStatusClass(document)]">
                {{ getStatusLabel(document) }}
              </span>
            </div>
          </div>
        </div>
        <div class="header-right">
          <el-button
            v-if="hasWritePermission"
            type="warning"
            @click="openRenewalDialog"
          >
            <el-icon><RefreshRight /></el-icon> Gia hạn văn bản
          </el-button>
        </div>
      </div>

      <!-- Main Tabs -->
      <el-tabs v-model="activeTab" class="detail-tabs">
        <!-- Tab 1: General Metadata -->
        <el-tab-pane label="Thông tin chi tiết" name="info">
          <el-row :gutter="20">
            <el-col :span="16">
              <el-card class="info-card">
                <template #header>
                  <div class="card-header">
                    <span>Thuộc tính văn bản</span>
                  </div>
                </template>
                <el-descriptions :column="2" border>
                  <el-descriptions-item label="Mã văn bản">{{ document.code }}</el-descriptions-item>
                  <el-descriptions-item label="Danh mục">{{ document.categoryName }}</el-descriptions-item>
                  
                  <el-descriptions-item label="Ngày hiệu lực">{{ formatDate(document.effectiveDate) }}</el-descriptions-item>
                  <el-descriptions-item label="Ngày hết hạn">{{ formatDate(document.expirationDate) }}</el-descriptions-item>
                  
                  <el-descriptions-item label="Người phụ trách">{{ document.responsibleFullName }}</el-descriptions-item>
                  <el-descriptions-item label="Hình thức hiệu lực">{{ document.effectiveType || '-' }}</el-descriptions-item>
                  
                  <el-descriptions-item label="Đơn vị ban hành">{{ document.issuingOrg || '-' }}</el-descriptions-item>
                  <el-descriptions-item label="Ngày ký">{{ formatDate(document.issuedDate) }}</el-descriptions-item>
                  
                  <el-descriptions-item label="Người ký">{{ document.signUser || '-' }}</el-descriptions-item>
                  <el-descriptions-item label="Mốc báo trước (ngày)">{{ document.alertDays || 'Chưa cấu hình' }}</el-descriptions-item>
                </el-descriptions>

                <div class="description-section">
                  <h4>Mô tả tóm tắt:</h4>
                  <p class="description-text">{{ document.notes || 'Không có mô tả chi tiết cho văn bản này.' }}</p>
                </div>
              </el-card>
            </el-col>

            <!-- Sidebar Panel: Notifications / Renewal Alert -->
            <el-col :span="8">
              <el-card class="sidebar-card status-card">
                <template #header>
                  <div class="card-header">
                    <span>Trạng thái & Cảnh báo</span>
                  </div>
                </template>
                
                <div class="status-summary">
                  <div class="status-indicator" :class="getStatusClass(document)">
                    <el-icon :size="48">
                      <CircleCheck v-if="document.status === 'ACTIVE' && !document.isExpiring && !document.isCritical" />
                      <Warning v-else-if="document.isExpiring && !document.isCritical" />
                      <Timer v-else-if="document.isCritical" />
                      <CircleClose v-else-if="document.status === 'EXPIRED'" />
                      <Clock v-else />
                    </el-icon>
                    <h3>{{ getStatusLabel(document) }}</h3>
                  </div>

                  <div v-if="document.isCritical" class="alert-message danger">
                    <p><strong>Cần xử lý gấp:</strong> Văn bản sắp hết hạn trong vòng 24 giờ (vào ngày {{ formatDate(document.expirationDate) }}). Vui lòng gia hạn ngay!</p>
                  </div>
                  <div v-else-if="document.isExpiring" class="alert-message warning">
                    <p><strong>Cảnh báo:</strong> Văn bản này sắp hết hạn vào ngày {{ formatDate(document.expirationDate) }} (còn {{ document.daysLeft }} ngày). Vui lòng liên hệ người phụ trách hoặc tiến hành gia hạn.</p>
                  </div>
                  <div v-else-if="document.status === 'EXPIRED'" class="alert-message danger">
                    <p><strong>Cảnh báo:</strong> Văn bản đã hết hiệu lực từ ngày {{ formatDate(document.expirationDate) }}. Các hành động pháp lý cần được tạm dừng hoặc gia hạn ngay.</p>
                  </div>
                  <div v-else class="alert-message info">
                    <p>Văn bản đang hoạt động bình thường và tuân thủ các quy định hiện hành.</p>
                  </div>
                </div>
              </el-card>
            </el-col>
          </el-row>
        </el-tab-pane>

        <!-- Tab 2: Attached Files -->
        <el-tab-pane label="Tài liệu đính kèm" name="files">
          <el-card class="files-card">
            <template #header>
              <div class="card-header">
                <span>Danh sách tệp tin đính kèm</span>
              </div>
            </template>

            <!-- Upload Area -->
            <div class="upload-zone" v-if="hasWritePermission">
              <el-upload
                drag
                action=""
                :http-request="handleFileUpload"
                :show-file-list="false"
                multiple
              >
                <el-icon class="el-icon--upload"><upload-filled /></el-icon>
                <div class="el-upload__text">
                  Kéo thả file vào đây hoặc <em>nhấp chuột để tải lên</em>
                </div>
                <template #tip>
                  <div class="el-upload__tip">
                    Hệ thống tự động kiểm tra định dạng an toàn trước khi lưu.
                  </div>
                </template>
              </el-upload>
            </div>

            <!-- Files Table -->
            <el-table :data="attachedFiles" style="width: 100%; margin-top: 20px" border stripe>
              <el-table-column prop="fileName" label="Tên file" min-width="250">
                <template #default="{ row }">
                  <div class="file-cell">
                    <el-icon><Document /></el-icon>
                    <span>{{ row.fileName }}</span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column prop="fileSize" label="Dung lượng" width="120">
                <template #default="{ row }">
                  {{ formatSize(row.fileSize) }}
                </template>
              </el-table-column>
              <el-table-column prop="mimeType" label="Loại tệp" width="150" show-overflow-tooltip />
              <el-table-column prop="uploadedAt" label="Ngày tải lên" width="160" align="center">
                <template #default="{ row }">
                  {{ formatDateTime(row.uploadedAt) }}
                </template>
              </el-table-column>
              <el-table-column label="Thao tác" :width="hasWritePermission ? 260 : 180" align="center">
                <template #default="{ row }">
                  <div style="display: flex; gap: 8px; justify-content: center;">
                    <el-button type="primary" size="small" @click="downloadFile(row.storedName)">
                      Tải về
                    </el-button>
                    <el-button 
                      v-if="row.mimeType === 'application/pdf' || row.mimeType.startsWith('image/')"
                      type="success" 
                      size="small" 
                      @click="previewFile(row)"
                    >
                      Xem trước
                    </el-button>
                    <el-button 
                      v-if="hasWritePermission" 
                      type="danger" 
                      size="small" 
                      @click="handleDeleteFile(row)"
                    >
                      Xóa
                    </el-button>
                  </div>
                </template>
              </el-table-column>
            </el-table>
          </el-card>
        </el-tab-pane>

        <!-- Tab 3: Evaluation Reports -->
        <el-tab-pane label="Biên bản đánh giá" name="evaluations">
          <el-card class="evaluations-card">
            <template #header>
              <div class="card-header evaluations-header">
                <span>Lịch sử đánh giá chất lượng</span>
                <el-button
                  v-if="canCreateEvaluation"
                  type="primary"
                  @click="openEvaluationDialog"
                >
                  <el-icon><DocumentAdd /></el-icon> Tạo đánh giá mới
                </el-button>
              </div>
            </template>

            <!-- Evaluations Accordion -->
            <el-collapse v-if="evaluations.length > 0">
              <el-collapse-item
                v-for="ev in evaluations"
                :key="ev.id"
                :name="ev.id"
              >
                <template #title>
                  <div class="collapse-title">
                    <el-tag :type="getConclusionTag(ev.conclusion)">
                      {{ getConclusionLabel(ev.conclusion) }}
                    </el-tag>
                    <span class="eval-date">Ngày đánh giá: {{ formatDate(ev.evaluationDate) }}</span>
                    <span class="evaluator">Người đánh giá: {{ ev.evaluatorFullName }}</span>
                  </div>
                </template>

                <div class="eval-content">
                  <div class="eval-content-header" style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px;">
                    <p class="content-text" style="margin: 0;"><strong>Nội dung đánh giá:</strong></p>
                    <div v-if="canEditEvaluation(ev)" class="eval-action-buttons">
                      <el-button size="small" type="primary" @click="openEditEvaluationDialog(ev)">Sửa</el-button>
                      <el-button size="small" type="danger" @click="handleDeleteEvaluation(ev.id)">Xóa</el-button>
                    </div>
                  </div>
                  <p class="content-body" style="margin-top: 4px;">{{ ev.content || 'Không có mô tả chi tiết.' }}</p>
                  
                  <div class="eval-files-section">
                    <div class="eval-files-header">
                      <h5>Tệp đính kèm đánh giá</h5>
                      <el-upload
                        v-if="canCreateEvaluation"
                        action=""
                        :http-request="(opts: any) => handleEvaluationFileUpload(ev.id, opts)"
                        :show-file-list="false"
                      >
                        <el-button size="small" type="primary">
                          Tải tệp đính kèm
                        </el-button>
                      </el-upload>
                    </div>

                    <el-table
                      v-if="evaluationFiles[ev.id] && evaluationFiles[ev.id].length > 0"
                      :data="evaluationFiles[ev.id]"
                      size="small"
                      border
                      style="margin-top: 10px"
                    >
                      <el-table-column prop="fileName" label="Tên file" min-width="200" />
                      <el-table-column prop="fileSize" label="Dung lượng" width="100">
                        <template #default="{ row }">
                          {{ formatSize(row.fileSize) }}
                        </template>
                      </el-table-column>
                      <el-table-column label="Thao tác" width="180" align="center">
                        <template #default="{ row }">
                          <div style="display: flex; gap: 8px; justify-content: center;">
                            <el-button link size="small" @click="downloadFile(row.storedName)">Tải về</el-button>
                            <el-button 
                              v-if="row.mimeType === 'application/pdf' || row.mimeType.startsWith('image/')"
                              link 
                              size="small" 
                              style="color: #67c23a;"
                              @click="previewFile(row)"
                            >
                              Xem trước
                            </el-button>
                          </div>
                        </template>
                      </el-table-column>
                    </el-table>
                    <p v-else class="no-eval-files">Chưa có tệp đính kèm nào.</p>
                  </div>
                </div>
              </el-collapse-item>
            </el-collapse>
            <div v-else class="empty-evaluations">
              Chưa có biên bản đánh giá nào cho văn bản này.
            </div>
          </el-card>
        </el-tab-pane>
      </el-tabs>
    </div>

    <!-- Renewal Dialog -->
    <el-dialog
      v-model="renewalDialogVisible"
      title="Gia hạn văn bản hết hạn"
      width="450px"
      destroy-on-close
    >
      <el-form
        ref="renewalFormRef"
        :model="renewalForm"
        :rules="renewalRules"
        label-position="top"
      >
        <el-form-item label="Ngày hiệu lực mới" prop="effectiveDate">
          <el-date-picker
            v-model="renewalForm.effectiveDate"
            type="date"
            placeholder="Chọn ngày hiệu lực mới"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="Ngày hết hạn mới" prop="expirationDate">
          <el-date-picker
            v-model="renewalForm.expirationDate"
            type="date"
            placeholder="Chọn ngày hết hạn mới"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="renewalDialogVisible = false">Hủy</el-button>
          <el-button type="primary" :loading="renewalLoading" @click="handleRenewalSubmit">
            Đồng ý gia hạn
          </el-button>
        </div>
      </template>
    </el-dialog>

    <!-- Create Evaluation Dialog -->
    <el-dialog
      v-model="evaluationDialogVisible"
      :title="isEditEvaluationMode ? 'Sửa biên bản đánh giá' : 'Tạo biên bản đánh giá'"
      width="500px"
      destroy-on-close
    >
      <el-form
        ref="evaluationFormRef"
        :model="evaluationForm"
        :rules="evaluationRules"
        label-position="top"
      >
        <el-form-item label="Ngày đánh giá" prop="evaluationDate">
          <el-date-picker
            v-model="evaluationForm.evaluationDate"
            type="date"
            placeholder="Chọn ngày đánh giá"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="Kết luận đánh giá" prop="conclusion">
          <el-select v-model="evaluationForm.conclusion" placeholder="Chọn kết luận" style="width: 100%">
            <el-option label="Đạt tiêu chuẩn (PASS)" value="PASS" />
            <el-option label="Không đạt tiêu chuẩn (FAIL)" value="FAIL" />
            <el-option label="Yêu cầu gia hạn (NEEDS_RENEWAL)" value="NEEDS_RENEWAL" />
          </el-select>
        </el-form-item>

        <el-form-item label="Nội dung đánh giá" prop="content">
          <el-input
            v-model="evaluationForm.content"
            type="textarea"
            :rows="4"
            placeholder="Nhập chi tiết nhận xét đánh giá..."
          />
        </el-form-item>

        <el-form-item label="Tài liệu đính kèm">
          <el-upload
            action=""
            :auto-upload="false"
            :on-change="handleEvaluationFileChange"
            :on-remove="handleEvaluationFileRemove"
            :limit="1"
            :file-list="evaluationFileList"
          >
            <el-button type="primary" size="small">Chọn tệp</el-button>
            <template #tip>
              <div class="el-upload__tip">
                Định dạng: pdf, docx, xlsx, jpg, png, jpeg. Tối đa 10MB.
              </div>
            </template>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="evaluationDialogVisible = false">Hủy bỏ</el-button>
          <el-button type="primary" :loading="evaluationSubmitLoading" @click="handleEvaluationSubmit">
            Lưu biên bản
          </el-button>
        </div>
      </template>
    </el-dialog>

    <!-- File Preview Dialog -->
    <el-dialog
      v-model="previewDialogVisible"
      title="Xem trước tài liệu"
      width="90%"
      destroy-on-close
      align-center
    >
      <div v-if="previewingFile" style="text-align: center; max-height: 80vh; display: flex; flex-direction: column; gap: 10px;">
        <!-- Zoom toolbar for images -->
        <div v-if="previewingFile.mimeType.startsWith('image/')" style="display: flex; gap: 10px; justify-content: center; align-items: center; background: #f5f7fa; padding: 8px 15px; border-radius: 4px; border: 1px solid #e4e7ed; flex-shrink: 0;">
          <el-button-group>
            <el-button type="primary" @click="zoomIn">
              <el-icon><ZoomIn /></el-icon> Phóng to
            </el-button>
            <el-button type="primary" @click="zoomOut">
              <el-icon><ZoomOut /></el-icon> Thu nhỏ
            </el-button>
            <el-button @click="resetZoom">Đặt lại (100%)</el-button>
          </el-button-group>
          <span style="font-size: 14px; font-weight: bold; color: #606266; margin-left: 10px;">Tỷ lệ: {{ zoomScale }}%</span>
        </div>

        <!-- Scrollable preview container -->
        <div style="flex-grow: 1; overflow: auto; padding: 5px; border: 1px solid #dcdfe6; border-radius: 6px; background-color: #fafafa;">
          <div v-if="previewingFile.mimeType.startsWith('image/')" class="image-preview">
            <el-image 
              :src="previewFileUrl" 
              :style="{ width: `${zoomScale}%`, maxWidth: 'none', transition: 'width 0.2s', display: 'block', margin: '0 auto' }" 
            />
          </div>
          <div v-else-if="previewingFile.mimeType === 'application/pdf'" class="pdf-preview" style="height: 70vh;">
            <iframe :src="previewFileUrl" width="100%" height="100%" style="border: none;"></iframe>
          </div>
          <div v-else>
            <el-empty description="Không hỗ trợ xem trước trực tuyến cho định dạng này. Vui lòng tải về." />
          </div>
        </div>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="previewDialogVisible = false">Đóng</el-button>
          <el-button type="primary" @click="downloadFile(previewingFile.storedName)">Tải về</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import axios from '../api/axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import dayjs from 'dayjs'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const docId = computed(() => Number(route.params.id))
const loading = ref(false)
const document = ref<any>(null)
const attachedFiles = ref<any[]>([])
const evaluations = ref<any[]>([])
const evaluationFiles = ref<Record<number, any[]>>({})
const activeTab = ref('info')

// Role authorization checks
const hasWritePermission = computed(() => {
  return authStore.isAdmin || authStore.isManager
})

const canCreateEvaluation = computed(() => {
  if (authStore.isAdmin || authStore.isManager) return true
  // BR-05: Responsible user is also authorized
  return document.value && authStore.user && document.value.responsibleUserId === authStore.user.id
})

const getStatusLabel = (doc: any) => {
  if (!doc) return ''
  if (typeof doc === 'string') {
    switch (doc) {
      case 'UPCOMING': return 'Chưa hiệu lực'
      case 'ACTIVE': return 'Đang hoạt động'
      case 'EXPIRING': return 'Sắp hết hạn'
      case 'CRITICAL': return 'Cần xử lý gấp'
      case 'EXPIRED': return 'Đã hết hạn'
      default: return doc
    }
  }
  if (doc.status === 'EXPIRED') return 'Đã hết hạn'
  if (doc.status === 'UPCOMING') return 'Chưa hiệu lực'
  if (doc.isCritical) return 'Cần xử lý gấp'
  if (doc.isExpiring) return 'Sắp hết hạn'
  return 'Đang hoạt động'
}

const getStatusClass = (doc: any) => {
  if (!doc) return ''
  if (typeof doc === 'string') {
    switch (doc) {
      case 'UPCOMING': return 'status-upcoming'
      case 'ACTIVE': return 'status-active'
      case 'EXPIRING': return 'status-expiring'
      case 'CRITICAL': return 'status-critical'
      case 'EXPIRED': return 'status-expired'
      default: return ''
    }
  }
  if (doc.status === 'EXPIRED') return 'status-expired'
  if (doc.status === 'UPCOMING') return 'status-upcoming'
  if (doc.isCritical) return 'status-critical'
  if (doc.isExpiring) return 'status-expiring'
  return 'status-active'
}

const getConclusionLabel = (c: string) => {
  switch (c) {
    case 'PASS': return 'ĐẠT TIÊU CHUẨN'
    case 'FAIL': return 'KHÔNG ĐẠT TIÊU CHUẨN'
    case 'NEEDS_RENEWAL': return 'YÊU CẦU GIA HẠN'
    case 'PENDING_REPAIR': return 'YÊU CẦU SỬA CHỮA'
    default: return c
  }
}

const getConclusionTag = (c: string) => {
  switch (c) {
    case 'PASS': return 'success'
    case 'FAIL': return 'danger'
    case 'NEEDS_RENEWAL': return 'warning'
    case 'PENDING_REPAIR': return 'warning'
    default: return 'info'
  }
}

const formatDate = (dateStr: string) => {
  if (!dateStr) return '-'
  return dayjs(dateStr).format('DD/MM/YYYY')
}

const formatDateTime = (dateStr: string) => {
  if (!dateStr) return '-'
  return dayjs(dateStr).format('DD/MM/YYYY HH:mm')
}

const formatSize = (bytes: number) => {
  if (!bytes) return '0 KB'
  return (bytes / 1024).toFixed(1) + ' KB'
}

const goBack = () => {
  router.push('/documents')
}

// Fetch document detail
const fetchDocumentDetail = async () => {
  loading.value = true
  try {
    const res = await axios.get(`/api/v1/documents/${docId.value}`)
    document.value = res.data.data
  } catch (err) {
    ElMessage.error('Không tìm thấy tài liệu văn bản')
    router.push('/documents')
  } finally {
    loading.value = false
  }
}

// Fetch attached files
const fetchFiles = async () => {
  try {
    const res = await axios.get(`/api/v1/documents/${docId.value}/files`)
    attachedFiles.value = res.data.data
  } catch (err) {
    console.error(err)
  }
}

// Client-side file validation helper
const validateFile = (file: File) => {
  const allowedExts = ['pdf', 'docx', 'xlsx', 'jpg', 'png', 'jpeg']
  const parts = file.name.split('.')
  const ext = parts[parts.length - 1].toLowerCase()
  if (!allowedExts.includes(ext)) {
    ElMessage.error(`Định dạng file .${ext} không được hỗ trợ. Chỉ cho phép các định dạng: ${allowedExts.join(', ')}`)
    return false
  }
  const maxSize = 10 * 1024 * 1024 // 10MB
  if (file.size > maxSize) {
    ElMessage.error('Kích thước file vượt quá giới hạn 10MB')
    return false
  }
  return true
}

// File upload handler
const handleFileUpload = async (options: any) => {
  if (!validateFile(options.file)) return
  const formData = new FormData()
  formData.append('file', options.file)

  try {
    await axios.post(`/api/v1/documents/${docId.value}/files`, formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    })
    ElMessage.success('Tải lên file đính kèm thành công')
    fetchFiles()
  } catch (err: any) {
    ElMessage.error(err.response?.data?.message || 'Tải lên file thất bại')
  }
}

// Download file helper
const downloadFile = (storedName: string) => {
  const downloadUrl = `/api/v1/documents/files/${storedName}/download`
  window.open(downloadUrl, '_blank')
}

// Delete file helper
const handleDeleteFile = async (row: any) => {
  try {
    await ElMessageBox.confirm(
      `Bạn có chắc chắn muốn xóa file đính kèm "${row.fileName}" này không?`,
      'Xác nhận xóa',
      {
        confirmButtonText: 'Xóa',
        cancelButtonText: 'Hủy',
        type: 'warning',
      }
    )
    await axios.delete(`/api/v1/documents/files/${row.id}`)
    ElMessage.success('Xóa file đính kèm thành công')
    fetchFiles()
  } catch (err: any) {
    if (err !== 'cancel') {
      ElMessage.error(err.response?.data?.message || 'Không thể xóa file đính kèm')
    }
  }
}

// Fetch evaluations
const fetchEvaluations = async () => {
  try {
    const res = await axios.get(`/api/v1/evaluations/document/${docId.value}`)
    evaluations.value = res.data.data
    // Fetch files for each evaluation
    for (const ev of evaluations.value) {
      fetchEvaluationFiles(ev.id)
    }
  } catch (err) {
    console.error(err)
  }
}

const fetchEvaluationFiles = async (evalId: number) => {
  try {
    const res = await axios.get(`/api/v1/evaluations/${evalId}/files`)
    evaluationFiles.value[evalId] = res.data.data
  } catch (err) {
    console.error(err)
  }
}

const handleEvaluationFileUpload = async (evalId: number, options: any) => {
  if (!validateFile(options.file)) return
  const formData = new FormData()
  formData.append('file', options.file)

  try {
    await axios.post(`/api/v1/evaluations/${evalId}/files`, formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    })
    ElMessage.success('Tải lên tệp đính kèm đánh giá thành công')
    fetchEvaluationFiles(evalId)
  } catch (err: any) {
    ElMessage.error(err.response?.data?.message || 'Tải lên file thất bại')
  }
}

// Renewal Dialog state & methods
const renewalDialogVisible = ref(false)
const renewalLoading = ref(false)
const renewalFormRef = ref<FormInstance>()
const renewalForm = reactive({
  effectiveDate: '',
  expirationDate: '',
})

const validateRenewalDates = (_rule: any, _value: any, callback: any) => {
  if (renewalForm.effectiveDate && renewalForm.expirationDate) {
    const start = dayjs(renewalForm.effectiveDate)
    const end = dayjs(renewalForm.expirationDate)
    if (!end.isAfter(start)) {
      callback(new Error('Ngày hết hạn mới phải sau ngày hiệu lực mới'))
    } else {
      callback()
    }
  } else {
    callback()
  }
}

const renewalRules = reactive<FormRules>({
  effectiveDate: [
    { required: true, message: 'Vui lòng chọn ngày hiệu lực', trigger: 'change' },
    { validator: validateRenewalDates, trigger: 'change' }
  ],
  expirationDate: [
    { required: true, message: 'Vui lòng chọn ngày hết hạn', trigger: 'change' },
    { validator: validateRenewalDates, trigger: 'change' }
  ],
})

const openRenewalDialog = () => {
  renewalForm.effectiveDate = dayjs().format('YYYY-MM-DD')
  renewalForm.expirationDate = ''
  renewalDialogVisible.value = true
}

const handleRenewalSubmit = async () => {
  if (!renewalFormRef.value) return
  await renewalFormRef.value.validate(async (valid) => {
    if (valid) {
      renewalLoading.value = true
      try {
        await axios.post(`/api/v1/documents/${docId.value}/renew`, {
          effectiveDate: renewalForm.effectiveDate,
          expirationDate: renewalForm.expirationDate
        })
        ElMessage.success('Gia hạn văn bản thành công')
        renewalDialogVisible.value = false
        fetchDocumentDetail()
      } catch (err: any) {
        ElMessage.error(err.response?.data?.message || 'Không thể gia hạn văn bản')
      } finally {
        renewalLoading.value = false
      }
    }
  })
}

// Evaluation Dialog state & methods
const evaluationDialogVisible = ref(false)
const evaluationSubmitLoading = ref(false)
const evaluationFormRef = ref<FormInstance>()
const isEditEvaluationMode = ref(false)
const editingEvaluationId = ref<number | null>(null)

// File upload state in Dialog
const evaluationFileList = ref<any[]>([])
const selectedEvaluationFile = ref<File | null>(null)

const handleEvaluationFileChange = (uploadFile: any) => {
  const file = uploadFile.raw
  if (!file) return
  if (!validateFile(file)) {
    evaluationFileList.value = []
    selectedEvaluationFile.value = null
    return
  }
  selectedEvaluationFile.value = file
  evaluationFileList.value = [uploadFile]
}

const handleEvaluationFileRemove = () => {
  selectedEvaluationFile.value = null
  evaluationFileList.value = []
}

const evaluationForm = reactive({
  evaluationDate: '',
  conclusion: 'PASS',
  content: '',
})

const evaluationRules = reactive<FormRules>({
  evaluationDate: [
    { required: true, message: 'Vui lòng chọn ngày đánh giá', trigger: 'change' }
  ],
  conclusion: [
    { required: true, message: 'Vui lòng chọn kết luận', trigger: 'change' }
  ],
})

const canEditEvaluation = (ev: any) => {
  if (authStore.isAdmin || authStore.isManager) return true
  return authStore.user && ev.evaluatorId === authStore.user.id
}

const openEvaluationDialog = () => {
  isEditEvaluationMode.value = false
  editingEvaluationId.value = null
  evaluationForm.evaluationDate = dayjs().format('YYYY-MM-DD')
  evaluationForm.conclusion = 'PASS'
  evaluationForm.content = ''
  
  selectedEvaluationFile.value = null
  evaluationFileList.value = []
  
  evaluationDialogVisible.value = true
}

const openEditEvaluationDialog = (ev: any) => {
  isEditEvaluationMode.value = true
  editingEvaluationId.value = ev.id
  evaluationForm.evaluationDate = ev.evaluationDate
  evaluationForm.conclusion = ev.conclusion
  evaluationForm.content = ev.content
  
  selectedEvaluationFile.value = null
  evaluationFileList.value = []
  
  evaluationDialogVisible.value = true
}

const handleDeleteEvaluation = async (evalId: number) => {
  try {
    await ElMessageBox.confirm('Bạn có chắc chắn muốn xóa biên bản đánh giá này không?', 'Xác nhận xóa', {
      confirmButtonText: 'Xóa',
      cancelButtonText: 'Hủy',
      type: 'warning'
    })
    await axios.delete(`/api/v1/evaluations/${evalId}`)
    ElMessage.success('Xóa biên bản đánh giá thành công')
    fetchEvaluations()
  } catch (err: any) {
    if (err !== 'cancel') {
      ElMessage.error(err.response?.data?.message || 'Không thể xóa biên bản đánh giá')
    }
  }
}

const handleEvaluationSubmit = async () => {
  if (!evaluationFormRef.value) return
  await evaluationFormRef.value.validate(async (valid) => {
    if (valid) {
      evaluationSubmitLoading.value = true
      try {
        const payload = {
          documentId: docId.value,
          evaluationDate: evaluationForm.evaluationDate,
          conclusion: evaluationForm.conclusion,
          content: evaluationForm.content,
        }
        let savedEvalId: number
        if (isEditEvaluationMode.value && editingEvaluationId.value) {
          await axios.put(`/api/v1/evaluations/${editingEvaluationId.value}`, payload)
          savedEvalId = editingEvaluationId.value
          ElMessage.success('Cập nhật biên bản đánh giá thành công')
        } else {
          const res = await axios.post('/api/v1/evaluations', payload)
          savedEvalId = res.data.data.id
          ElMessage.success('Tạo biên bản đánh giá thành công')
        }

        // Upload file if selected
        if (selectedEvaluationFile.value) {
          const formData = new FormData()
          formData.append('file', selectedEvaluationFile.value)
          await axios.post(`/api/v1/evaluations/${savedEvalId}/files`, formData, {
            headers: {
              'Content-Type': 'multipart/form-data',
            },
          })
          ElMessage.success('Tải lên tệp đính kèm đánh giá thành công')
        }

        evaluationDialogVisible.value = false
        selectedEvaluationFile.value = null
        evaluationFileList.value = []
        fetchEvaluations()
      } catch (err: any) {
        ElMessage.error(err.response?.data?.message || 'Không thể lưu biên bản đánh giá')
      } finally {
        evaluationSubmitLoading.value = false
      }
    }
  })
}

const previewDialogVisible = ref(false)
const previewingFile = ref<any>(null)
const previewFileUrl = ref('')
const zoomScale = ref(100)

const zoomIn = () => {
  zoomScale.value = Math.min(zoomScale.value + 20, 300)
}

const zoomOut = () => {
  zoomScale.value = Math.max(zoomScale.value - 20, 50)
}

const resetZoom = () => {
  zoomScale.value = 100
}

const previewFile = (file: any) => {
  resetZoom()
  previewingFile.value = file
  previewFileUrl.value = `/api/v1/documents/files/${file.storedName}/view`
  previewDialogVisible.value = true
}

onMounted(() => {
  fetchDocumentDetail()
  fetchFiles()
  fetchEvaluations()
})

watch(docId, () => {
  fetchDocumentDetail()
  fetchFiles()
  fetchEvaluations()
})
</script>

<style scoped>
.document-detail-container {
  min-height: calc(100vh - 120px);
}

.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
  background-color: #ffffff;
  padding: 16px 24px;
  border-radius: 12px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.05);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 20px;
}

.title-section {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.title-section h2 {
  margin: 0;
  font-size: 20px;
  color: #1e293b;
}

.tags {
  display: flex;
  align-items: center;
  gap: 10px;
}

.info-card {
  margin-bottom: 20px;
}

.description-section {
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid #e2e8f0;
}

.description-section h4 {
  color: #1e293b;
  margin-bottom: 8px;
}

.description-text {
  font-size: 14px;
  color: #475569;
  line-height: 1.6;
}

.status-card {
  text-align: center;
}

.status-summary {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
  padding: 16px 0;
}

.status-indicator {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
}

.status-indicator.status-upcoming { color: #1d4ed8; }
.status-indicator.status-active { color: #047857; }
.status-indicator.status-expiring { color: #b45309; }
.status-indicator.status-expired { color: #b91c1c; }

.status-indicator h3 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
}

.alert-message {
  padding: 12px 16px;
  border-radius: 8px;
  font-size: 13px;
  line-height: 1.5;
  text-align: left;
}

.alert-message.warning {
  background-color: #fffbeb;
  color: #b45309;
  border: 1px solid #fde68a;
}

.alert-message.danger {
  background-color: #fef2f2;
  color: #b91c1c;
  border: 1px solid #fecaca;
}

.alert-message.info {
  background-color: #f8fafc;
  color: #475569;
  border: 1px solid #e2e8f0;
}

.files-card, .evaluations-card {
  padding: 12px;
}

.upload-zone {
  margin-bottom: 20px;
}

.file-cell {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #4f46e5;
  font-weight: 500;
}

.evaluations-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.collapse-title {
  display: flex;
  align-items: center;
  gap: 16px;
  width: 100%;
}

.eval-date, .evaluator {
  font-size: 13px;
  color: #64748b;
}

.eval-date {
  margin-left: auto;
}

.evaluator {
  margin-right: 24px;
}

.eval-content {
  padding: 16px;
  background-color: #f8fafc;
  border-radius: 8px;
}

.content-body {
  font-size: 14px;
  color: #334155;
  margin: 8px 0 20px 0;
}

.eval-files-section {
  padding-top: 16px;
  border-top: 1px solid #e2e8f0;
}

.eval-files-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.eval-files-header h5 {
  margin: 0;
  font-size: 14px;
  color: #475569;
}

.no-eval-files {
  font-size: 13px;
  color: #94a3b8;
  margin-top: 8px;
}

.empty-evaluations {
  padding: 40px;
  text-align: center;
  color: #94a3b8;
  font-size: 14px;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
