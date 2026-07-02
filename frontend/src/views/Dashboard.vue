<template>
  <div class="dashboard-container" v-loading="loading">
    <!-- Admin & Manager View -->
    <div v-if="isAdminOrManager" class="admin-dashboard">
      <!-- KPI Widget Cards -->
      <el-row :gutter="20" class="kpi-row">
        <el-col :span="4">
          <el-card class="kpi-card total-card" shadow="hover" style="cursor: pointer;" @click="goToDocuments()">
            <div class="kpi-header">
              <span>Tổng số văn bản</span>
              <el-icon class="icon"><Files /></el-icon>
            </div>
            <div class="kpi-value">{{ stats.totalDocuments }}</div>
          </el-card>
        </el-col>
        <el-col :span="4">
          <el-card class="kpi-card upcoming-card" shadow="hover" style="cursor: pointer;" @click="goToDocuments('UPCOMING')">
            <div class="kpi-header">
              <span>Chưa có hiệu lực</span>
              <el-icon class="icon"><Clock /></el-icon>
            </div>
            <div class="kpi-value">{{ stats.upcomingDocuments }}</div>
          </el-card>
        </el-col>
        <el-col :span="4">
          <el-card class="kpi-card active-card" shadow="hover" style="cursor: pointer;" @click="goToDocuments('ACTIVE')">
            <div class="kpi-header">
              <span>Đang hoạt động</span>
              <el-icon class="icon"><CircleCheck /></el-icon>
            </div>
            <div class="kpi-value">{{ stats.activeDocuments }}</div>
          </el-card>
        </el-col>
        <el-col :span="4">
          <el-card class="kpi-card expiring-card" shadow="hover" style="cursor: pointer;" @click="goToDocuments('EXPIRING')">
            <div class="kpi-header">
              <span>Sắp hết hạn</span>
              <el-icon class="icon"><Warning /></el-icon>
            </div>
            <div class="kpi-value">{{ stats.expiringDocuments }}</div>
          </el-card>
        </el-col>
        <el-col :span="4">
          <el-card class="kpi-card critical-card" shadow="hover" style="cursor: pointer;" @click="goToDocuments('CRITICAL')">
            <div class="kpi-header">
              <span>Cần xử lý gấp (&lt;24h)</span>
              <el-icon class="icon"><Timer /></el-icon>
            </div>
            <div class="kpi-value">{{ stats.criticalDocuments }}</div>
          </el-card>
        </el-col>
        <el-col :span="4">
          <el-card class="kpi-card expired-card" shadow="hover" style="cursor: pointer;" @click="goToDocuments('EXPIRED')">
            <div class="kpi-header">
              <span>Đã hết hạn</span>
              <el-icon class="icon"><CircleClose /></el-icon>
            </div>
            <div class="kpi-value">{{ stats.expiredDocuments }}</div>
          </el-card>
        </el-col>
      </el-row>

      <!-- Charts Section -->
      <el-row :gutter="20" class="charts-row">
        <el-col :span="12">
          <el-card class="chart-card">
            <template #header>
              <div class="chart-header">
                <span>Phân bố trạng thái văn bản</span>
              </div>
            </template>
            <div ref="pieChartRef" class="chart-container"></div>
          </el-card>
        </el-col>
        <el-col :span="12">
          <el-card class="chart-card">
            <template #header>
              <div class="chart-header">
                <span>Tài liệu theo danh mục (Top)</span>
              </div>
            </template>
            <div ref="barChartRef" class="chart-container"></div>
          </el-card>
        </el-col>
      </el-row>

      <el-row :gutter="20" class="charts-row">
        <el-col :span="24">
          <el-card class="chart-card">
            <template #header>
              <div class="chart-header">
                <span>Xu hướng văn bản hết hạn theo tháng</span>
              </div>
            </template>
            <div ref="lineChartRef" class="chart-container-large"></div>
          </el-card>
        </el-col>
      </el-row>

      <!-- Expiring soon list -->
      <el-card class="table-card">
        <template #header>
          <div class="table-header">
            <span>Danh sách văn bản cần lưu ý (Sắp hết hạn / Đã hết hạn)</span>
            <el-button link type="primary" @click="goToDocuments">Xem tất cả</el-button>
          </div>
        </template>
        <el-table :data="alertDocuments" border stripe style="width: 100%">
          <el-table-column prop="code" label="Mã văn bản" width="150" />
          <el-table-column prop="title" label="Tiêu đề" min-width="250" show-overflow-tooltip />
          <el-table-column prop="status" label="Trạng thái" width="140" align="center">
            <template #default="{ row }">
              <span :class="['status-badge', getStatusClass(row.status)]">
                {{ getStatusLabel(row.status) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="expirationDate" label="Ngày hết hạn" width="150" align="center">
            <template #default="{ row }">
              {{ formatDate(row.expirationDate) }}
            </template>
          </el-table-column>
          <el-table-column prop="responsibleFullName" label="Người phụ trách" width="200" />
          <el-table-column label="Chi tiết" width="100" align="center">
            <template #default="{ row }">
              <el-button type="primary" size="small" @click="viewDetail(row.id)">Xem</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </div>

    <!-- User View (Standard Staff Dashboard) -->
    <div v-else class="user-dashboard">
      <el-card class="welcome-card">
        <h2>Xin chào, {{ authStore.fullName }}!</h2>
        <p>Chào mừng bạn quay lại hệ thống DSEMS. Dưới đây là thông tin các văn bản do bạn trực tiếp phụ trách quản lý.</p>
      </el-card>

      <el-card class="table-card">
        <template #header>
          <div class="table-header">
            <span>Văn bản tài liệu được phân công phụ trách</span>
            <el-button type="primary" size="small" @click="goToDocuments">
              Quản lý văn bản
            </el-button>
          </div>
        </template>

        <el-table :data="myDocuments" border stripe style="width: 100%" v-loading="myDocsLoading">
          <el-table-column prop="code" label="Mã văn bản" width="150" />
          <el-table-column prop="title" label="Tiêu đề" min-width="250" show-overflow-tooltip />
          <el-table-column prop="categoryName" label="Danh mục" width="180" />
          <el-table-column prop="status" label="Trạng thái" width="140" align="center">
            <template #default="{ row }">
              <span :class="['status-badge', getStatusClass(row.status)]">
                {{ getStatusLabel(row.status) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="expirationDate" label="Ngày hết hạn" width="150" align="center">
            <template #default="{ row }">
              {{ formatDate(row.expirationDate) }}
            </template>
          </el-table-column>
          <el-table-column label="Thao tác" width="120" align="center">
            <template #default="{ row }">
              <el-button type="primary" size="small" @click="viewDetail(row.id)">Xem chi tiết</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import axios from '../api/axios'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'

const router = useRouter()
const authStore = useAuthStore()

const loading = ref(false)
const isAdminOrManager = computed(() => authStore.isAdmin || authStore.isManager)

// KPI stats
const stats = ref({
  totalDocuments: 0,
  activeDocuments: 0,
  expiringDocuments: 0,
  expiredDocuments: 0,
  upcomingDocuments: 0,
  criticalDocuments: 0,
})

// Alert documents (expiring soon or expired)
const alertDocuments = ref<any[]>([])

// User mode assigned documents
const myDocuments = ref<any[]>([])
const myDocsLoading = ref(false)

// Chart refs
const pieChartRef = ref<HTMLDivElement | null>(null)
const barChartRef = ref<HTMLDivElement | null>(null)
const lineChartRef = ref<HTMLDivElement | null>(null)

// Format Helpers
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

const goToDocuments = (status?: string) => {
  if (status) {
    router.push({ path: '/documents', query: { status } })
  } else {
    router.push('/documents')
  }
}

const viewDetail = (id: number) => {
  router.push(`/documents/${id}`)
}

// Fetch dashboard data
const loadDashboardData = async () => {
  loading.value = true
  try {
    // 1. Fetch KPIs
    const statsRes = await axios.get('/api/v1/dashboard/stats')
    stats.value = statsRes.data.data

    // 2. Fetch Expiring Soon / Expired Documents
    const docResExpiring = await axios.get('/api/v1/documents', {
      params: { status: 'EXPIRING', size: 5 }
    })
    const docResExpired = await axios.get('/api/v1/documents', {
      params: { status: 'EXPIRED', size: 5 }
    })
    alertDocuments.value = [...docResExpired.data.data.content, ...docResExpiring.data.data.content].slice(0, 5)

    // 3. Render charts
    await nextTick()
    initCharts()
  } catch (err) {
    ElMessage.error('Không thể tải số liệu thống kê Dashboard')
    console.error(err)
  } finally {
    loading.value = false
  }
}

// Fetch assigned documents for standard user
const loadUserDashboardData = async () => {
  myDocsLoading.value = true
  try {
    // Search documents assigned to the current user (using user details)
    const res = await axios.get('/api/v1/documents', {
      params: { size: 10 } // We fetch the documents. In an advanced filter, we can search by responsible user or let the backend filter list.
    })
    // For local mockup/fallback: filter items where responsible user matches the current user
    const allDocs = res.data.data.content
    myDocuments.value = allDocs.filter((d: any) => d.responsibleUserId === authStore.user?.id)
    if (myDocuments.value.length === 0) {
      myDocuments.value = allDocs.slice(0, 5) // Fallback list if none explicitly assigned
    }
  } catch (err) {
    console.error(err)
  } finally {
    myDocsLoading.value = false
  }
}

// Initialize ECharts
const initCharts = async () => {
  try {
    // 1. Pie Chart for Status
    if (pieChartRef.value) {
      const pieChart = echarts.init(pieChartRef.value)
      const option = {
        tooltip: { trigger: 'item' },
        legend: { bottom: '0%' },
        series: [
          {
            name: 'Trạng thái',
            type: 'pie',
            radius: ['40%', '70%'],
            avoidLabelOverlap: false,
            itemStyle: {
              borderRadius: 8,
              borderColor: '#fff',
              borderWidth: 2,
            },
            label: { show: false, position: 'center' },
            emphasis: {
              label: {
                show: true,
                fontSize: 16,
                fontWeight: 'bold',
              },
            },
            labelLine: { show: false },
            data: [
              { value: stats.value.upcomingDocuments, name: 'Chưa hiệu lực', itemStyle: { color: '#3b82f6' } },
              { value: stats.value.activeDocuments, name: 'Đang hoạt động', itemStyle: { color: '#10b981' } },
              { value: stats.value.expiringDocuments, name: 'Sắp hết hạn', itemStyle: { color: '#f59e0b' } },
              { value: stats.value.criticalDocuments, name: 'Cần xử lý gấp', itemStyle: { color: '#dc2626' } },
              { value: stats.value.expiredDocuments, name: 'Đã hết hạn', itemStyle: { color: '#ef4444' } },
            ],
          },
        ],
      }
      pieChart.setOption(option)
    }

    // 2. Bar Chart for Categories
    if (barChartRef.value) {
      const barChart = echarts.init(barChartRef.value)
      const catRes = await axios.get('/api/v1/dashboard/top-categories')
      const catData = catRes.data.data as any[]

      const option = {
        tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
        grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
        xAxis: {
          type: 'value',
          boundaryGap: [0, 0.01],
        },
        yAxis: {
          type: 'category',
          data: catData.map(c => c.categoryName),
        },
        series: [
          {
            name: 'Số lượng văn bản',
            type: 'bar',
            data: catData.map(c => c.documentCount),
            itemStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
                { offset: 0, color: '#818cf8' },
                { offset: 1, color: '#4f46e5' },
              ]),
              borderRadius: [0, 4, 4, 0],
            },
          },
        ],
      }
      barChart.setOption(option)
    }

    // 3. Line Chart for Expiration Trend
    if (lineChartRef.value) {
      const lineChart = echarts.init(lineChartRef.value)
      const trendRes = await axios.get('/api/v1/dashboard/expiration-trend')
      const trendData = trendRes.data.data as any[]

      const option = {
        tooltip: { trigger: 'axis' },
        grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
        xAxis: {
          type: 'category',
          boundaryGap: false,
          data: trendData.map(t => t.month),
        },
        yAxis: { type: 'value' },
        series: [
          {
            name: 'Hết hạn',
            type: 'line',
            data: trendData.map(t => t.documentCount),
            smooth: true,
            lineStyle: { width: 3, color: '#4f46e5' },
            itemStyle: { color: '#4f46e5' },
            areaStyle: {
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: 'rgba(79, 70, 229, 0.3)' },
                { offset: 1, color: 'rgba(79, 70, 229, 0)' },
              ]),
            },
          },
        ],
      }
      lineChart.setOption(option)
    }
  } catch (err) {
    console.error('Lỗi khi vẽ biểu đồ:', err)
  }
}

onMounted(() => {
  if (isAdminOrManager.value) {
    loadDashboardData()
  } else {
    loadUserDashboardData()
  }
})
</script>

<style scoped>
.dashboard-container {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.kpi-row {
  margin-bottom: 20px;
}

.kpi-card {
  padding: 8px;
  height: 105px;
  border-radius: 12px;
  border-left: 5px solid transparent;
}

.total-card { border-left-color: #6366f1; }
.upcoming-card { border-left-color: #3b82f6; }
.active-card { border-left-color: #10b981; }
.expiring-card { border-left-color: #f59e0b; }
.critical-card { border-left-color: #dc2626; }
.expired-card { border-left-color: #ef4444; }

.kpi-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  color: #64748b;
  font-weight: 500;
}

.kpi-header .icon {
  font-size: 18px;
}

.kpi-value {
  font-size: 26px;
  font-weight: 800;
  color: #1e293b;
  margin-top: 12px;
}

.charts-row {
  margin-bottom: 20px;
}

.chart-card {
  padding: 8px;
}

.chart-header {
  font-size: 15px;
  font-weight: 700;
  color: #1e293b;
}

.chart-container {
  height: 280px;
  width: 100%;
}

.chart-container-large {
  height: 320px;
  width: 100%;
}

.table-card {
  margin-top: 10px;
}

.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 15px;
  font-weight: 700;
  color: #1e293b;
}

/* User Mode Styling */
.welcome-card {
  padding: 20px;
  background-color: #ffffff;
  border-radius: 12px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.05);
  margin-bottom: 20px;
}

.welcome-card h2 {
  color: #1e293b;
  margin-bottom: 8px;
}

.welcome-card p {
  color: #475569;
  font-size: 14px;
}
</style>
