<template>
  <div class="notifications-container">
    <el-card class="notifications-card">
      <template #header>
        <div class="card-header">
          <span class="card-title">Thông báo hệ thống</span>
          <div class="header-actions">
            <el-button-group>
              <el-button :type="filterRead === 'ALL' ? 'primary' : 'default'" @click="setFilter('ALL')">
                Tất cả
              </el-button>
              <el-button :type="filterRead === 'UNREAD' ? 'primary' : 'default'" @click="setFilter('UNREAD')">
                Chưa đọc
              </el-button>
            </el-button-group>
            <el-button type="success" :disabled="unreadCount === 0" @click="markAllAsRead">
              <el-icon><Check /></el-icon> Đánh dấu tất cả đã đọc
            </el-button>
          </div>
        </div>
      </template>

      <div v-loading="loading" class="notifications-list-wrapper">
        <el-table
          v-if="filteredNotifications.length > 0"
          :data="filteredNotifications"
          style="width: 100%"
          :row-class-name="getRowClass"
        >
          <el-table-column width="60" align="center">
            <template #default="{ row }">
              <span class="unread-dot" v-if="!row.isRead"></span>
            </template>
          </el-table-column>

          <el-table-column label="Nội dung" min-width="400">
            <template #default="{ row }">
              <div class="notification-info" @click="handleNotificationClick(row)">
                <h4 class="notification-msg">{{ row.message }}</h4>
                <div class="notification-meta">
                  <span class="doc-link">
                    Văn bản: {{ row.documentTitle }} ({{ row.documentCode }})
                  </span>
                  <span class="separator">|</span>
                  <span class="sent-time">{{ formatTime(row.sentAt) }}</span>
                </div>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="Loại" width="150" align="center">
            <template #default="{ row }">
              <el-tag :type="getTypeTag(row.type)">
                {{ getTypeLabel(row.type) }}
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column label="Thao tác" width="160" align="center">
            <template #default="{ row }">
              <el-button
                v-if="!row.isRead"
                type="text"
                size="small"
                @click.stop="markAsRead(row.id)"
              >
                Đánh dấu đã đọc
              </el-button>
              <el-button
                type="text"
                size="small"
                @click.stop="viewDocument(row.documentId)"
              >
                Chi tiết
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <div v-else class="empty-notifications">
          <el-empty description="Không có thông báo nào" />
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import axios from '../api/axios'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'

const router = useRouter()
const loading = ref(false)
const notifications = ref<any[]>([])
const filterRead = ref<'ALL' | 'UNREAD'>('ALL')

const unreadCount = computed(() => {
  return notifications.value.filter(n => !n.isRead).length
})

const filteredNotifications = computed(() => {
  if (filterRead.value === 'UNREAD') {
    return notifications.value.filter(n => !n.isRead)
  }
  return notifications.value
})

const setFilter = (type: 'ALL' | 'UNREAD') => {
  filterRead.value = type
}

const fetchNotifications = async () => {
  loading.value = true
  try {
    const res = await axios.get('/api/v1/notifications')
    notifications.value = res.data.data
  } catch (err) {
    console.error(err)
    ElMessage.error('Không thể tải danh sách thông báo')
  } finally {
    loading.value = false
  }
}

const markAsRead = async (id: number) => {
  try {
    await axios.patch(`/api/v1/notifications/${id}/read`)
    const index = notifications.value.findIndex(n => n.id === id)
    if (index !== -1) {
      notifications.value[index].isRead = true
    }
    ElMessage.success('Đã đánh dấu đã đọc')
  } catch (err) {
    console.error(err)
    ElMessage.error('Lỗi khi đánh dấu thông báo')
  }
}

const markAllAsRead = async () => {
  try {
    await axios.patch('/api/v1/notifications/read-all')
    notifications.value.forEach(n => {
      n.isRead = true
    })
    ElMessage.success('Đã đánh dấu tất cả là đã đọc')
  } catch (err) {
    console.error(err)
    ElMessage.error('Lỗi khi đánh dấu tất cả thông báo')
  }
}

const handleNotificationClick = (row: any) => {
  if (!row.isRead) {
    markAsRead(row.id)
  }
  viewDocument(row.documentId)
}

const viewDocument = (docId: number) => {
  router.push(`/documents/${docId}`)
}

const formatTime = (timeStr: string) => {
  if (!timeStr) return ''
  return dayjs(timeStr).format('DD/MM/YYYY HH:mm')
}

const getTypeTag = (type: string) => {
  switch (type) {
    case 'EXPIRED': return 'danger'
    case 'EXPIRING': return 'warning'
    default: return 'info'
  }
}

const getTypeLabel = (type: string) => {
  switch (type) {
    case 'EXPIRED': return 'ĐÃ HẾT HẠN'
    case 'EXPIRING': return 'SẮP HẾT HẠN'
    default: return type
  }
}

const getRowClass = ({ row }: { row: any }) => {
  return row.isRead ? 'read-row' : 'unread-row'
}

onMounted(() => {
  fetchNotifications()
})
</script>

<style scoped>
.notifications-container {
  padding: 10px 0;
}

.notifications-card {
  padding: 12px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  font-size: 18px;
  font-weight: 700;
  color: #1e293b;
}

.header-actions {
  display: flex;
  gap: 15px;
}

.notifications-list-wrapper {
  margin-top: 15px;
}

.unread-dot {
  display: inline-block;
  width: 10px;
  height: 10px;
  background-color: #ef4444;
  border-radius: 50%;
}

.notification-info {
  cursor: pointer;
}

.notification-msg {
  margin: 0 0 6px 0;
  font-size: 14px;
  font-weight: 600;
  color: #1e293b;
}

:deep(.unread-row) .notification-msg {
  color: #0f172a;
}

:deep(.read-row) .notification-msg {
  color: #64748b;
  font-weight: normal;
}

.notification-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #94a3b8;
}

.doc-link {
  color: #4f46e5;
  font-weight: 500;
}

.empty-notifications {
  padding: 60px 0;
  text-align: center;
}
</style>
