<template>
  <div class="audit-logs-container">
    <el-card class="table-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">Lịch sử tác động & Nhật ký hệ thống (Audit Log)</span>
        </div>
      </template>

      <!-- Advanced Filters -->
      <div class="filters-bar">
        <el-input
          v-model="filters.username"
          placeholder="Tài khoản..."
          class="filter-item"
          clearable
          @keyup.enter="handleSearch"
        />
        
        <el-select v-model="filters.module" placeholder="Chọn phân hệ" clearable class="filter-item">
          <el-option label="USER" value="USER" />
          <el-option label="DOCUMENT" value="DOCUMENT" />
          <el-option label="CATEGORY" value="CATEGORY" />
          <el-option label="EVALUATION" value="EVALUATION" />
          <el-option label="NOTIFICATION" value="NOTIFICATION" />
          <el-option label="SYSTEM" value="SYSTEM" />
        </el-select>

        <el-select v-model="filters.action" placeholder="Chọn hành động" clearable class="filter-item">
          <el-option label="LOGIN" value="LOGIN" />
          <el-option label="LOGOUT" value="LOGOUT" />
          <el-option label="CREATE" value="CREATE" />
          <el-option label="UPDATE" value="UPDATE" />
          <el-option label="DELETE" value="DELETE" />
          <el-option label="EXPORT" value="EXPORT" />
          <el-option label="IMPORT" value="IMPORT" />
          <el-option label="DOWNLOAD" value="DOWNLOAD" />
          <el-option label="UPLOAD" value="UPLOAD" />
        </el-select>

        <el-select v-model="filters.status" placeholder="Chọn trạng thái" clearable class="filter-item">
          <el-option label="SUCCESS" value="SUCCESS" />
          <el-option label="FAILED" value="FAILED" />
        </el-select>

        <el-date-picker
          v-model="filters.dateRange"
          type="datetimerange"
          range-separator="Tới"
          start-placeholder="Từ ngày"
          end-placeholder="Đến ngày"
          class="filter-date-range"
          value-format="YYYY-MM-DDTHH:mm:ss"
        />

        <div class="filter-buttons">
          <el-button type="primary" @click="handleSearch">Tìm kiếm</el-button>
          <el-button @click="handleReset">Đặt lại</el-button>
        </div>
      </div>

      <!-- Logs Table -->
      <el-table v-loading="loading" :data="tableData" border stripe style="width: 100%">
        <el-table-column prop="createdAt" label="Thời gian" width="165" align="center">
          <template #default="{ row }">
            {{ formatDateTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column prop="username" label="Tài khoản" width="120" show-overflow-tooltip />
        <el-table-column prop="module" label="Phân hệ" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="getModuleTagType(row.module)">
              {{ row.module }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="action" label="Hành động" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="getActionTagType(row.action)">
              {{ row.action }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="Trạng thái" width="115" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'SUCCESS' ? 'success' : 'danger'" effect="dark">
              {{ row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="Mô tả" min-width="200" show-overflow-tooltip />
        <el-table-column prop="ipAddress" label="Địa chỉ IP" width="120" align="center" show-overflow-tooltip />
        <el-table-column prop="requestMethod" label="Method" width="85" align="center">
          <template #default="{ row }">
            <span :class="['method-badge', row.requestMethod ? row.requestMethod.toLowerCase() : '']">
              {{ row.requestMethod || '-' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="requestUri" label="API Endpoint" min-width="160" show-overflow-tooltip />
        <el-table-column label="Chi tiết" width="100" fixed="right" align="center">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="viewDetail(row)">
              Xem Chi Tiết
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

    <!-- Detailed View Dialog -->
    <el-dialog
      v-model="dialogVisible"
      title="Chi tiết Nhật ký Tác động"
      width="700px"
      destroy-on-close
    >
      <div v-if="selectedLog" class="log-detail-dialog-content">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="Tài khoản">{{ selectedLog.username }}</el-descriptions-item>
          <el-descriptions-item label="Phân hệ">{{ selectedLog.module }}</el-descriptions-item>
          <el-descriptions-item label="Hành động">{{ selectedLog.action }}</el-descriptions-item>
          <el-descriptions-item label="Trạng thái">
            <el-tag :type="selectedLog.status === 'SUCCESS' ? 'success' : 'danger'" effect="dark" size="small">
              {{ selectedLog.status }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="Mô tả tác vụ" :span="2">{{ selectedLog.description || '-' }}</el-descriptions-item>
          
          <el-descriptions-item v-if="selectedLog.status === 'FAILED'" label="Chi tiết lỗi" :span="2">
            <div class="error-message-box">{{ selectedLog.errorMessage || 'Không có chi tiết lỗi' }}</div>
          </el-descriptions-item>

          <el-descriptions-item label="Địa chỉ IP">{{ selectedLog.ipAddress || '-' }}</el-descriptions-item>
          <el-descriptions-item label="Thời gian">{{ formatDateTime(selectedLog.createdAt) }}</el-descriptions-item>
          <el-descriptions-item label="HTTP Method">{{ selectedLog.requestMethod || '-' }}</el-descriptions-item>
          <el-descriptions-item label="API Endpoint">{{ selectedLog.requestUri || '-' }}</el-descriptions-item>
          <el-descriptions-item label="Trình duyệt / Agent" :span="2">{{ selectedLog.userAgent || '-' }}</el-descriptions-item>
        </el-descriptions>

        <div class="json-comparisons" v-if="selectedLog.oldValue || selectedLog.newValue">
          <div class="json-block" v-if="selectedLog.oldValue">
            <h4>Giá trị trước thay đổi (Old Value):</h4>
            <pre class="json-preview"><code>{{ formatJson(selectedLog.oldValue) }}</code></pre>
          </div>
          <div class="json-block" v-if="selectedLog.newValue">
            <h4>Giá trị sau thay đổi (New Value):</h4>
            <pre class="json-preview"><code>{{ formatJson(selectedLog.newValue) }}</code></pre>
          </div>
        </div>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="dialogVisible = false">Đóng</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import axios from '../api/axios'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'

const loading = ref(false)
const tableData = ref<any[]>([])

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0,
})

const filters = reactive({
  username: '',
  module: '',
  action: '',
  status: '',
  dateRange: null as any,
})

const dialogVisible = ref(false)
const selectedLog = ref<any>(null)

const formatDateTime = (dateStr: string) => {
  if (!dateStr) return '-'
  return dayjs(dateStr).format('DD/MM/YYYY HH:mm:ss')
}

const getModuleTagType = (mod: string) => {
  switch (mod) {
    case 'DOCUMENT': return 'success'
    case 'USER': return 'primary'
    case 'CATEGORY': return 'warning'
    case 'EVALUATION': return 'info'
    case 'NOTIFICATION': return 'danger'
    case 'SYSTEM': return 'danger'
    default: return ''
  }
}

const getActionTagType = (action: string) => {
  switch (action) {
    case 'CREATE': return 'success'
    case 'UPDATE': return 'warning'
    case 'DELETE': return 'danger'
    case 'LOGIN': return 'info'
    case 'LOGOUT': return 'info'
    case 'EXPORT': return 'primary'
    case 'UPLOAD': return 'success'
    default: return ''
  }
}

const formatJson = (val: any) => {
  if (!val) return 'null'
  if (typeof val === 'string') {
    try {
      return JSON.stringify(JSON.parse(val), null, 2)
    } catch {
      return val
    }
  }
  return JSON.stringify(val, null, 2)
}

const fetchLogs = async () => {
  loading.value = true
  try {
    let fromDate = null
    let toDate = null
    if (filters.dateRange && filters.dateRange.length === 2) {
      fromDate = filters.dateRange[0]
      toDate = filters.dateRange[1]
    }

    const res = await axios.get('/api/v1/audit-logs', {
      params: {
        page: pagination.page - 1,
        size: pagination.size,
        username: filters.username || null,
        module: filters.module || null,
        action: filters.action || null,
        status: filters.status || null,
        fromDate: fromDate,
        toDate: toDate,
      }
    })
    const pageData = res.data.data
    tableData.value = pageData.content
    pagination.total = pageData.totalElements
  } catch (err) {
    ElMessage.error('Không thể tải lịch sử tác động (Audit Log)')
    console.error(err)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.page = 1
  fetchLogs()
}

const handleReset = () => {
  filters.username = ''
  filters.module = ''
  filters.action = ''
  filters.status = ''
  filters.dateRange = null
  pagination.page = 1
  fetchLogs()
}

const handleSizeChange = (val: number) => {
  pagination.size = val
  pagination.page = 1
  fetchLogs()
}

const handleCurrentChange = (val: number) => {
  pagination.page = val
  fetchLogs()
}

const viewDetail = (row: any) => {
  selectedLog.value = row
  dialogVisible.value = true
}

onMounted(() => {
  fetchLogs()
})
</script>

<style scoped>
.audit-logs-container {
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

.filters-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 20px;
  background-color: #f8fafc;
  padding: 16px;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  align-items: center;
}

.filter-item {
  width: 150px;
}

.filter-date-range {
  width: 320px !important;
}

.filter-buttons {
  display: flex;
  gap: 8px;
}

.method-badge {
  display: inline-block;
  font-size: 11px;
  font-weight: 700;
  padding: 2px 6px;
  border-radius: 4px;
  text-transform: uppercase;
}

.method-badge.get { background-color: #e0f2fe; color: #0369a1; }
.method-badge.post { background-color: #dcfce7; color: #15803d; }
.method-badge.put { background-color: #fef3c7; color: #b45309; }
.method-badge.delete { background-color: #fee2e2; color: #b91c1c; }
.method-badge.patch { background-color: #f3e8ff; color: #6b21a8; }

.pagination-container {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}

.error-message-box {
  background-color: #fff1f2;
  border: 1px solid #fecdd3;
  color: #be123c;
  padding: 8px 12px;
  border-radius: 4px;
  font-family: monospace;
  font-size: 12px;
  white-space: pre-wrap;
  word-break: break-all;
  max-height: 120px;
  overflow-y: auto;
}

.json-comparisons {
  margin-top: 20px;
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.json-block h4 {
  margin-bottom: 6px;
  color: #334155;
  font-size: 13px;
  font-weight: 600;
}

.json-preview {
  background-color: #0f172a;
  color: #cbd5e1;
  padding: 12px;
  border-radius: 6px;
  max-height: 180px;
  overflow-y: auto;
  font-family: Menlo, Monaco, Consolas, "Courier New", monospace;
  font-size: 12px;
  margin: 0;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
}
</style>
