<script setup lang="ts">
/**
 * 404：路由未命中时兜底，保留回地图入口
 */
import { Compass } from 'lucide-vue-next'
import PageLayout from '@/components/common/PageLayout.vue'
</script>

<template>
  <PageLayout back-to="/">
    <div class="flex flex-col items-center justify-center gap-4 rounded-2xl border border-dashed border-[#D9D0BE] bg-[#FBF8F1] px-6 py-20 text-center">
      <span class="flex h-14 w-14 items-center justify-center rounded-full bg-[#EFE8DA] text-[#8C5E38]">
        <Compass class="h-7 w-7" />
      </span>
      <h1 class="font-display text-2xl text-[#2C2620]">404 · 此页不在书页之中</h1>
      <p class="max-w-[420px] text-sm leading-6 text-[#7C746A]">你访问的地址不存在，或者这个点位已被暂取下架。</p>
      <RouterLink
        to="/"
        class="mt-2 rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
      >
        回到地图
      </RouterLink>
    </div>
  </PageLayout>
</template>
