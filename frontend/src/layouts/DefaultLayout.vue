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
          <el-dropdown trigger="click" @visible-change="handleNotificationVisible">
            <div class="notification-trigger">
              <el-badge :value="unreadCount" :max="99" :hidden="unreadCount === 0" class="badge-item">
                <el-icon :size="20"><Bell /></el-icon>
              </el-badge>
            </div>
            <template #dropdown>
              <el-dropdown-menu class="notification-dropdown">
                <div class="dropdown-header">
                  <h4>Thông báo ({{ unreadCount }})</h4>
                </div>
                <div v-if="notifications.length === 0" class="empty-notifications">
                  Không có thông báo mới
                </div>
                <el-dropdown-item
                  v-for="item in notifications"
                  :key="item.id"
                  :class="{ 'unread': !item.isRead }"
                  @click="handleNotificationClick(item)"
                  class="notification-item"
                >
                  <div class="notification-item-content-wrapper" style="display: flex; justify-content: space-between; align-items: center; width: 100%; gap: 10px;">
                    <div class="notification-content" style="flex-grow: 1;">
                      <p class="notification-msg">{{ item.message }}</p>
                      <span class="notification-time">{{ formatTime(item.sentAt) }}</span>
                    </div>
                  </div>
                </el-dropdown-item>
                <div class="dropdown-footer" style="padding: 8px; text-align: center; border-top: 1px solid #e2e8f0;">
                  <el-button link size="small" style="width: 100%" @click="router.push('/notifications')">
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

const formatTime = (time: string) => {
  return dayjs(time).format('DD/MM/YYYY HH:mm')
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

const handleNotificationClick = async (item: any) => {
  if (!item.isRead) {
    try {
      await axios.patch(`/api/v1/notifications/${item.id}/read`)
      item.isRead = true
      fetchNotifications()
    } catch (err) {
      console.error(err)
    }
  }
  router.push(`/documents/${item.documentId}`)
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
  width: 320px;
  max-height: 400px;
  overflow-y: auto;
}

.dropdown-header {
  padding: 12px 16px;
  border-bottom: 1px solid #e2e8f0;
}

.dropdown-header h4 {
  margin: 0;
  color: #1e293b;
}

.empty-notifications {
  padding: 24px;
  text-align: center;
  color: #94a3b8;
  font-size: 14px;
}

.notification-item {
  padding: 12px 16px !important;
  border-bottom: 1px solid #f1f5f9;
  white-space: normal;
}

.notification-item.unread {
  background-color: #f8fafc;
}

.notification-content {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.notification-msg {
  font-size: 13px;
  color: #334155;
  line-height: 1.4;
  margin: 0;
}

.notification-time {
  font-size: 11px;
  color: #94a3b8;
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
