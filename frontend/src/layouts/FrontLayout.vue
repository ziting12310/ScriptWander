<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const navs = [
  { name: 'home', label: '首页' },
  { name: 'works', label: '作品' },
  { name: 'locations', label: '点位' },
  { name: 'routes', label: '打卡路线' },
  { name: 'submit', label: '投稿点位' }
]

const activeName = computed(() => route.name)

function logout() {
  userStore.logout()
  ElMessage.success('已退出登录')
  router.push({ name: 'home' })
}
</script>

<template>
  <div class="front-shell">
    <header class="front-header">
      <div class="sw-container header-inner">
        <router-link class="brand" :to="{ name: 'home' }">
          <span class="brand-mark">纸</span>
          <span>
            <b>ScriptWander</b>
            <em>纸间行迹</em>
          </span>
        </router-link>
        <nav class="nav">
          <router-link
            v-for="item in navs"
            :key="item.name"
            :to="{ name: item.name }"
            class="nav-link"
            :class="{ active: activeName === item.name }"
          >
            {{ item.label }}
          </router-link>
        </nav>
        <div class="actions">
          <template v-if="userStore.isLogin">
            <el-dropdown>
              <span class="user-chip">{{ userStore.profile?.username }}</span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="router.push({ name: 'profile' })">个人中心</el-dropdown-item>
                  <el-dropdown-item v-if="userStore.isAdmin" @click="router.push({ name: 'admin-overview' })">
                    管理后台
                  </el-dropdown-item>
                  <el-dropdown-item divided @click="logout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button text @click="router.push({ name: 'login' })">登录</el-button>
            <el-button type="primary" @click="router.push({ name: 'register' })">注册</el-button>
          </template>
        </div>
      </div>
    </header>

    <main class="front-main">
      <router-view />
    </main>

    <footer class="front-footer">
      <div class="sw-container">
        <span>ScriptWander｜纸间行迹 · 走进小说的现实坐标</span>
        <span class="sw-muted">课程设计项目 · 仅用于教学演示</span>
      </div>
    </footer>
  </div>
</template>

<style scoped>
.front-shell {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.front-header {
  position: sticky;
  top: 0;
  z-index: 20;
  background: rgba(247, 242, 231, 0.94);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid var(--sw-border);
}

.header-inner {
  display: flex;
  align-items: center;
  gap: 28px;
  height: 64px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
}

.brand-mark {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: var(--sw-green);
  color: #f7f2e7;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
}

.brand b {
  display: block;
  font-size: 15px;
  letter-spacing: 1px;
}

.brand em {
  font-style: normal;
  font-size: 12px;
  color: var(--sw-ink-light);
  letter-spacing: 2px;
}

.nav {
  display: flex;
  gap: 6px;
  flex: 1;
}

.nav-link {
  padding: 8px 14px;
  border-radius: 99px;
  font-size: 14px;
  color: var(--sw-ink-light);
  transition: all 0.18s ease;
}

.nav-link:hover {
  color: var(--sw-green);
  background: rgba(79, 111, 91, 0.08);
}

.nav-link.active {
  color: var(--sw-green);
  background: rgba(79, 111, 91, 0.12);
  font-weight: 600;
}

.actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-chip {
  cursor: pointer;
  padding: 6px 14px;
  border-radius: 99px;
  border: 1px solid var(--sw-border);
  font-size: 13px;
  color: var(--sw-ink);
  background: var(--sw-card);
}

.front-main {
  flex: 1;
  padding: 26px 0 60px;
}

.front-footer {
  border-top: 1px solid var(--sw-border);
  padding: 18px 0;
  font-size: 12px;
  color: var(--sw-ink-light);
}

.front-footer .sw-container {
  display: flex;
  justify-content: space-between;
}
</style>
