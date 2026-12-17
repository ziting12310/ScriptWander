<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const form = reactive({ username: '', password: '' })
const loading = ref(false)

async function submit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入用户名与密码')
    return
  }
  loading.value = true
  try {
    await userStore.login(form.username, form.password)
    ElMessage.success('登录成功')
    const redirect = (route.query.redirect as string) || '/'
    router.replace(redirect)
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
          <p>纸间行迹 · 登录</p>
        </div>
      </div>
      <el-form label-position="top" @submit.prevent>
        <el-form-item label="用户名">
          <el-input v-model="form.username" size="large" placeholder="请输入用户名" @keyup.enter="submit" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input
            v-model="form.password"
            type="password"
            size="large"
            show-password
            placeholder="请输入密码"
            @keyup.enter="submit"
          />
        </el-form-item>
      </el-form>
      <el-button type="primary" size="large" style="width: 100%" :loading="loading" @click="submit">
        登录
      </el-button>
      <div class="auth-foot">
        <span class="sw-muted">还没有账号？</span>
        <router-link :to="{ name: 'register' }" class="link">立即注册</router-link>
        <router-link :to="{ name: 'home' }" class="link back">返回首页</router-link>
      </div>
      <el-alert
        type="info"
        :closable="false"
        title="演示账号：admin / 123456（管理员）、reader / 123456（书友）"
      />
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
  width: 400px;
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
  margin-bottom: 24px;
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
  letter-spacing: 1px;
}

.auth-brand p {
  margin: 2px 0 0;
  font-size: 12px;
  color: var(--sw-ink-light);
  letter-spacing: 1px;
}

.auth-foot {
  display: flex;
  gap: 8px;
  align-items: center;
  margin: 14px 0;
  font-size: 13px;
}

.link {
  color: var(--sw-green);
}

.back {
  margin-left: auto;
}
</style>
