<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from '@/api'

const router = useRouter()
const loading = ref(false)

const form = reactive({
  username: '',
  email: '',
  password: '',
  confirm: ''
})

async function submit() {
  if (!form.username || !form.email || !form.password) {
    ElMessage.warning('请完整填写注册信息')
    return
  }
  if (form.password !== form.confirm) {
    ElMessage.warning('两次输入的密码不一致')
    return
  }
  loading.value = true
  try {
    await authApi.register(form.username, form.password, form.email)
    ElMessage.success('注册成功，请登录')
    router.push({ name: 'login' })
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="auth-brand">
        <span class="mark">纸</span>
        <div>
          <b>ScriptWander</b>
          <p>纸间行迹 · 注册书友账号</p>
        </div>
      </div>
      <el-form label-position="top">
        <el-form-item label="用户名（4~20 位）">
          <el-input v-model="form.username" size="large" maxlength="20" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" size="large" />
        </el-form-item>
        <el-form-item label="密码（6~32 位）">
          <el-input v-model="form.password" type="password" size="large" show-password />
        </el-form-item>
        <el-form-item label="确认密码">
          <el-input v-model="form.confirm" type="password" size="large" show-password @keyup.enter="submit" />
        </el-form-item>
      </el-form>
      <el-button type="primary" size="large" style="width: 100%" :loading="loading" @click="submit">
        注册
      </el-button>
      <div class="auth-foot">
        <span class="sw-muted">已有账号？</span>
        <router-link :to="{ name: 'login' }" class="link">去登录</router-link>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: radial-gradient(circle at 30% 20%, #eef3ea, #f7f2e7 60%);
}

.auth-card {
  width: 420px;
  background: var(--sw-card);
  border: 1px solid var(--sw-border);
  border-radius: 18px;
  padding: 32px;
  box-shadow: 0 20px 50px rgba(47, 43, 38, 0.08);
}

.auth-brand {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 22px;
}

.mark {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: var(--sw-green);
  color: #f7f2e7;
  font-size: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.auth-brand b {
  font-size: 17px;
}

.auth-brand p {
  margin: 2px 0 0;
  font-size: 12px;
  color: var(--sw-ink-light);
}

.auth-foot {
  margin-top: 14px;
  display: flex;
  gap: 8px;
  font-size: 13px;
}

.link {
  color: var(--sw-green);
}
</style>
