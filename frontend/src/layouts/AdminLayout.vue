<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const menus = [
  { name: 'admin-overview', label: '概览' },
  { name: 'admin-works', label: '作品管理' },
  { name: 'admin-review', label: '审核中心' },
  { name: 'admin-locations', label: '点位管理' },
  { name: 'admin-routes', label: '路线管理' },
  { name: 'admin-users', label: '用户管理' }
]

const activeMenu = computed(() => route.name as string)
</script>

<template>
  <div class="admin-shell">
    <aside class="admin-aside">
      <div class="brand">纸间行迹 · 管理端</div>
      <el-menu :default-active="activeMenu" background-color="#26332b" text-color="#e9e4d8" active-text-color="#c9dcc9" router>
        <el-menu-item v-for="item in menus" :key="item.name" :index="item.name" :route="{ name: item.name }">
          {{ item.label }}
        </el-menu-item>
      </el-menu>
      <div class="aside-footer">
        <div class="sw-muted" style="color: #a8b6a9">{{ userStore.profile?.username }}</div>
        <el-button text style="color: #c9dcc9; padding-left: 0" @click="router.push({ name: 'home' })">
          返回前台
        </el-button>
      </div>
    </aside>
    <main class="admin-main">
      <router-view />
    </main>
  </div>
</template>

<style scoped>
.admin-aside {
  display: flex;
  flex-direction: column;
}

.admin-aside :deep(.el-menu) {
  border-right: none;
  flex: 1;
}

.aside-footer {
  border-top: 1px solid rgba(233, 228, 216, 0.16);
  padding-top: 12px;
}
</style>
