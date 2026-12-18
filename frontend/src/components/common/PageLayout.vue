<script setup lang="ts">
/**
 * 二级页面通用外壳：顶部导航（SiteNav，与首页共用一套）+ 内容区 + 移动端 Tab
 * 首页（P-01）保持全屏地图，不使用本布局
 */
import MobileTabBar from '@/components/common/MobileTabBar.vue'
import SiteNav from '@/components/common/SiteNav.vue'

withDefaults(defineProps<{ backTo?: string; showTabbar?: boolean }>(), {
  backTo: '',
  showTabbar: true,
})
</script>

<template>
  <div class="min-h-svh bg-[#F8F4EC] pb-16 md:pb-0">
    <header class="sticky top-0 z-10 border-b border-[#E4DCCB] bg-[#F8F4EC]/92 backdrop-blur-[10px]">
      <div class="mx-auto max-w-[1200px] px-4 md:px-8">
        <SiteNav :back-to="backTo" />
      </div>
    </header>

    <main class="mx-auto w-full max-w-[1200px] px-4 py-6 md:px-8">
      <slot />
    </main>

    <MobileTabBar v-if="showTabbar" />
  </div>
</template>
