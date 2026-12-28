<script setup lang="ts">
/**
 * 打卡点赞按钮（A 档：点赞对象为打卡）
 *
 * - 未登录：提示后跳登录页（不发起请求，避免 401 清会话）
 * - 自己的打卡同样可以点赞 / 取消点赞
 * - 后端为幂等 set 语义，直接用返回值覆盖本地状态，无需本地取反
 */
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Heart, Loader2 } from 'lucide-vue-next'
import { likeCheckin, unlikeCheckin } from '@/api/interactions'
import { showToast } from '@/composables/useToast'
import { useAuthStore } from '@/stores/auth'

const props = withDefaults(
  defineProps<{
    checkinId: number
    likeCount?: number
    liked?: boolean
    /** 禁用点赞（仅用于非「本人打卡」的禁用场景） */
    disabled?: boolean
  }>(),
  { likeCount: 0, liked: false, disabled: false },
)

const emit = defineEmits<{ change: [payload: { liked: boolean; likeCount: number }] }>()

const auth = useAuthStore()
const router = useRouter()

const pending = ref(false)
const liked = ref(props.liked)
const count = ref(props.likeCount)

// 列表刷新 / 记录切换后同步外部状态，避免按钮停留在旧状态
watch(
  () => props.liked,
  (value) => {
    liked.value = value
  },
)
watch(
  () => props.likeCount,
  (value) => {
    count.value = value
  },
)

async function toggle() {
  if (props.disabled) {
    return
  }
  if (!auth.isLoggedIn) {
    showToast('登录后才能点赞', 'info')
    void router.push({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
    return
  }
  if (pending.value) return

  pending.value = true
  const desired = !liked.value
  try {
    const state = desired ? await likeCheckin(props.checkinId) : await unlikeCheckin(props.checkinId)
    liked.value = state.liked
    count.value = state.likeCount
    emit('change', { liked: state.liked, likeCount: state.likeCount })
  } catch (error) {
    showToast(error instanceof Error ? error.message : '操作失败，请重试', 'error')
  } finally {
    pending.value = false
  }
}
</script>

<template>
  <button
    class="flex items-center gap-1 border-none bg-transparent p-0 text-[12px] transition-colors"
    :class="
      disabled
        ? 'cursor-not-allowed text-[#B9B3A7]'
        : ['cursor-pointer disabled:cursor-not-allowed', liked ? 'text-[#B0472F]' : 'text-[#9AA29C] hover:text-[#B0472F]']
    "
    :disabled="pending || disabled"
    :title="disabled ? '当前不可点赞' : liked ? '取消点赞' : '点赞'"
    @click.stop.prevent="toggle"
  >
    <Loader2 v-if="pending" class="h-3.5 w-3.5 animate-spin" />
    <Heart v-else class="h-3.5 w-3.5" :fill="liked && !disabled ? 'currentColor' : 'none'" />
    {{ count > 0 ? count : '点赞' }}
  </button>
</template>
