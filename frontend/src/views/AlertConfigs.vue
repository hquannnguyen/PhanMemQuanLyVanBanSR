<template>
  <div class="alert-configs-container">
    <el-card class="config-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">Cấu hình tham số cảnh báo thời hạn</span>
        </div>
      </template>

      <el-tabs v-model="activeTab" class="config-tabs">
        <!-- TAB 1: Global Configurations -->
        <el-tab-pane label="Cấu hình toàn cục" name="global">
          <div class="tab-pane-content" v-loading="globalLoading">
            <p class="tab-desc">Cấu hình thời gian cảnh báo mặc định cho toàn bộ các văn bản, tài liệu trong hệ thống nếu không có cấu hình riêng biệt ở cấp danh mục hoặc cấp văn bản.</p>
            
            <el-form :model="globalForm" label-position="top" style="max-width: 500px">
              <el-form-item label="Số ngày cảnh báo trước khi hết hạn (Mặc định)">
                <el-input-number v-model="globalForm.alertDays" :min="1" :max="365" style="width: 100%" />
              </el-form-item>

              <el-form-item label="Kênh thông báo qua Email">
                <el-switch v-model="globalForm.emailNotify" active-text="Bật gửi mail" inactive-text="Tắt gửi mail" inline-prompt />
              </el-form-item>

              <el-form-item label="Kênh thông báo hệ thống (In-App)">
                <el-switch v-model="globalForm.inAppNotify" active-text="Bật thông báo" inactive-text="Tắt thông báo" inline-prompt />
              </el-form-item>

              <el-form-item label="Thông báo liên tục khi gần hết hạn">
                <el-switch v-model="globalForm.continuousNotify" active-text="Bật thông báo liên tục" inactive-text="Tắt thông báo liên tục" inline-prompt />
              </el-form-item>

              <el-form-item v-if="globalForm.continuousNotify" label="Tần suất gửi thông báo liên tục">
                <el-select v-model="globalForm.notifyInterval" placeholder="Chọn tần suất" style="width: 100%">
                  <el-option label="30 phút" value="30m" />
                  <el-option label="1 giờ" value="1h" />
                  <el-option label="2 giờ" value="2h" />
                  <el-option label="12 giờ" value="12h" />
                  <el-option label="Hàng ngày" value="1d" />
                </el-select>
              </el-form-item>

              <el-form-item>
                <el-button type="primary" :loading="globalSaving" @click="saveGlobalConfig">Lưu cấu hình</el-button>
              </el-form-item>
            </el-form>
          </div>
        </el-tab-pane>

        <!-- TAB 2: Category-Specific Configurations -->
        <el-tab-pane label="Cấu hình theo danh mục" name="category">
          <div class="tab-pane-content">
            <p class="tab-desc">Thiết lập tham số cảnh báo riêng cho toàn bộ văn bản thuộc một danh mục cụ thể (và các danh mục con nếu không bị ghi đè).</p>
            
            <el-form label-position="top" style="max-width: 500px">
              <el-form-item label="Chọn danh mục áp dụng">
                <el-cascader
                  v-model="selectedCategoryId"
                  :options="categoryOptions"
                  :props="cascaderProps"
                  placeholder="Vui lòng chọn danh mục"
                  style="width: 100%"
                  @change="loadCategoryConfig"
                />
              </el-form-item>

              <div v-if="selectedCategoryId" v-loading="categoryLoading" class="conditional-config-form">
                <div v-if="categoryForm.isInherited" style="margin-bottom: 20px;">
                  <el-tag type="info" size="large" effect="plain" style="font-size: 13px;">
                    Đang kế thừa cấu hình từ cấp cha / mặc định
                  </el-tag>
                </div>
                <div v-else style="margin-bottom: 20px;">
                  <el-tag type="success" size="large" effect="plain" style="font-size: 13px;">
                    Cấu hình tùy chỉnh cho danh mục này
                  </el-tag>
                </div>

                <el-form-item label="Số ngày cảnh báo trước khi hết hạn (Cho danh mục)">
                  <el-input-number v-model="categoryForm.alertDays" :min="1" :max="365" style="width: 100%" />
                </el-form-item>

                <el-form-item label="Kênh thông báo qua Email">
                  <el-switch v-model="categoryForm.emailNotify" active-text="Bật" inactive-text="Tắt" inline-prompt />
                </el-form-item>

                <el-form-item label="Kênh thông báo hệ thống (In-App)">
                  <el-switch v-model="categoryForm.inAppNotify" active-text="Bật" inactive-text="Tắt" inline-prompt />
                </el-form-item>

                <el-form-item label="Thông báo liên tục khi gần hết hạn">
                  <el-switch v-model="categoryForm.continuousNotify" active-text="Bật" inactive-text="Tắt" inline-prompt />
                </el-form-item>

                <el-form-item v-if="categoryForm.continuousNotify" label="Tần suất gửi thông báo liên tục">
                  <el-select v-model="categoryForm.notifyInterval" placeholder="Chọn tần suất" style="width: 100%">
                    <el-option label="30 phút" value="30m" />
                    <el-option label="1 giờ" value="1h" />
                    <el-option label="2 giờ" value="2h" />
                    <el-option label="12 giờ" value="12h" />
                    <el-option label="Hàng ngày" value="1d" />
                  </el-select>
                </el-form-item>

                <el-form-item>
                  <el-button type="primary" :loading="categorySaving" @click="saveCategoryConfig">Lưu cấu hình danh mục</el-button>
                  <el-button v-if="!categoryForm.isInherited" type="warning" @click="resetCategoryConfig">Reset về kế thừa</el-button>
                </el-form-item>
              </div>
            </el-form>
          </div>
        </el-tab-pane>

        <!-- TAB 3: Document-Specific Configurations -->
        <el-tab-pane label="Cấu hình theo từng văn bản" name="document">
          <div class="tab-pane-content">
            <p class="tab-desc">Ghi đè cấu hình cảnh báo cấp cao nhất cho một văn bản/tài liệu cụ thể có độ ưu tiên cao hoặc chu kỳ đặc thù.</p>
            
            <el-form label-position="top" style="max-width: 500px">
              <el-form-item label="Tìm kiếm & Chọn văn bản">
                <el-select
                  v-model="selectedDocumentId"
                  filterable
                  remote
                  reserve-keyword
                  placeholder="Nhập mã hoặc tiêu đề văn bản..."
                  :remote-method="searchDocuments"
                  :loading="searchLoading"
                  style="width: 100%"
                  @change="loadDocumentConfig"
                >
                  <el-option
                    v-for="doc in documentOptions"
                    :key="doc.id"
                    :label="`[${doc.code}] ${doc.title}`"
                    :value="doc.id"
                  />
                </el-select>
              </el-form-item>

              <div v-if="selectedDocumentId" v-loading="documentLoading" class="conditional-config-form">
                <div v-if="documentForm.isInherited" style="margin-bottom: 20px;">
                  <el-tag type="info" size="large" effect="plain" style="font-size: 13px;">
                    Đang kế thừa cấu hình từ cấp cha / mặc định
                  </el-tag>
                </div>
                <div v-else style="margin-bottom: 20px;">
                  <el-tag type="success" size="large" effect="plain" style="font-size: 13px;">
                    Cấu hình tùy chỉnh cho văn bản này
                  </el-tag>
                </div>

                <el-form-item label="Số ngày cảnh báo trước khi hết hạn (Cho văn bản này)">
                  <el-input-number v-model="documentForm.alertDays" :min="1" :max="365" style="width: 100%" />
                </el-form-item>

                <el-form-item label="Kênh thông báo qua Email">
                  <el-switch v-model="documentForm.emailNotify" active-text="Bật" inactive-text="Tắt" inline-prompt />
                </el-form-item>

                <el-form-item label="Kênh thông báo hệ thống (In-App)">
                  <el-switch v-model="documentForm.inAppNotify" active-text="Bật" inactive-text="Tắt" inline-prompt />
                </el-form-item>

                <el-form-item label="Thông báo liên tục khi gần hết hạn">
                  <el-switch v-model="documentForm.continuousNotify" active-text="Bật" inactive-text="Tắt" inline-prompt />
                </el-form-item>

                <el-form-item v-if="documentForm.continuousNotify" label="Tần suất gửi thông báo liên tục">
                  <el-select v-model="documentForm.notifyInterval" placeholder="Chọn tần suất" style="width: 100%">
                    <el-option label="30 phút" value="30m" />
                    <el-option label="1 giờ" value="1h" />
                    <el-option label="2 giờ" value="2h" />
                    <el-option label="12 giờ" value="12h" />
                    <el-option label="Hàng ngày" value="1d" />
                  </el-select>
                </el-form-item>

                <el-form-item>
                  <el-button type="primary" :loading="documentSaving" @click="saveDocumentConfig">Lưu cấu hình văn bản</el-button>
                  <el-button v-if="!documentForm.isInherited" type="warning" @click="resetDocumentConfig">Reset về kế thừa</el-button>
                </el-form-item>
              </div>
            </el-form>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import axios from '../api/axios'
import { ElMessage } from 'element-plus'

const activeTab = ref('global')

// Categories cascader props
const categoryOptions = ref<any[]>([])
const cascaderProps = {
  value: 'id',
  label: 'name',
  children: 'children',
  emitPath: false,
  checkStrictly: true,
}

// Documents search options
const selectedDocumentId = ref<number | null>(null)
const documentOptions = ref<any[]>([])
const searchLoading = ref(false)

// Global States
const globalLoading = ref(false)
const globalSaving = ref(false)
const globalForm = reactive({
  id: null as number | null,
  alertDays: 30,
  emailNotify: false,
  inAppNotify: true,
  continuousNotify: false,
  notifyInterval: '1d',
})

// Category States
const selectedCategoryId = ref<number | null>(null)
const categoryLoading = ref(false)
const categorySaving = ref(false)
const categoryForm = reactive({
  id: null as number | null,
  alertDays: 30,
  emailNotify: false,
  inAppNotify: true,
  isInherited: true,
  continuousNotify: false,
  notifyInterval: '1d',
})

// Document States
const documentLoading = ref(false)
const documentSaving = ref(false)
const documentForm = reactive({
  id: null as number | null,
  alertDays: 30,
  emailNotify: false,
  inAppNotify: true,
  isInherited: true,
  continuousNotify: false,
  notifyInterval: '1d',
})

// Methods
const fetchCategories = async () => {
  try {
    const res = await axios.get('/api/v1/categories/tree')
    categoryOptions.value = res.data.data
  } catch (err) {
    console.error('Lỗi khi fetch danh mục:', err)
  }
}

// Search documents for auto-complete dropdown
const searchDocuments = async (query: string) => {
  if (query.trim() === '') {
    documentOptions.value = []
    return
  }
  searchLoading.value = true
  try {
    const res = await axios.get('/api/v1/documents', {
      params: { searchKey: query, size: 20 }
    })
    documentOptions.value = res.data.data.content
  } catch (err) {
    console.error(err)
  } finally {
    searchLoading.value = false
  }
}

// Global Config API Call
const loadGlobalConfig = async () => {
  globalLoading.value = true
  try {
    const res = await axios.get('/api/v1/alert-configs/global')
    const data = res.data.data
    globalForm.id = data.id
    globalForm.alertDays = data.alertDays
    globalForm.emailNotify = data.emailNotify
    globalForm.inAppNotify = data.inAppNotify
    globalForm.continuousNotify = data.continuousNotify
    globalForm.notifyInterval = data.notifyInterval || '1d'
  } catch (err) {
    ElMessage.error('Không thể tải cấu hình toàn cục')
  } finally {
    globalLoading.value = false
  }
}

const saveGlobalConfig = async () => {
  globalSaving.value = true
  try {
    await axios.post('/api/v1/alert-configs/global', globalForm)
    ElMessage.success('Đã lưu cấu hình toàn cục thành công')
  } catch (err) {
    ElMessage.error('Lỗi khi lưu cấu hình toàn cục')
  } finally {
    globalSaving.value = false
  }
}

// Category Config API Call
const loadCategoryConfig = async () => {
  if (!selectedCategoryId.value) return
  categoryLoading.value = true
  try {
    const res = await axios.get(`/api/v1/alert-configs/category/${selectedCategoryId.value}`)
    const data = res.data.data
    categoryForm.id = data.id
    categoryForm.alertDays = data.alertDays
    categoryForm.emailNotify = data.emailNotify
    categoryForm.inAppNotify = data.inAppNotify
    categoryForm.continuousNotify = data.continuousNotify
    categoryForm.notifyInterval = data.notifyInterval || '1d'
    categoryForm.isInherited = data.inherited !== undefined ? data.inherited : data.isInherited
  } catch (err) {
    ElMessage.error('Không thể tải cấu hình danh mục')
  } finally {
    categoryLoading.value = false
  }
}

const saveCategoryConfig = async () => {
  if (!selectedCategoryId.value) return
  categorySaving.value = true
  try {
    await axios.post(`/api/v1/alert-configs/category/${selectedCategoryId.value}`, categoryForm)
    ElMessage.success('Đã lưu cấu hình danh mục thành công')
    loadCategoryConfig()
  } catch (err) {
    ElMessage.error('Lỗi khi lưu cấu hình danh mục')
  } finally {
    categorySaving.value = false
  }
}

const resetCategoryConfig = async () => {
  if (!selectedCategoryId.value) return
  categoryLoading.value = true
  try {
    await axios.delete(`/api/v1/alert-configs/category/${selectedCategoryId.value}`)
    ElMessage.success('Đã reset cấu hình danh mục về kế thừa')
    loadCategoryConfig()
  } catch (err) {
    ElMessage.error('Lỗi khi reset cấu hình danh mục')
  } finally {
    categoryLoading.value = false
  }
}

// Document Config API Call
const loadDocumentConfig = async () => {
  if (!selectedDocumentId.value) return
  documentLoading.value = true
  try {
    const res = await axios.get(`/api/v1/alert-configs/document/${selectedDocumentId.value}`)
    const data = res.data.data
    documentForm.id = data.id
    documentForm.alertDays = data.alertDays
    documentForm.emailNotify = data.emailNotify
    documentForm.inAppNotify = data.inAppNotify
    documentForm.continuousNotify = data.continuousNotify
    documentForm.notifyInterval = data.notifyInterval || '1d'
    documentForm.isInherited = data.inherited !== undefined ? data.inherited : data.isInherited
  } catch (err) {
    ElMessage.error('Không thể tải cấu hình văn bản')
  } finally {
    documentLoading.value = false
  }
}

const saveDocumentConfig = async () => {
  if (!selectedDocumentId.value) return
  documentSaving.value = true
  try {
    await axios.post(`/api/v1/alert-configs/document/${selectedDocumentId.value}`, documentForm)
    ElMessage.success('Đã lưu cấu hình văn bản thành công')
    loadDocumentConfig()
  } catch (err) {
    ElMessage.error('Lỗi khi lưu cấu hình văn bản')
  } finally {
    documentSaving.value = false
  }
}

const resetDocumentConfig = async () => {
  if (!selectedDocumentId.value) return
  documentLoading.value = true
  try {
    await axios.delete(`/api/v1/alert-configs/document/${selectedDocumentId.value}`)
    ElMessage.success('Đã reset cấu hình văn bản về kế thừa')
    loadDocumentConfig()
  } catch (err) {
    ElMessage.error('Lỗi khi reset cấu hình văn bản')
  } finally {
    documentLoading.value = false
  }
}

onMounted(() => {
  loadGlobalConfig()
  fetchCategories()
})
</script>

<style scoped>
.alert-configs-container {
  padding: 10px 0;
}

.config-card {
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

.config-tabs {
  margin-top: 15px;
}

.tab-pane-content {
  padding: 20px 0;
}

.tab-desc {
  font-size: 14px;
  color: #64748b;
  margin-bottom: 24px;
  line-height: 1.5;
}

.conditional-config-form {
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px dashed #e2e8f0;
}
</style>
