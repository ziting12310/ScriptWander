<script setup lang="ts">
/**
 * PointDetailDialog · 点位详情弹窗（P-02b）
 *
 * 来源：由地图浮卡「查看详情」打开，不离开地图上下文。
 * 业务约束（PRD / ui-ux-design）：
 *  - 打卡入口仅「点位已上线 + 已登录」展示；游客点击走登录引导；
 *  - 打卡记录按时间倒序展示，与个人中心数据同源；
 *  - 关闭后回到地图并保留视野与浮卡位置。
 */
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { Camera, ChevronDown, Crosshair, MapPin, X } from 'lucide-vue-next'
import { mockCheckins } from '@/data/checkins'
import type { LocationPoint } from '@/types'

const props = defineProps<{
  open: boolean
  point: LocationPoint | null
  /** 是否已登录（游客隐藏打卡入口） */
  logged: boolean
}>()

const emit = defineEmits<{
  (e: 'close'): void
  (e: 'checkin'): void
  (e: 'require-login'): void
  (e: 'locate', point: LocationPoint): void
  (e: 'work', id: number): void
  (e: 'filter-tag', tag: string): void
}>()

const panelRef = ref<HTMLElement | null>(null)
const closeRef = ref<HTMLButtonElement | null>(null)
const copied = ref(false)
const visibleCount = ref(3)
const loadingMore = ref(false)
let previousOverflow = ''
let previousFocus: HTMLElement | null = null

const online = computed(() => props.point?.status === 1)
const records = computed(() => (props.point ? mockCheckins(props.point) : []))
const shownRecords = computed(() => records.value.slice(0, visibleCount.value))
const hasMore = computed(() => visibleCount.value < records.value.length)
const canCheckin = computed(() => props.logged && online.value)

/** 打开 / 关闭：锁滚动、移焦点、Esc 与焦点循环 */
watch(
  () => props.open,
  async (open) => {
    if (open) {
      previousFocus = document.activeElement as HTMLElement | null
      previousOverflow = document.body.style.overflow
      document.body.style.overflow = 'hidden'
      visibleCount.value = 3
      copied.value = false
      window.addEventListener('keydown', onKeydown)
      await nextTick()
      closeRef.value?.focus()
    } else {
      document.body.style.overflow = previousOverflow
      window.removeEventListener('keydown', onKeydown)
      previousFocus?.focus?.()
      previousFocus = null
    }
  },
)

onBeforeUnmount(() => {
  document.body.style.overflow = previousOverflow
  window.removeEventListener('keydown', onKeydown)
})

function onKeydown(e: KeyboardEvent) {
  if (e.key === 'Escape') {
    e.preventDefault()
    emit('close')
    return
  }
  // Tab 焦点限制在弹窗内
  if (e.key !== 'Tab' || !panelRef.value) return
  const nodes = panelRef.value.querySelectorAll<HTMLElement>(
    'button:not([disabled]), [href], input, [tabindex]:not([tabindex="-1"])',
  )
  if (!nodes.length) return
  const first = nodes[0]
  const last = nodes[nodes.length - 1]
  if (e.shiftKey && document.activeElement === first) {
    e.preventDefault()
    last.focus()
  } else if (!e.shiftKey && document.activeElement === last) {
    e.preventDefault()
    first.focus()
  }
}

function onMaskClick(e: MouseEvent) {
  if (e.target === e.currentTarget) emit('close')
}

function doCheckin() {
  if (!props.logged) {
    emit('require-login')
    return
  }
  emit('checkin')
}

function loadMore() {
  if (loadingMore.value) return
  loadingMore.value = true
  window.setTimeout(() => {
    visibleCount.value += 3
    loadingMore.value = false
  }, 280)
}

async function copyCoords() {
  if (!props.point) return
  const text = `${props.point.latitude}, ${props.point.longitude}`
  try {
    await navigator.clipboard.writeText(text)
  } catch {
    // 剪贴板不可用时静默失败，坐标仍可手动选中
  }
  copied.value = true
  window.setTimeout(() => (copied.value = false), 1600)
}
</script>

<template>
  <Transition name="dialog">
    <div
      v-if="open && point"
      class="fixed inset-0 z-[8] flex items-center justify-center bg-[#2C2620]/45 p-4 backdrop-blur-[2px]"
      role="presentation"
      @click="onMaskClick"
    >
      <section
        ref="panelRef"
        role="dialog"
        aria-modal="true"
        :aria-label="`${point.name} 点位详情`"
        class="flex max-h-[86vh] w-[880px] max-w-full flex-col overflow-hidden rounded-[8px] border border-[#D9D0BE] bg-[#FDFBF5] shadow-[0_18px_48px_rgba(35,43,43,0.28)]"
        @click.stop
      >
        <!-- 头部：名称 + 状态 + 关闭 -->
        <header class="relative shrink-0 border-b border-dashed border-[#D9D0BE] px-6 pb-3 pt-5 max-md:px-4">
          <div class="flex flex-wrap items-center gap-2 pr-10">
            <h2 class="font-display text-[24px] leading-tight font-semibold text-[#2C2620]">{{ point.name }}</h2>
            <span
              v-if="point.sourceType === 2"
              class="rounded-[2px] bg-[#B0472F]/10 px-1.5 py-0.5 text-[11px] text-[#B0472F]"
            >
              官方点位
            </span>
            <span
              v-else
              class="rounded-[2px] bg-[#3C4F4E]/10 px-1.5 py-0.5 text-[11px] text-[#3C4F4E]"
            >
              书友投稿
            </span>
            <span v-if="!online" class="rounded-[2px] bg-[#9AA29C]/15 px-1.5 py-0.5 text-[11px] text-[#7C746A]">
              暂未上线
            </span>
          </div>
          <div class="mt-2 flex flex-wrap items-center gap-1.5">
            <span class="tag">{{ point.dynasty }}</span>
            <span class="tag">{{ point.genre }}</span>
            <button
              v-for="t in point.tags"
              :key="t"
              class="tag transition-colors hover:border-[#3C4F4E] hover:text-[#2C2620]"
              @click="emit('filter-tag', t)"
            >
              {{ t }}
            </button>
          </div>
          <button
            ref="closeRef"
            aria-label="关闭点位详情"
            class="absolute right-4 top-4 flex h-8 w-8 items-center justify-center rounded-full text-[#9AA29C] transition-colors hover:bg-[#EFE9DC] hover:text-[#2C2620]"
            @click="emit('close')"
          >
            <X class="h-4 w-4" />
          </button>
        </header>

        <!-- 主体：左内容 / 右侧栏 -->
        <div class="flex min-h-0 flex-1 flex-col overflow-y-auto md:flex-row">
          <!-- 左：简介 / 文脉 / 关联作品 / 打卡记录 -->
          <div class="flex-1 px-6 py-4 max-md:px-4">
            <h3 class="section-title">地域简介</h3>
            <p class="mt-1.5 text-[14px] leading-[26px] text-[#3B342C]">
              {{ point.reason }}
            </p>

            <h3 class="section-title">关联名篇 / 作品</h3>
            <div class="mt-1.5 flex flex-wrap gap-2">
              <button
                v-for="w in point.works"
                :key="w.id"
                class="rounded-[2px] border border-[#3C4F4E]/40 px-2.5 py-1 text-[13px] text-[#3C4F4E] transition-colors hover:bg-[#3C4F4E] hover:text-[#F8F4EC]"
                @click="emit('work', w.id)"
              >
                《{{ w.title }}》
              </button>
            </div>

            <h3 class="section-title flex items-center justify-between">
              <span>打卡记录</span>
              <span class="text-[11px] font-normal text-[#9AA29C]">共 {{ records.length }} 条 · 时间倒序</span>
            </h3>

            <ul class="mt-2 space-y-3">
              <li v-for="r in shownRecords" :key="r.id" class="flex gap-3">
                <div class="mt-1 flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-[#3C4F4E] text-[11px] text-[#F8F4EC]">
                  {{ r.username.slice(0, 1) }}
                </div>
                <div class="min-w-0 flex-1 border-b border-dashed border-[#E8E0CF] pb-2.5">
                  <div class="flex items-baseline justify-between gap-2">
                    <span class="text-[13px] font-medium text-[#2C2620]">{{ r.username }}</span>
                    <time class="shrink-0 text-[11px] text-[#9AA29C]">{{ r.time }}</time>
                  </div>
                  <p class="mt-1 text-[13px] leading-[22px] text-[#3B342C]">{{ r.content }}</p>
                  <div class="mt-1.5 flex gap-1.5">
                    <div
                      v-for="i in r.imageCount"
                      :key="i"
                      class="flex h-12 w-12 items-center justify-center rounded-[4px] border border-[#E8E0CF] bg-gradient-to-br from-[#F4EFE4] to-[#E8E0CF] text-[#B9AE9B]"
                      aria-label="打卡现场图"
                    >
                      <Camera class="h-4 w-4" />
                    </div>
                  </div>
                </div>
              </li>
            </ul>

            <button
              v-if="hasMore"
              class="mt-2 flex w-full items-center justify-center gap-1 rounded-[4px] border border-[#D9D0BE] py-1.5 text-[12px] text-[#5A625F] transition-colors hover:bg-[#EFE9DC] disabled:opacity-60"
              :disabled="loadingMore"
              @click="loadMore"
            >
              <ChevronDown class="h-3.5 w-3.5" />
              {{ loadingMore ? '加载中…' : '加载更多打卡' }}
            </button>
            <p v-if="!records.length" class="mt-2 text-[12px] text-[#9AA29C]">还没有书友在此打卡，来做第一个吧。</p>
          </div>

          <!-- 右：坐标 / 统计 / 操作 -->
          <aside class="w-full shrink-0 border-t border-dashed border-[#D9D0BE] bg-[#F8F4EC]/70 px-6 py-4 md:w-[248px] md:border-l md:border-t-0 max-md:px-4">
            <h3 class="section-title">地点坐标</h3>
            <p class="mt-1 font-mono text-[12px] leading-5 text-[#5A625F]">
              {{ point.latitude.toFixed(4) }}, {{ point.longitude.toFixed(4) }}
            </p>
            <button class="mt-1 text-[12px] text-[#3C4F4E] underline-offset-2 hover:underline" @click="copyCoords">
              {{ copied ? '已复制坐标' : '复制坐标' }}
            </button>

            <h3 class="section-title">打卡数据</h3>
            <p class="mt-1 text-[13px] text-[#5A625F]">
              累计 <b class="text-[#B0472F]">{{ point.checkinCount }}</b> 人次到访
            </p>

            <div class="mt-5 space-y-2">
              <button
                class="flex w-full items-center justify-center gap-1.5 rounded-full bg-[#2C2620] px-4 py-2.5 text-[13px] text-[#F8F4EC] transition-all hover:bg-[#443C32] active:scale-95"
                @click="emit('locate', point)"
              >
                <Crosshair class="h-3.5 w-3.5" />
                在地图中查看
              </button>
              <button
                v-if="canCheckin"
                class="flex w-full items-center justify-center gap-1.5 rounded-full bg-[#B0472F] px-4 py-2.5 text-[13px] text-[#F8F4EC] transition-all hover:bg-[#9A3C27] active:scale-95"
                @click="doCheckin"
              >
                <MapPin class="h-3.5 w-3.5" />
                去打卡
              </button>
              <button
                v-else-if="!online"
                disabled
                class="w-full cursor-not-allowed rounded-full border border-[#D9D0BE] px-4 py-2.5 text-[13px] text-[#9AA29C]"
              >
                该点位暂未上线
              </button>
              <button
                v-else
                class="w-full rounded-full border border-[#B0472F]/50 px-4 py-2.5 text-[13px] text-[#B0472F] transition-all hover:bg-[#B0472F]/8 active:scale-95"
                @click="doCheckin"
              >
                登录后打卡
              </button>
            </div>
            <p class="mt-2 text-[11px] leading-4 text-[#9AA29C]">打卡需上传至少 1 张现场图片，记录将展示在本点位详情页。</p>
          </aside>
        </div>
      </section>
    </div>
  </Transition>
</template>

<style scoped>
.section-title {
  @apply mt-4 text-[12px] font-medium tracking-[0.04em] text-[#7C746A];
}
.tag {
  @apply rounded-[2px] border border-transparent bg-[#EFE9DC] px-2 py-0.5 text-[11px] text-[#5A625F];
}
.dialog-enter-active,
.dialog-leave-active {
  transition: opacity 0.22s ease;
}
.dialog-enter-active section,
.dialog-leave-active section {
  transition: transform 0.22s ease, opacity 0.22s ease;
}
.dialog-enter-from,
.dialog-leave-to {
  opacity: 0;
}
.dialog-enter-from section,
.dialog-leave-to section {
  transform: translateY(8px) scale(0.985);
  opacity: 0;
}
</style>
