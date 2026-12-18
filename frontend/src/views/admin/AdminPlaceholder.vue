<script setup lang="ts">
/**
 * 后台占位页：阶段 4 交付各管理页面
 */
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const title = computed(() => route.meta.title ?? '后台页面')
const phase = computed(() => route.meta.phase ?? '阶段 4')
</script>

<template>
  <div class="rounded-xl border border-dashed border-[#D6D9DD] bg-white px-6 py-16 text-center">
    <h1 class="text-lg font-semibold text-[#1F2937]">{{ title }}</h1>
    <p class="mt-2 text-sm text-[#6B7280]">该管理页已接入路由与管理员守卫，业务实现在{{ phase }}交付。</p>
  </div>
</template>
