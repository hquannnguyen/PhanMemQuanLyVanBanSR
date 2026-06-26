<template>
  <div class="audit-logs-container">
    <el-card class="table-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">Lịch sử tác động & Nhật ký hệ thống (Audit Log)</span>
        </div>
      </template>

      <!-- Logs Table -->
      <el-table v-loading="loading" :data="tableData" border stripe style="width: 100%">
        <el-table-column prop="createdAt" label="Thời gian" width="165" align="center">
          <template #default="{ row }">
            {{ formatDateTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column prop="username" label="Tài khoản" width="130" />
        <el-table-column prop="action" label="Hành động" width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <el-tag :type="getActionTagType(row.action)">
              {{ row.action }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="entityType" label="Đối tượng tác động" width="160" show-overflow-tooltip />
        <el-table-column prop="entityId" label="ID Đối tượng" width="110" align="center" />
        <el-table-column prop="ipAddress" label="Địa chỉ IP" width="130" align="center" />
        <el-table-column prop="requestMethod" label="Method" width="90" align="center">
          <template #default="{ row }">
            <span :class="['method-badge', row.requestMethod.toLowerCase()]">
              {{ row.requestMethod }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="requestUri" label="Đường dẫn API" min-width="200" show-overflow-tooltip />
        <el-table-column label="Chi tiết" width="100" fixed="right" align="center">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="viewDetail(row)">
              Xem JSON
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

    <!-- JSON View Dialog -->
    <el-dialog
      v-model="dialogVisible"
      title="Chi tiết Nhật ký Tác động"
      width="650px"
      destroy-on-close
    >
      <div v-if="selectedLog" class="log-detail-dialog-content">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="Tài khoản thực hiện">{{ selectedLog.username }}</el-descriptions-item>
          <el-descriptions-item label="Hành động">{{ selectedLog.action }}</el-descriptions-item>
          <el-descriptions-item label="Đối tượng">{{ selectedLog.entityType }}</el-descriptions-item>
          <el-descriptions-item label="ID Đối tượng">{{ selectedLog.entityId || '-' }}</el-descriptions-item>
          <el-descriptions-item label="Địa chỉ IP">{{ selectedLog.ipAddress }}</el-descriptions-item>
          <el-descriptions-item label="Thời gian">{{ formatDateTime(selectedLog.createdAt) }}</el-descriptions-item>
          <el-descriptions-item label="HTTP Method">{{ selectedLog.requestMethod }}</el-descriptions-item>
          <el-descriptions-item label="API Endpoint">{{ selectedLog.requestUri }}</el-descriptions-item>
          <el-descriptions-item label="Trình duyệt / Agent" :span="2">{{ selectedLog.userAgent }}</el-descriptions-item>
        </el-descriptions>

        <div class="json-comparisons">
          <div class="json-block">
            <h4>Giá trị Cũ (Old Value):</h4>
            <pre class="json-preview"><code>{{ formatJson(selectedLog.oldValue) }}</code></pre>
          </div>
          <div class="json-block">
            <h4>Giá trị Mới (New Value):</h4>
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

// Dialog detail view
const dialogVisible = ref(false)
const selectedLog = ref<any>(null)

// Format Helpers
const formatDateTime = (dateStr: string) => {
  if (!dateStr) return '-'
  return dayjs(dateStr).format('DD/MM/YYYY HH:mm:ss')
}

const getActionTagType = (action: string) => {
  if (action.includes('CREATE')) return 'success'
  if (action.includes('UPDATE')) return 'warning'
  if (action.includes('DELETE')) return 'danger'
  if (action.includes('LOGIN')) return 'info'
  return ''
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

// Fetch logs list
const fetchLogs = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/audit-logs', {
      params: {
        page: pagination.page - 1, // backend is 0-indexed
        size: pagination.size,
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
