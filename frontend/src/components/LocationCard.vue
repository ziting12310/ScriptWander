<script setup lang="ts">
/**
 * LocationCard · 点位轻量浮卡（≤320px，不遮挡大面积地图）
 * 出现在标记右上方，空间不足自动翻转方向
 * 地图接口只返回精简字段，关联作品与投稿理由在浮卡打开时按 id 补拉详情
 */
import { computed } from 'vue'
import { X } from 'lucide-vue-next'
import type { LocationDetail, LocationMapPoint } from '@/types'

const props = defineProps<{
  point: LocationMapPoint
  detail: LocationDetail | null
  loadingDetail: boolean
  pos: { x: number; y: number }
  /** 登录用户才显示打卡入口（PRD C-01 / C-04） */
  logged: boolean
  /** 管理员不参与打卡（PRD 角色矩阵） */
  admin?: boolean
}>()

const emit = defineEmits<{
  (e: 'close'): void
  (e: 'detail'): void
  (e: 'checkin'): void
  (e: 'work', id: number): void
}>()

const style = computed(() => {
  const flipX = props.pos.x + 336 > window.innerWidth
  const flipY = props.pos.y < 300
  const tx = flipX ? 'calc(-100% - 14px)' : '14px'
  const ty = flipY ? '16px' : 'calc(-100% - 14px)'
  return { left: `${props.pos.x}px`, top: `${props.pos.y}px`, transform: `translate(${tx}, ${ty})` }
})

const works = computed(() => props.detail?.works ?? [])
</script>

<template>
  <article
    class="fixed z-[4] w-[320px] max-w-[calc(100vw-24px)] rounded-[6px] border border-[#D9D0BE] bg-[#FDFBF5]/95 shadow-[0_6px_20px_rgba(35,43,43,0.14)] backdrop-blur-[10px]"
    :style="style"
  >
    <!-- 右上折角装饰 -->
    <div
      class="pointer-events-none absolute right-0 top-0 h-5 w-5"
      style="background: linear-gradient(225deg, rgba(44, 38, 32, 0.12) 50%, transparent 50%)"
    ></div>
    <button
      class="absolute right-2 top-2 flex h-6 w-6 items-center justify-center rounded-full text-[#9AA29C] hover:bg-[#EFE9DC] hover:text-[#2C2620]"
      aria-label="关闭浮卡"
      @click="emit('close')"
    >
      <X class="h-3.5 w-3.5" />
    </button>

    <header class="border-b border-dashed border-[#D9D0BE] px-4 pb-2 pt-3">
      <div class="flex items-center gap-2">
        <h3 class="font-display text-[17px] font-semibold text-[#2C2620]">{{ point.name }}</h3>
        <span v-if="point.sourceType === 2" class="rounded-[2px] bg-[#B0472F]/10 px-1.5 py-0.5 text-[10px] text-[#B0472F]">官方</span>
      </div>
      <div v-if="point.tags.length" class="mt-1.5 flex flex-wrap gap-1">
        <span v-for="t in point.tags.slice(0, 3)" :key="t" class="chip">{{ t }}</span>
      </div>
    </header>

    <div class="px-4 py-2.5">
      <p class="text-[12px] leading-5 text-[#7C746A]">关联作品</p>
      <div v-if="works.length" class="mt-1 flex flex-wrap gap-1.5">
        <button
          v-for="w in works"
          :key="w.id"
          class="rounded-[2px] border border-[#3C4F4E]/40 px-2 py-0.5 text-[12px] text-[#3C4F4E] transition-colors hover:bg-[#3C4F4E] hover:text-[#F8F4EC]"
          @click="emit('work', w.id)"
        >
          《{{ w.title }}》
        </button>
      </div>
      <p v-else class="mt-1 text-[12px] text-[#9AA29C]">
        {{ loadingDetail ? '加载中…' : '暂无关联作品' }}
      </p>

      <p v-if="detail?.reason" class="mt-2 line-clamp-2 text-[13px] leading-[22px] text-[#3B342C]">
        {{ detail.reason }}
      </p>
      <p v-else-if="loadingDetail" class="mt-2 space-y-1.5">
        <span class="block h-3 w-full animate-pulse rounded bg-[#EFE9DC]"></span>
        <span class="block h-3 w-3/4 animate-pulse rounded bg-[#EFE9DC]"></span>
      </p>
    </div>

    <footer class="flex items-center justify-between border-t border-dashed border-[#D9D0BE] px-4 py-2.5">
      <span class="text-[12px] text-[#7C746A]">
        已打卡 <b class="text-[#B0472F]">{{ point.checkinCount }}</b> 人
      </span>
      <div class="flex items-center gap-2">
        <button
          class="rounded-full border border-[#3C4F4E] px-3 py-1.5 text-[12px] text-[#3C4F4E] transition-all hover:opacity-70 active:scale-95"
          @click="emit('detail')"
        >
          查看详情
        </button>
        <button
          v-if="logged && !admin"
          class="rounded-full bg-[#B0472F] px-3 py-1.5 text-[12px] text-[#F8F4EC] transition-all hover:bg-[#9A3C27] active:scale-95"
          @click="emit('checkin')"
        >
          去打卡
        </button>
        <span v-else-if="!logged" class="text-[11px] text-[#9AA29C]">登录后可打卡</span>
        <span v-else class="text-[11px] text-[#9AA29C]">管理员不参与打卡</span>
      </div>
    </footer>
  </article>
</template>

<style scoped>
.chip {
  @apply rounded-[2px] bg-[#EFE9DC] px-1.5 py-0.5 text-[11px] text-[#5A625F];
}
</style>
