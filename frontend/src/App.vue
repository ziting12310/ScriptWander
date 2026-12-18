<script setup lang="ts">
import ToastHost from '@/components/common/ToastHost.vue'
</script>

<template>
  <!-- 首页缓存：从点位详情 / 作品页回到地图时保留视野、筛选与浮卡状态 -->
  <RouterView v-slot="{ Component }">
    <KeepAlive :include="['HomeView']">
      <component :is="Component" />
    </KeepAlive>
  </RouterView>
  <ToastHost />
</template>
