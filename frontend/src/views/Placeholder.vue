<script setup lang="ts">
/**
 * 路由占位页：阶段 0 先打通路由与守卫，业务实现按阶段补齐
 */
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { Construction } from 'lucide-vue-next'
import PageLayout from '@/components/common/PageLayout.vue'

const route = useRoute()

const title = computed(() => route.meta.title ?? '页面建设中')
const phase = computed(() => route.meta.phase ?? '后续阶段')
</script>

<template>
  <PageLayout back-to="/">
    <div class="flex flex-col items-center justify-center gap-4 rounded-2xl border border-dashed border-[#D9D0BE] bg-[#FBF8F1] px-6 py-20 text-center">
      <span class="flex h-14 w-14 items-center justify-center rounded-full bg-[#EFE8DA] text-[#8C5E38]">
        <Construction class="h-7 w-7" />
      </span>
      <h1 class="font-display text-2xl text-[#2C2620]">{{ title }}</h1>
      <p class="max-w-[460px] text-sm leading-6 text-[#7C746A]">
        该页面已接入路由与权限守卫，业务实现在<strong class="text-[#8C5E38]">{{ phase }}</strong>交付。
      </p>
      <div class="mt-2 flex gap-3">
        <RouterLink
          to="/"
          class="rounded-full bg-[#2C2620] px-5 py-2 text-sm text-[#F8F4EC] no-underline transition-colors hover:bg-[#443C32]"
        >
          回到地图
        </RouterLink>
        <button
          class="cursor-pointer rounded-full border border-[#D9D0BE] bg-transparent px-5 py-2 text-sm text-[#3B342C] transition-colors hover:bg-[#EFE8DA]"
          @click="$router.back()"
        >
          返回上一页
        </button>
      </div>
    </div>
  </PageLayout>
</template>
