<script setup lang="ts">
/**
 * 账号设置（取代原「个人中心」页）
 *
 * 设计口径：内容（打卡 / 路线 / 收藏 / 留言 / 投稿）全部在书友主页 `/users/:id` 内管理，
 * 这里只放「改账号本身」的三件事：头像、用户名、邮箱。密码当前版本不支持自助修改。
 */
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Loader2, Save } from 'lucide-vue-next'
import PageLayout from '@/components/common/PageLayout.vue'
import ImageUploader from '@/components/common/ImageUploader.vue'
import { fetchProfile, updateProfile } from '@/api/profile'
import { useAuth } from '@/composables/useAuth'
import { showToast } from '@/composables/useToast'
import { formatDate } from '@/utils/datetime'
import type { ProfileInfo } from '@/api/profile'

const router = useRouter()
const { user, restore, isAdmin } = useAuth()

const loading = ref(true)
const saving = ref(false)
const profile = ref<ProfileInfo | null>(null)

const username = ref('')
const email = ref('')
/** 头像沿用打卡图的上传通道，单图 */
const avatarList = ref<string[]>([])

const avatarUrl = computed(() => avatarList.value[0] ?? '')
const initial = computed(() => (username.value || '书').slice(0, 1))

const usernameError = computed(() => {
  const value = username.value.trim()
  if (!value) return '用户名不能为空'
  if (value.length < 4 || value.length > 20) return '用户名长度需为 4-20 位'
  return ''
})

const changed = computed(
  () =>
    !!profile.value &&
    (username.value.trim() !== profile.value.username ||
      email.value.trim() !== (profile.value.email ?? '') ||
      avatarUrl.value !== (profile.value.avatarUrl ?? '')),
)

function fill(info: ProfileInfo) {
  profile.value = info
  username.value = info.username
  email.value = info.email ?? ''
  avatarList.value = info.avatarUrl ? [info.avatarUrl] : []
}

async function loadProfile() {
  loading.value = true
  try {
    fill(await fetchProfile())
  } catch (error) {
    showToast(error instanceof Error ? error.message : '资料加载失败', 'error')
  } finally {
    loading.value = false
  }
}

async function onSave() {
  if (saving.value || !profile.value) return
  if (usernameError.value) {
    showToast(usernameError.value, 'error')
    return
  }
  saving.value = true
  try {
    const updated = await updateProfile({
      username: username.value.trim(),
      email: email.value.trim() || null,
      avatarUrl: avatarUrl.value || null,
    })
    fill(updated)
    // 同步顶部导航的昵称与头像首字母
    await restore()
    showToast('资料已更新', 'success')
  } catch (error) {
    showToast(error instanceof Error ? error.message : '保存失败', 'error')
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  if (!user.value) await restore()
  await loadProfile()
})
</script>

<template>
  <PageLayout back-to="/" show-tabbar>
    <div v-if="loading" class="flex items-center justify-center gap-2 py-24 text-sm text-[#7C746A]">
      <Loader2 class="h-4 w-4 animate-spin" />
      正在翻开你的账号信息…
    </div>

    <template v-else>
      <h1 class="font-display text-[22px] leading-tight text-[#2C2620]">账号设置</h1>
      <p class="mt-1 text-[12px] text-[#7C746A]">
        打卡、路线、收藏、留言都在
        <RouterLink
          :to="`/users/${profile?.id ?? ''}`"
          class="text-[#3C4F4E] underline decoration-dotted underline-offset-2"
        >
          我的主页
        </RouterLink>
        里管理，这里只改账号本身。
      </p>

      <!-- 头像 -->
      <section class="mt-5 rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-5 md:px-7">
        <div class="flex flex-wrap items-center gap-4">
          <div
            class="flex h-16 w-16 shrink-0 items-center justify-center overflow-hidden rounded-full bg-[#3C4F4E] text-[22px] text-[#F8F4EC]"
          >
            <img v-if="avatarUrl" :src="avatarUrl" :alt="username" class="h-full w-full object-cover" />
            <span v-else>{{ initial }}</span>
          </div>
          <div class="min-w-0 flex-1">
            <p class="text-[13px] text-[#2C2620]">头像</p>
            <p class="mt-0.5 text-[11px] text-[#9AA29C]">支持 JPG / PNG，单张不超过 5MB；不上传就显示用户名首字。</p>
            <div class="mt-2 max-w-[420px]">
              <ImageUploader v-model="avatarList" :max="1" />
            </div>
          </div>
        </div>
      </section>

      <!-- 基本资料 -->
      <section class="mt-4 rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-5 md:px-7">
        <div class="grid gap-4 sm:grid-cols-2">
          <label class="block">
            <span class="text-[12px] text-[#5A625F]">用户名</span>
            <input
              v-model="username"
              type="text"
              maxlength="20"
              class="mt-1 w-full rounded-xl border bg-white px-3 py-2 text-[13px] text-[#2C2620] outline-none transition-colors"
              :class="
                usernameError
                  ? 'border-[#8F3626] focus:border-[#8F3626]'
                  : 'border-[#D9D0BE] focus:border-[#8C5E38]'
              "
            />
            <span class="mt-1 block text-[11px]" :class="usernameError ? 'text-[#8F3626]' : 'text-[#9AA29C]'">
              {{ usernameError || '4-20 位，会显示在打卡、留言和主页上' }}
            </span>
          </label>

          <label class="block">
            <span class="text-[12px] text-[#5A625F]">邮箱</span>
            <input
              v-model="email"
              type="email"
              maxlength="100"
              placeholder="选填，不会对外显示"
              class="mt-1 w-full rounded-xl border border-[#D9D0BE] bg-white px-3 py-2 text-[13px] text-[#2C2620] outline-none transition-colors focus:border-[#8C5E38]"
            />
            <span class="mt-1 block text-[11px] text-[#9AA29C]">只有管理员看得到，书友主页不展示</span>
          </label>
        </div>

        <div class="mt-5 flex flex-wrap items-center gap-3 border-t border-dashed border-[#E8E0CF] pt-4">
          <button
            class="flex cursor-pointer items-center gap-1.5 rounded-full bg-[#2C2620] px-5 py-2 text-[13px] text-[#F8F4EC] transition-colors hover:bg-[#443C32] disabled:cursor-not-allowed disabled:opacity-60"
            :disabled="saving || !changed"
            @click="onSave"
          >
            <Loader2 v-if="saving" class="h-3.5 w-3.5 animate-spin" />
            <Save v-else class="h-3.5 w-3.5" />
            {{ saving ? '保存中…' : '保存修改' }}
          </button>
          <button
            class="cursor-pointer rounded-full border border-[#D9D0BE] bg-transparent px-4 py-2 text-[13px] text-[#5A625F] transition-colors hover:bg-[#EFE9DC] disabled:cursor-not-allowed disabled:opacity-50"
            :disabled="saving || !changed"
            @click="profile && fill(profile)"
          >
            重置
          </button>
          <span v-if="profile?.createdAt" class="ml-auto text-[11px] text-[#9AA29C]">
            注册于 {{ formatDate(profile.createdAt) }}
          </span>
        </div>
      </section>

      <!-- 账号信息 -->
      <section class="mt-4 rounded-2xl border border-[#E4DCCB] bg-[#FBF8F1] px-5 py-5 md:px-7">
        <p class="text-[13px] text-[#2C2620]">账号与安全</p>
        <ul class="mt-2 space-y-1.5 text-[12px] text-[#5A625F]">
          <li>账号类型：{{ isAdmin ? '管理员（不参与打卡与投稿）' : '书友' }}</li>
          <li>密码：当前版本不支持自助修改；如需重置，请联系管理员在后台处理。</li>
        </ul>
        <div v-if="isAdmin" class="mt-3">
          <button
            class="cursor-pointer rounded-full border border-[#8C5E38] bg-transparent px-4 py-1.5 text-[12px] text-[#8C5E38] transition-colors hover:bg-[#8C5E38] hover:text-[#F8F4EC]"
            @click="router.push('/admin')"
          >
            进入管理后台
          </button>
        </div>
      </section>
    </template>
  </PageLayout>
</template>
