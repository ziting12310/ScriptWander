<script setup lang="ts">
/**
 * 403：书友访问管理后台时的权限不足页（E-11）
 */
import { ShieldOff } from 'lucide-vue-next'
import PageLayout from '@/components/common/PageLayout.vue'
</script>

<template>
  <PageLayout back-to="/">
    <div
      class="flex flex-col items-center justify-center gap-4 rounded-2xl border border-dashed border-[#D9D0BE] bg-[#FBF8F1] px-6 py-20 text-center"
    >
      <span class="flex h-14 w-14 items-center justify-center rounded-full bg-[#EFE8DA] text-[#8C5E38]">
        <ShieldOff class="h-7 w-7" />
      </span>
      <h1 class="font-display text-2xl text-[#2C2620]">403 · 这里需要管理员权限</h1>
      <p class="max-w-[420px] text-sm leading-6 text-[#7C746A]">
        当前账号是书友身份，无法进入审核后台。你仍然可以自由浏览地图、作品与路线。
      </p>
      <div class="mt-2 flex flex-wrap items-center justify-center gap-3">
        <RouterLink
          to="/"
          class="rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
        >
          回到地图
        </RouterLink>
        <RouterLink
          to="/admin/login"
          class="rounded-full border border-[#D9D0BE] px-5 py-2 text-sm text-[#3B342C] no-underline transition-colors hover:bg-[#EFE9DC]"
        >
          切换管理员账号
        </RouterLink>
      </div>
    </div>
  </PageLayout>
</template>
