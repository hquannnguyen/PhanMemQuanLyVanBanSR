<template>
  <div class="login-container">
    <div class="login-box">
      <div class="logo-area">
        <el-icon :size="48" class="logo-icon"><DocumentChecked /></el-icon>
        <h2>DSEMS</h2>
        <p>Hệ thống Quản lý & Cảnh báo Văn bản hết hạn</p>
      </div>

      <el-card class="login-card">
        <el-form
          ref="loginFormRef"
          :model="loginForm"
          :rules="rules"
          label-position="top"
          @keyup.enter="handleLogin"
        >
          <el-form-item label="Tên đăng nhập" prop="username">
            <el-input
              v-model="loginForm.username"
              placeholder="Nhập tên đăng nhập"
              prefix-icon="User"
              clearable
            />
          </el-form-item>

          <el-form-item label="Mật khẩu" prop="password">
            <el-input
              v-model="loginForm.password"
              type="password"
              placeholder="Nhập mật khẩu"
              prefix-icon="Lock"
              show-password
              clearable
            />
          </el-form-item>

          <el-form-item>
            <el-button
              type="primary"
              :loading="loading"
              class="login-btn"
              @click="handleLogin"
            >
              Đăng Nhập
            </el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <div class="footer-note">
        <span>© 2026 DSEMS. Bảo mật & Tiêu chuẩn hoá.</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'

const router = useRouter()
const authStore = useAuthStore()

const loginFormRef = ref<FormInstance>()
const loading = ref(false)

const loginForm = reactive({
  username: '',
  password: '',
})

const rules = reactive<FormRules>({
  username: [
    { required: true, message: 'Vui lòng nhập tên đăng nhập', trigger: 'blur' },
    { min: 3, message: 'Tên đăng nhập phải chứa ít nhất 3 ký tự', trigger: 'blur' }
  ],
  password: [
    { required: true, message: 'Vui lòng nhập mật khẩu', trigger: 'blur' },
    { min: 6, message: 'Mật khẩu phải chứa ít nhất 6 ký tự', trigger: 'blur' }
  ],
})

const handleLogin = async () => {
  if (!loginFormRef.value) return
  
  await loginFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const success = await authStore.login(loginForm.username, loginForm.password)
        if (success) {
          ElMessage.success('Đăng nhập thành công')
          router.push('/dashboard')
        }
      } catch (err: any) {
        console.error(err)
        const errMsg = err.response?.data?.message || 'Tài khoản hoặc mật khẩu không chính xác'
        ElMessage.error(errMsg)
      } finally {
        loading.value = false
      }
    }
  })
}
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: radial-gradient(circle at 50% 50%, #ffffff 0%, #e2e8f0 100%);
  padding: 20px;
}

.login-box {
  width: 100%;
  max-width: 420px;
}

.logo-area {
  text-align: center;
  margin-bottom: 24px;
}

.logo-icon {
  color: #4f46e5;
  margin-bottom: 8px;
  filter: drop-shadow(0 4px 6px rgba(79, 70, 229, 0.15));
}

.logo-area h2 {
  font-size: 28px;
  font-weight: 800;
  color: #1e293b;
  letter-spacing: 1px;
}

.logo-area p {
  font-size: 14px;
  color: #64748b;
  margin-top: 4px;
}

.login-card {
  padding: 8px 16px;
  box-shadow: 0 20px 25px -5px rgb(0 0 0 / 0.1), 0 8px 10px -6px rgb(0 0 0 / 0.1) !important;
}

.login-btn {
  width: 100%;
  height: 42px;
  font-size: 15px;
  background-color: #4f46e5 !important;
  border-color: #4f46e5 !important;
  margin-top: 10px;
}

.login-btn:hover {
  background-color: #4338ca !important;
  border-color: #4338ca !important;
}

.footer-note {
  text-align: center;
  margin-top: 24px;
  font-size: 12px;
  color: #94a3b8;
}
</style>
