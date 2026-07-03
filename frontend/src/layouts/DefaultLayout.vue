<template>
  <el-container class="layout-container">
    <!-- Sidebar -->
    <el-aside :width="isCollapse ? '64px' : '240px'" class="aside-menu">
      <div class="brand">
        <el-icon :size="24"><DocumentChecked /></el-icon>
        <span v-if="!isCollapse" class="brand-text">DSEMS</span>
      </div>
      <el-menu
        :default-active="activeRoute"
        class="el-menu-vertical"
        :collapse="isCollapse"
        router
      >
        <el-menu-item index="/dashboard">
          <el-icon><Odometer /></el-icon>
          <template #title>Bảng điều khiển</template>
        </el-menu-item>

        <el-menu-item index="/documents">
          <el-icon><Files /></el-icon>
          <template #title>Quản lý văn bản</template>
        </el-menu-item>

        <el-menu-item
          v-if="hasRole(['ROLE_ADMIN', 'ROLE_MANAGER'])"
          index="/categories"
        >
          <el-icon><FolderOpened /></el-icon>
          <template #title>Danh mục văn bản</template>
        </el-menu-item>

        <el-menu-item
          v-if="hasRole(['ROLE_ADMIN', 'ROLE_MANAGER'])"
          index="/alert-configs"
        >
          <el-icon><Bell /></el-icon>
          <template #title>Cấu hình cảnh báo</template>
        </el-menu-item>

        <el-menu-item
          v-if="hasRole(['ROLE_ADMIN'])"
          index="/users"
        >
          <el-icon><User /></el-icon>
          <template #title>Người dùng</template>
        </el-menu-item>

        <el-menu-item
          v-if="hasRole(['ROLE_ADMIN'])"
          index="/audit-logs"
        >
          <el-icon><Checked /></el-icon>
          <template #title>Nhật ký hệ thống</template>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <!-- Header -->
      <el-header class="layout-header">
        <div class="header-left">
          <el-button
            link
            @click="isCollapse = !isCollapse"
            class="collapse-btn"
          >
            <el-icon :size="20">
              <Fold v-if="!isCollapse" />
              <Expand v-else />
            </el-icon>
          </el-button>
          <h3 class="page-title">{{ pageTitle }}</h3>
        </div>

        <div class="header-right">
          <!-- Notification Dropdown -->
          <el-dropdown
            ref="notificationDropdownRef"
            trigger="click"
            popper-class="notification-dropdown-popper"
            @visible-change="handleNotificationVisible"
          >
            <div class="notification-trigger">
              <el-badge
                :value="unreadCount"
                :max="99"
                :hidden="unreadCount === 0"
                class="badge-item"
              >
                <el-icon :size="20"><Bell /></el-icon>
              </el-badge>
            </div>

            <template #dropdown>
              <el-dropdown-menu class="notification-dropdown">
                <div class="notification-panel-header">
                  <div>
                    <h4>Thông báo</h4>
                    <p>{{ unreadCount }} thông báo chưa đọc</p>
                  </div>

                  <el-button
                    link
                    size="small"
                    type="primary"
                    @click.stop="openAllNotifications"
                  >
                    Xem tất cả
                  </el-button>
                </div>

                <div v-if="notifications.length === 0" class="empty-notifications">
                  Không có thông báo mới
                </div>

                <div v-else class="notification-list">
                  <div
                    v-if="notificationGroups.expired.length"
                    class="notification-section"
                  >
                    <div class="notification-section-title danger">
                      Văn bản đã hết hạn
                    </div>

                    <el-dropdown-item
                      v-for="item in notificationGroups.expired"
                      :key="item.id"
                      :class="{ unread: !item.isRead }"
                      class="notification-item"
                      @click="handleNotificationClick(item)"
                    >
                      <div class="notification-status-icon danger">!</div>

                      <div class="notification-content">
                        <div class="notification-main-line">
                          {{ getNotificationTitle(item) }}
                        </div>

                        <div class="notification-meta-line">
                          {{ getNotificationMeta(item) }}
                        </div>

                        <div
                          v-if="getNotificationDeadlineLine(item)"
                          class="notification-deadline-line"
                        >
                          <span class="deadline-label">Hạn:</span>
                          <span>{{ getNotificationDeadlineLine(item) }}</span>
                        </div>

                        <div class="notification-time-line">
                          {{ formatRelativeTime(item.sentAt || item.createdAt) }}
                        </div>
                      </div>

                      <span v-if="!item.isRead" class="unread-dot"></span>
                    </el-dropdown-item>
                  </div>

                  <div
                    v-if="notificationGroups.expiring.length"
                    class="notification-section"
                  >
                    <div class="notification-section-title warning">
                      Văn bản sắp hết hạn
                    </div>

                    <el-dropdown-item
                      v-for="item in notificationGroups.expiring"
                      :key="item.id"
                      :class="{ unread: !item.isRead }"
                      class="notification-item"
                      @click="handleNotificationClick(item)"
                    >
                      <div class="notification-status-icon warning">!</div>

                      <div class="notification-content">
                        <div class="notification-main-line">
                          {{ getNotificationTitle(item) }}
                        </div>

                        <div class="notification-meta-line">
                          {{ getNotificationMeta(item) }}
                        </div>

                        <div
                          v-if="getNotificationDeadlineLine(item)"
                          class="notification-deadline-line"
                        >
                          <span class="deadline-label">Hạn:</span>
                          <span>{{ getNotificationDeadlineLine(item) }}</span>
                        </div>

                        <div class="notification-time-line">
                          {{ formatRelativeTime(item.sentAt || item.createdAt) }}
                        </div>
                      </div>

                      <span v-if="!item.isRead" class="unread-dot"></span>
                    </el-dropdown-item>
                  </div>

                  <div
                    v-if="notificationGroups.others.length"
                    class="notification-section"
                  >
                    <div class="notification-section-title">
                      Thông báo khác
                    </div>

                    <el-dropdown-item
                      v-for="item in notificationGroups.others"
                      :key="item.id"
                      :class="{ unread: !item.isRead }"
                      class="notification-item"
                      @click="handleNotificationClick(item)"
                    >
                      <div class="notification-status-icon info">i</div>

                      <div class="notification-content">
                        <div class="notification-main-line">
                          {{ getNotificationTitle(item) }}
                        </div>

                        <div class="notification-meta-line">
                          {{ getNotificationMeta(item) }}
                        </div>

                        <div
                          v-if="getNotificationDeadlineLine(item)"
                          class="notification-deadline-line"
                        >
                          <span class="deadline-label">Hạn:</span>
                          <span>{{ getNotificationDeadlineLine(item) }}</span>
                        </div>

                        <div class="notification-time-line">
                          {{ formatRelativeTime(item.sentAt || item.createdAt) }}
                        </div>
                      </div>

                      <span v-if="!item.isRead" class="unread-dot"></span>
                    </el-dropdown-item>
                  </div>
                </div>

                <div class="dropdown-footer">
                  <el-button
                    link
                    size="small"
                    style="width: 100%"
                    @click="openAllNotifications"
                  >
                    Xem tất cả thông báo
                  </el-button>
                </div>
              </el-dropdown-menu>
            </template>
          </el-dropdown>

          <!-- User Dropdown -->
          <el-dropdown trigger="click">
            <div class="user-trigger">
              <el-avatar :size="32" class="user-avatar">{{ avatarName }}</el-avatar>
              <span class="username-display">{{ authStore.fullName }}</span>
              <el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <div class="user-info-section">
                  <p class="user-info-name">{{ authStore.fullName }}</p>
                  <p class="user-info-role">{{ roleDisplay }}</p>
                  <p class="user-info-dept">Phòng ban: {{ authStore.user?.department || 'N/A' }}</p>
                </div>
                <el-dropdown-item divided @click="showChangePasswordDialog = true">
                  <el-icon><Lock /></el-icon> Đổi mật khẩu
                </el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout" style="color: #ef4444;">
                  <el-icon><SwitchButton /></el-icon> Đăng xuất
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- Main Content -->
      <el-main class="layout-main">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>

    <!-- Change Password Dialog -->
    <el-dialog
      v-model="showChangePasswordDialog"
      title="Đổi mật khẩu tài khoản"
      width="400px"
      destroy-on-close
    >
      <el-form
        ref="passwordFormRef"
        :model="passwordForm"
        :rules="passwordRules"
        label-position="top"
      >
        <el-form-item label="Mật khẩu cũ" prop="oldPassword">
          <el-input
            v-model="passwordForm.oldPassword"
            type="password"
            show-password
            placeholder="Nhập mật khẩu hiện tại"
          />
        </el-form-item>
        <el-form-item label="Mật khẩu mới" prop="newPassword">
          <el-input
            v-model="passwordForm.newPassword"
            type="password"
            show-password
            placeholder="Nhập mật khẩu mới"
          />
        </el-form-item>
        <el-form-item label="Xác nhận mật khẩu mới" prop="confirmPassword">
          <el-input
            v-model="passwordForm.confirmPassword"
            type="password"
            show-password
            placeholder="Nhập lại mật khẩu mới"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="showChangePasswordDialog = false">Hủy bỏ</el-button>
          <el-button type="primary" :loading="passwordLoading" @click="handleChangePassword">
            Cập nhật
          </el-button>
        </div>
      </template>
    </el-dialog>
  </el-container>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import axios from '../api/axios'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import dayjs from 'dayjs'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
const notificationDropdownRef = ref<any>(null)

const isCollapse = ref(false)
const notifications = ref<any[]>([])
const unreadCount = computed(() => notifications.value.filter(n => !n.isRead).length)

// Fetch notifications periodically
let pollingInterval: any = null

const activeRoute = computed(() => route.path)

const pageTitle = computed(() => {
  switch (route.name) {
    case 'Dashboard': return 'Bảng điều khiển'
    case 'Documents': return 'Quản lý văn bản'
    case 'DocumentDetail': return 'Chi tiết văn bản'
    case 'Categories': return 'Danh mục văn bản'
    case 'AlertConfigs': return 'Cấu hình cảnh báo'
    case 'Users': return 'Quản lý người dùng'
    case 'AuditLogs': return 'Nhật ký hệ thống'
    default: return 'Hệ thống DSEMS'
  }
})

const avatarName = computed(() => {
  const name = authStore.fullName || ''
  if (!name) return 'U'
  const parts = name.split(' ')
  return parts[parts.length - 1].substring(0, 1).toUpperCase()
})

const roleDisplay = computed(() => {
  if (authStore.isAdmin) return 'Quản trị viên (Admin)'
  if (authStore.isManager) return 'Quản lý (Manager)'
  return 'Nhân viên (User)'
})

const hasRole = (roles: string[]) => {
  return roles.some(role => authStore.roles.includes(role))
}

// const formatTime = (time: string) => {
//   return dayjs(time).format('DD/MM/YYYY HH:mm')
// }
const formatDateTime = (date: string) => {
  if (!date) return '-'
  return dayjs(date).format('DD/MM/YYYY HH:mm')
}
const getNotificationText = (item: any) => {
  return String(item.message || item.title || '')
}

const getNotificationKind = (item: any) => {
  const type = String(item.type || '').toUpperCase()
  const message = getNotificationText(item).toLowerCase()

  if (
    type.includes('EXPIRED') ||
    type.includes('OVERDUE') ||
    message.includes('đã hết hạn') ||
    message.includes('quá hạn')
  ) {
    return 'expired'
  }

  if (
    type.includes('EXPIRING') ||
    type.includes('DEADLINE') ||
    message.includes('sắp hết hạn') ||
    message.includes('còn') ||
    message.includes('hết hạn sau')
  ) {
    return 'expiring'
  }

  return 'other'
}

const notificationGroups = computed(() => {
  const expired: any[] = []
  const expiring: any[] = []
  const others: any[] = []

  notifications.value.forEach((item: any) => {
    const kind = getNotificationKind(item)

    if (kind === 'expired') {
      expired.push(item)
      return
    }

    if (kind === 'expiring') {
      expiring.push(item)
      return
    }

    others.push(item)
  })

  return {
    expired,
    expiring,
    others,
  }
})

const extractTitleFromMessage = (message: string) => {
  if (!message) return ''

  const quoted = message.match(/[“"]([^”"]+)[”"]/)
  if (quoted?.[1]) return quoted[1]

  const bracket = message.match(/\[([^\]]+)\]/)
  if (bracket?.[1]) return bracket[1]

  return ''
}

const getNotificationTitle = (item: any) => {
  return (
    item.documentTitle ||
    item.title ||
    item.document?.title ||
    extractTitleFromMessage(item.message) ||
    'Thông báo văn bản'
  )
}

const getNotificationCode = (item: any) => {
  return item.documentCode || item.code || item.document?.code || ''
}

const getNotificationExpirationDate = (item: any) => {
  return (
    item.expirationDate ||
    item.documentExpirationDate ||
    item.expiredAt ||
    item.deadline ||
    item.dueDate ||
    item.document?.expirationDate ||
    item.document?.expiredAt ||
    item.document?.deadline ||
    item.document?.dueDate ||
    null
  )
}

const getNotificationRemainingText = (item: any) => {
  const expirationDate = getNotificationExpirationDate(item)

  if (expirationDate) {
    const now = dayjs()
    const expiredAt = dayjs(expirationDate)
    const diffMinutes = expiredAt.diff(now, 'minute')
    const diffHours = expiredAt.diff(now, 'hour')
    const diffDays = expiredAt.diff(now, 'day')

    if (diffMinutes <= 0) return 'Đã hết hạn'
    if (diffMinutes < 60) return `Còn ${diffMinutes} phút`
    if (diffHours < 24) return `Còn ${diffHours} giờ`

    return `Còn ${diffDays} ngày`
  }

  const message = getNotificationText(item).toLowerCase()

  const minuteMatch = message.match(/(?:còn|trong|sau)\s+(\d+)\s*(phút|minute|minutes)/i)
  if (minuteMatch?.[1]) return `Còn ${minuteMatch[1]} phút`

  const hourMatch = message.match(/(?:còn|trong|sau)\s+(\d+)\s*(giờ|hour|hours)/i)
  if (hourMatch?.[1]) return `Còn ${hourMatch[1]} giờ`

  const dayMatch = message.match(/(?:còn|trong|sau)\s+(\d+)\s*(ngày|day|days)/i)
  if (dayMatch?.[1]) return `Còn ${dayMatch[1]} ngày`

  if (message.includes('đã hết hạn') || message.includes('quá hạn')) {
    return 'Đã hết hạn'
  }

  return 'Sắp hết hạn'
}

const getNotificationDeadlineLine = (item: any) => {
  const expirationDate = getNotificationExpirationDate(item)

  if (expirationDate) {
    return `${formatDateTime(expirationDate)} • ${getNotificationRemainingText(item)}`
  }

  const remainingText = getNotificationRemainingText(item)
  if (remainingText && remainingText !== 'Sắp hết hạn') {
    return remainingText
  }

  return ''
}

// const formatDate = (date: string) => {
//   if (!date) return '-'
//   return dayjs(date).format('DD/MM/YYYY')
// }

const getNotificationMeta = (item: any) => {
  const code = getNotificationCode(item)
  const kind = getNotificationKind(item)
  const parts: string[] = []

  if (code) {
    parts.push(`Mã: ${code}`)
  }

  if (kind === 'expired') {
    parts.push('Đã hết hạn')
  } else if (kind === 'expiring') {
    parts.push(getNotificationRemainingText(item))
  }

  if (parts.length > 0) {
    return parts.join(' • ')
  }

  return getNotificationText(item)
}

const formatRelativeTime = (time: string) => {
  if (!time) return ''

  const now = dayjs()
  const target = dayjs(time)

  const diffMinutes = now.diff(target, 'minute')
  const diffHours = now.diff(target, 'hour')
  const diffDays = now.diff(target, 'day')

  if (diffMinutes < 1) return 'Vừa xong'
  if (diffMinutes < 60) return `${diffMinutes} phút trước`
  if (diffHours < 24) return `${diffHours} giờ trước`
  if (diffDays < 7) return `${diffDays} ngày trước`

  return target.format('DD/MM/YYYY HH:mm')
}

// Fetch user notifications from API
const fetchNotifications = async () => {
  try {
    const res = await axios.get('/api/v1/notifications')
    notifications.value = res.data.data
  } catch (err) {
    console.error('Lỗi khi fetch thông báo:', err)
  }
}

const handleNotificationVisible = (visible: boolean) => {
  if (visible) {
    fetchNotifications()
  }
}

const closeNotificationDropdown = () => {
  notificationDropdownRef.value?.handleClose?.()
}

const openAllNotifications = () => {
  closeNotificationDropdown()
  router.push('/notifications')
}

const handleNotificationClick = async (item: any) => {
  closeNotificationDropdown()

  if (!item.isRead) {
    try {
      await axios.patch(`/api/v1/notifications/${item.id}/read`)
      item.isRead = true
      fetchNotifications()
    } catch (err) {
      console.error(err)
    }
  }

  const documentId = item.documentId || item.document?.id
  if (documentId) {
    router.push(`/documents/${documentId}`)
    return
  }

  router.push('/notifications')
}

// Change Password Dialog state & validation
const showChangePasswordDialog = ref(false)
const passwordLoading = ref(false)
const passwordFormRef = ref<FormInstance>()

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})

const validateConfirmPassword = (_rule: any, value: any, callback: any) => {
  if (value !== passwordForm.newPassword) {
    callback(new Error('Mật khẩu xác nhận không trùng khớp!'))
  } else {
    callback()
  }
}

const passwordRules = reactive<FormRules>({
  oldPassword: [
    { required: true, message: 'Vui lòng nhập mật khẩu cũ', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: 'Vui lòng nhập mật khẩu mới', trigger: 'blur' },
    { min: 6, message: 'Mật khẩu phải từ 6 ký tự', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: 'Vui lòng nhập lại mật khẩu mới', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
})

const handleChangePassword = async () => {
  if (!passwordFormRef.value) return
  await passwordFormRef.value.validate(async (valid) => {
    if (valid) {
      passwordLoading.value = true
      try {
        await axios.put('/api/v1/users/change-password', {
          oldPassword: passwordForm.oldPassword,
          newPassword: passwordForm.newPassword
        })
        ElMessage.success('Đổi mật khẩu thành công')
        showChangePasswordDialog.value = false
        // Reset form
        passwordForm.oldPassword = ''
        passwordForm.newPassword = ''
        passwordForm.confirmPassword = ''
      } catch (err: any) {
        const errMsg = err.response?.data?.message || 'Không thể đổi mật khẩu'
        ElMessage.error(errMsg)
      } finally {
        passwordLoading.value = false
      }
    }
  })
}

const handleLogout = () => {
  authStore.logout()
  ElMessage.success('Đăng xuất thành công')
  router.push('/login')
}

onMounted(() => {
  fetchNotifications()
  // Poll every 30 seconds
  pollingInterval = setInterval(fetchNotifications, 30000)
})

onUnmounted(() => {
  if (pollingInterval) clearInterval(pollingInterval)
})
</script>

<style scoped>
.layout-container {
  height: 100vh;
  width: 100vw;
}

.aside-menu {
  background-color: #1e293b;
  color: #fff;
  display: flex;
  flex-direction: column;
  box-shadow: 2px 0 8px 0 rgba(29,35,41,.05);
  transition: width 0.3s ease;
  z-index: 10;
}

.brand {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  background-color: #0f172a;
  color: #ffffff;
}

.brand-text {
  font-weight: 800;
  font-size: 20px;
  letter-spacing: 1.5px;
}

.el-menu-vertical {
  border-right: none;
  background-color: transparent !important;
  flex-grow: 1;
}

.el-menu-vertical :deep(.el-menu-item) {
  color: #94a3b8 !important;
}

.el-menu-vertical :deep(.el-menu-item:hover) {
  background-color: #334155 !important;
  color: #fff !important;
}

.el-menu-vertical :deep(.el-menu-item.is-active) {
  background-color: #4f46e5 !important;
  color: #ffffff !important;
  font-weight: 600;
}

.layout-header {
  height: 60px;
  background-color: #ffffff;
  border-bottom: 1px solid #e2e8f0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  box-shadow: 0 1px 4px rgba(0,21,41,.08);
  z-index: 5;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.collapse-btn {
  color: #475569;
}

.page-title {
  color: #1e293b;
  font-weight: 700;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 24px;
}

.notification-trigger {
  cursor: pointer;
  color: #475569;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  transition: background 0.3s;
}

.notification-trigger:hover {
  background: #f1f5f9;
}

.notification-dropdown {
  width: 440px;
  max-height: 540px;
  overflow-y: auto;
  padding: 0 !important;
}

.notification-panel-header {
  padding: 14px 16px 10px;
  border-bottom: 1px solid #e2e8f0;
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  background: #ffffff;
  position: sticky;
  top: 0;
  z-index: 2;
}

.notification-panel-header h4 {
  margin: 0;
  color: #0f172a;
  font-size: 15px;
  font-weight: 800;
}

.notification-panel-header p {
  margin: 3px 0 0;
  font-size: 12px;
  color: #64748b;
}

.empty-notifications {
  padding: 28px 20px;
  text-align: center;
  color: #94a3b8;
  font-size: 14px;
}

.notification-list {
  padding: 8px;
}

.notification-section {
  margin-bottom: 8px;
}

.notification-section-title {
  padding: 8px 6px 6px;
  font-size: 11px;
  font-weight: 800;
  color: #64748b;
  text-transform: uppercase;
  letter-spacing: 0.04em;
}

.notification-section-title.danger {
  color: #dc2626;
}

.notification-section-title.warning {
  color: #d97706;
}

.notification-item {
  position: relative;
  padding: 10px 12px !important;
  margin-bottom: 6px;
  border-radius: 12px;
  border-bottom: none !important;
  white-space: normal;
  display: flex !important;
  align-items: flex-start;
  gap: 10px;
  transition: background-color 0.15s ease, transform 0.15s ease;
}

.notification-item:hover {
  background-color: #f8fafc !important;
}

.notification-item.unread {
  background-color: #eff6ff !important;
}

.notification-item.unread:hover {
  background-color: #dbeafe !important;
}

.notification-status-icon {
  width: 30px;
  height: 30px;
  border-radius: 999px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 12px;
  font-weight: 800;
  margin-top: 2px;
}

.notification-status-icon.danger {
  color: #dc2626;
  background-color: #fee2e2;
}

.notification-status-icon.warning {
  color: #d97706;
  background-color: #fef3c7;
}

.notification-status-icon.info {
  color: #2563eb;
  background-color: #dbeafe;
}

.notification-content {
  min-width: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.notification-main-line {
  color: #0f172a;
  font-size: 13px;
  font-weight: 800;
  line-height: 1.35;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  padding-right: 14px;
}

.notification-meta-line {
  color: #64748b;
  font-size: 12px;
  line-height: 1.35;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notification-deadline-line {
  display: flex;
  align-items: center;
  gap: 4px;
  color: #475569;
  font-size: 11.5px;
  line-height: 1.35;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.deadline-label {
  color: #64748b;
  font-weight: 700;
}

.notification-time-line {
  color: #94a3b8;
  font-size: 11px;
}

.unread-dot {
  position: absolute;
  top: 12px;
  right: 10px;
  width: 8px;
  height: 8px;
  border-radius: 999px;
  background-color: #2563eb;
}

.dropdown-footer {
  padding: 8px;
  text-align: center;
  border-top: 1px solid #e2e8f0;
  background-color: #ffffff;
  position: sticky;
  bottom: 0;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 8px;
  transition: background 0.3s;
}

.user-trigger:hover {
  background: #f1f5f9;
}

.username-display {
  font-weight: 500;
  color: #334155;
  font-size: 14px;
}

.user-avatar {
  background-color: #4f46e5;
  color: #ffffff;
  font-weight: bold;
}

.user-info-section {
  padding: 12px 16px;
  border-bottom: 1px solid #e2e8f0;
}

.user-info-name {
  font-weight: 700;
  color: #1e293b;
  margin: 0 0 4px 0;
}

.user-info-role {
  font-size: 12px;
  color: #4f46e5;
  font-weight: 600;
  margin: 0 0 4px 0;
}

.user-info-dept {
  font-size: 12px;
  color: #64748b;
  margin: 0;
}

.layout-main {
  background-color: #f8fafc;
  padding: 24px;
  overflow-y: auto;
}

/* Page Transition */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>