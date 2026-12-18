<script setup lang="ts">
/**
 * /profile 兼容入口：个人中心已并入书友主页，这里直接跳到自己的主页
 * （保留路由是为了底部 Tab「我的」与历史链接不失效，并转发 ?tab= 参数）
 */
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Loader2 } from 'lucide-vue-next'
import { useAuth } from '@/composables/useAuth'

const route = useRoute()
const router = useRouter()
const { user, restore } = useAuth()

onMounted(async () => {
  if (!user.value) await restore().catch(() => undefined)
  if (user.value) await router.replace({ path: `/users/${user.value.id}`, query: route.query })
  else await router.replace({ path: '/login', query: { redirect: route.fullPath } })
})
</script>

<template>
  <div class="flex min-h-svh items-center justify-center gap-2 bg-[#F8F4EC] text-sm text-[#7C746A]">
    <Loader2 class="h-4 w-4 animate-spin" />
    正在打开你的主页…
  </div>
</template>
