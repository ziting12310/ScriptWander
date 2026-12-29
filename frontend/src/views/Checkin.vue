<script setup lang="ts">
/**
 * P-07 打卡页
 * 数据：GET /locations/{id}（点位摘要只读）+ GET /locations/{id}/checkin-eligibility
 * 提交：POST /locations/{id}/checkins（图片 1~5 张必填，感想 ≤500 字选填）
 * 约束：管理员不可打卡；提交失败保留已填内容；成功后回点位详情（新记录置顶）
 */
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { CheckCircle2, Info, Loader2, MapPin, ShieldAlert } from 'lucide-vue-next'
import PageLayout from '@/components/common/PageLayout.vue'
import EmptyState from '@/components/common/EmptyState.vue'
import ImageUploader from '@/components/common/ImageUploader.vue'
import MiniMap from '@/components/map/MiniMap.vue'
import { createCheckin, fetchCheckinEligibility, fetchLocationDetail } from '@/api/locations'
import { ApiError } from '@/api/http'
import { useAuth } from '@/composables/useAuth'
import { showToast } from '@/composables/useToast'
import type { CheckinEligibility, LocationDetail } from '@/types'

const CONTENT_MAX = 500

const route = useRoute()
const router = useRouter()
const { isAdmin } = useAuth()

const id = computed(() => Number(route.params.id))
/** 路线走访上下文：带 routeId 进入打卡时，返回详情保留上一站 / 下一站导航 */
const routeId = computed(() => {
  const value = Number(route.query.routeId)
  return Number.isFinite(value) && value > 0 ? value : null
})
const detailPath = computed(() => `/locations/${id.value}`)
const detailBackTo = computed(() =>
  routeId.value != null ? `${detailPath.value}?routeId=${routeId.value}` : detailPath.value,
)
const detailRoute = computed(() =>
  routeId.value != null
    ? { path: detailPath.value, query: { routeId: String(routeId.value) } }
    : detailPath.value,
)
const detail = ref<LocationDetail | null>(null)
const eligibility = ref<CheckinEligibility | null>(null)
const loading = ref(true)
const loadError = ref('')

const images = ref<string[]>([])
const content = ref('')
const submitting = ref(false)
const imagesError = ref('')

const works = computed(() => detail.value?.works ?? [])
const coords = computed(() =>
  detail.value ? `${detail.value.latitude.toFixed(4)}, ${detail.value.longitude.toFixed(4)}` : '',
)
const offline = computed(() => Boolean(eligibility.value && !eligibility.value.eligible))
const farAway = computed(
  () => Boolean(eligibility.value?.eligible && eligibility.value.distance != null && eligibility.value.distance > 100),
)
const canSubmit = computed(
  () => Boolean(detail.value) && !submitting.value && !isAdmin.value && !offline.value && images.value.length > 0,
)

async function load() {
  if (!Number.isFinite(id.value)) return
  loading.value = true
  loadError.value = ''
  try {
    detail.value = await fetchLocationDetail(id.value)
    try {
      eligibility.value = await fetchCheckinEligibility(id.value)
    } catch {
      // 定位校验为可选能力，失败时不影响打卡
      eligibility.value = null
    }
  } catch (error) {
    detail.value = null
    loadError.value = error instanceof ApiError ? error.message : '点位加载失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (submitting.value || !detail.value) return
  imagesError.value = ''
  if (!images.value.length) {
    imagesError.value = '请至少上传一张现场图片'
    showToast(imagesError.value, 'error')
    return
  }
  submitting.value = true
  try {
    await createCheckin(id.value, {
      content: content.value.trim() || undefined,
      images: images.value,
    })
    showToast('打卡成功，正在回到点位详情', 'success')
    await router.replace(detailRoute.value)
  } catch (error) {
    // 失败不清空表单：图片与感想原样保留，用户可直接重试
    showToast(error instanceof Error ? error.message : '打卡失败，请稍后重试', 'error')
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <PageLayout :back-to="detailBackTo" show-tabbar>
    <div v-if="loading" class="flex items-center justify-center gap-2 py-24 text-sm text-[#7C746A]">
      <Loader2 class="h-4 w-4 animate-spin" />
      正在准备打卡…
    </div>

    <EmptyState v-else-if="!detail" title="点位不存在或已下架" :description="loadError">
      <RouterLink
        to="/"
        class="mt-1 rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
      >
        回到地图
      </RouterLink>
    </EmptyState>

    <template v-else>
      <header class="mb-5">
        <p class="text-[12px] tracking-[0.18em] text-[#8C5E38] uppercase">Check in</p>
        <h1 class="font-display mt-1 text-[24px] leading-tight text-[#2C2620]">在「{{ detail.name }}」留一枚印记</h1>
        <p class="mt-1.5 text-[13px] text-[#7C746A]">
          打卡记录会展示在点位详情的打卡墙，图片与文字请与书中场景相互印证。
        </p>
      </header>

      <div class="grid grid-cols-1 gap-5 md:grid-cols-[320px_minmax(0,1fr)]">
        <!-- 左：点位摘要（只读） -->
        <aside class="order-2 space-y-4 md:order-1">
          <div class="overflow-hidden rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1]">
            <div class="h-[150px] w-full">
              <MiniMap :latitude="detail.latitude" :longitude="detail.longitude" />
            </div>
            <div class="px-4 py-3">
              <div class="flex items-center gap-1.5">
                <MapPin class="h-3.5 w-3.5 text-[#B0472F]" />
                <span class="text-[14px] font-medium text-[#2C2620]">{{ detail.name }}</span>
              </div>
              <p v-if="works.length" class="mt-1 text-[12px] text-[#5A625F]">
                所属作品：<span v-for="(work, index) in works" :key="work.id">《{{ work.title }}》<template v-if="index < works.length - 1">、</template></span>
              </p>
              <p class="mt-1 font-mono text-[11px] text-[#9AA29C]">{{ coords }}</p>
              <RouterLink
                :to="`/locations/${id}`"
                class="mt-2 inline-block text-[12px] text-[#3C4F4E] no-underline hover:opacity-70"
              >
                查看点位详情 →
              </RouterLink>
            </div>
          </div>

          <p class="flex items-start gap-1.5 rounded-xl border border-dashed border-[#D9D0BE] px-3 py-2 text-[11px] leading-5 text-[#9AA29C]">
            <Info class="mt-0.5 h-3.5 w-3.5 shrink-0" />
            以上信息为只读，确保打卡落在正确的点位上。
          </p>
        </aside>

        <!-- 右：打卡表单 -->
        <section class="order-1 space-y-5 md:order-2">
          <div class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-5">
            <div class="flex items-baseline justify-between">
              <h2 class="font-display text-[15px] text-[#2C2620]">现场图片</h2>
              <span class="text-[11px] text-[#9AA29C]">必填 · 1~5 张</span>
            </div>
            <div class="mt-3">
              <ImageUploader v-model="images" :max="5" />
            </div>
            <p v-if="imagesError" class="mt-2 text-[12px] text-[#8F3626]">{{ imagesError }}</p>
          </div>

          <div class="rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-5">
            <div class="flex items-baseline justify-between">
              <h2 class="font-display text-[15px] text-[#2C2620]">打卡感想</h2>
              <span class="text-[11px]" :class="content.length > CONTENT_MAX ? 'text-[#8F3626]' : 'text-[#9AA29C]'">
                {{ content.length }} / {{ CONTENT_MAX }}
              </span>
            </div>
            <textarea
              v-model="content"
              :maxlength="CONTENT_MAX"
              rows="5"
              class="mt-3 w-full resize-y rounded-xl border border-[#D9D0BE] bg-[#FDFBF6] px-3 py-2.5 text-[13px] leading-6 text-[#3B342C] outline-none transition-colors placeholder:text-[#B6AE9F] focus:border-[#3C4F4E]"
              placeholder="例如：傍晚到的，和书里写的一样安静。"
            ></textarea>
            <p class="mt-1.5 text-[11px] text-[#9AA29C]">选填，不超过 500 字。</p>
          </div>

          <!-- 状态提示 -->
          <div
            v-if="isAdmin"
            class="flex items-start gap-2 rounded-xl border border-[#E0C6A8] bg-[#F7EEDF] px-4 py-3 text-[12px] leading-5 text-[#8C5E38]"
          >
            <ShieldAlert class="mt-0.5 h-4 w-4 shrink-0" />
            当前账号为管理员：管理员可以浏览与投稿，但不参与打卡。
          </div>
          <p
            v-else-if="offline"
            class="flex items-start gap-2 rounded-xl border border-[#E3C4BC] bg-[#F8ECE8] px-4 py-3 text-[12px] leading-5 text-[#8F3626]"
          >
            <ShieldAlert class="mt-0.5 h-4 w-4 shrink-0" />
            {{ eligibility?.reason || '该点位暂不可打卡' }}
          </p>
          <p
            v-else-if="farAway"
            class="flex items-start gap-2 rounded-xl border border-[#E0C6A8] bg-[#F7EEDF] px-4 py-3 text-[12px] leading-5 text-[#8C5E38]"
          >
            <Info class="mt-0.5 h-4 w-4 shrink-0" />
            距离点位约 {{ eligibility?.distance }} 米，提示仅供参考，不影响提交。
          </p>

          <div class="flex flex-col gap-2 border-t border-dashed border-[#E8E0CF] pt-4 sm:flex-row sm:items-center sm:justify-between">
            <p class="flex items-center gap-1.5 text-[11px] text-[#9AA29C]">
              <CheckCircle2 class="h-3.5 w-3.5" />
              打卡成功后会累计到你的主页与点位到访数
            </p>
            <button
              class="flex cursor-pointer items-center justify-center gap-1.5 rounded-full bg-[#B0472F] px-7 py-2.5 text-[13px] text-[#F8F4EC] transition-all hover:bg-[#9A3C27] active:scale-95 disabled:cursor-not-allowed disabled:opacity-50"
              :disabled="!canSubmit"
              @click="submit"
            >
              <Loader2 v-if="submitting" class="h-3.5 w-3.5 animate-spin" />
              {{ submitting ? '正在打卡…' : '完成打卡' }}
            </button>
          </div>
        </section>
      </div>
    </template>
  </PageLayout>
</template>
