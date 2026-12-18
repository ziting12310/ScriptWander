<script setup lang="ts">
/**
 * 路线收藏按钮（A 档：收藏对象为已发布路线）
 *
 * - 未登录：提示后跳登录页
 * - 后端幂等 set 语义，返回值覆盖本地状态
 * - 两种外观：ghost（卡片角落，轻量）/ solid（详情页主操作）
 */
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { Bookmark, Loader2 } from 'lucide-vue-next'
import { favoriteRoute, unfavoriteRoute } from '@/api/interactions'
import { showToast } from '@/composables/useToast'
import { useAuthStore } from '@/stores/auth'

const props = withDefaults(
  defineProps<{
    routeId: number
    favoriteCount?: number
    favorited?: boolean
    variant?: 'ghost' | 'solid'
  }>(),
  { favoriteCount: 0, favorited: false, variant: 'ghost' },
)

const emit = defineEmits<{ change: [payload: { favorited: boolean; favoriteCount: number }] }>()

const auth = useAuthStore()
const router = useRouter()

const pending = ref(false)
const favorited = ref(props.favorited)
const count = ref(props.favoriteCount)

async function toggle() {
  if (!auth.isLoggedIn) {
    showToast('登录后才能收藏路线', 'info')
    void router.push({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
    return
  }
  if (pending.value) return

  pending.value = true
  const desired = !favorited.value
  try {
    const state = desired ? await favoriteRoute(props.routeId) : await unfavoriteRoute(props.routeId)
    favorited.value = state.favorited
    count.value = state.favoriteCount
    emit('change', { favorited: state.favorited, favoriteCount: state.favoriteCount })
  } catch (error) {
    showToast(error instanceof Error ? error.message : '操作失败，请重试', 'error')
  } finally {
    pending.value = false
  }
}
</script>

<template>
  <button
    v-if="variant === 'ghost'"
    class="flex cursor-pointer items-center gap-1 border-none bg-transparent p-0 text-[12px] transition-colors"
    :class="favorited ? 'text-[#B0472F]' : 'text-[#9AA29C] hover:text-[#B0472F]'"
    :disabled="pending"
    @click.stop.prevent="toggle"
  >
    <Loader2 v-if="pending" class="h-3.5 w-3.5 animate-spin" />
    <Bookmark v-else class="h-3.5 w-3.5" :fill="favorited ? 'currentColor' : 'none'" />
    {{ favorited ? '已收藏' : '收藏' }}
    <span v-if="count > 0">· {{ count }}</span>
  </button>

  <button
    v-else
    class="flex cursor-pointer items-center gap-2 rounded-full border px-5 py-2 text-[13px] transition-colors"
    :class="
      favorited
        ? 'border-[#B0472F] bg-[#B0472F]/8 text-[#B0472F]'
        : 'border-[#D9D0BE] bg-transparent text-[#3B342C] hover:border-[#B0472F] hover:text-[#B0472F]'
    "
    :disabled="pending"
    @click.stop.prevent="toggle"
  >
    <Loader2 v-if="pending" class="h-4 w-4 animate-spin" />
    <Bookmark v-else class="h-4 w-4" :fill="favorited ? 'currentColor' : 'none'" />
    {{ favorited ? '已收藏' : '收藏路线' }}
    <span v-if="count > 0" class="text-[12px] opacity-70">{{ count }}</span>
  </button>
</template>
