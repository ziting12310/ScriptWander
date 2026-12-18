<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import ToastHost from '@/components/common/ToastHost.vue'

/** 离线提示条：恢复网络后广播 sw-online，地图等组件据此自动重拉（E-15） */
const offline = ref(typeof navigator !== 'undefined' ? !navigator.onLine : false)

function handleOffline() {
  offline.value = true
}

function handleOnline() {
  offline.value = false
  window.dispatchEvent(new Event('sw-online'))
}

onMounted(() => {
  window.addEventListener('offline', handleOffline)
  window.addEventListener('online', handleOnline)
})

onBeforeUnmount(() => {
  window.removeEventListener('offline', handleOffline)
  window.removeEventListener('online', handleOnline)
})
</script>

<template>
  <!-- 首页缓存：从点位详情 / 作品页回到地图时保留视野、筛选与浮卡状态 -->
  <RouterView v-slot="{ Component }">
    <KeepAlive :include="['HomeView']">
      <component :is="Component" />
    </KeepAlive>
  </RouterView>

  <Transition name="offline">
    <div
      v-if="offline"
      class="pointer-events-none fixed inset-x-0 top-0 z-[60] bg-[#8C5E38] py-1.5 text-center text-[12px] text-[#F8F4EC]"
    >
      网络已断开，部分内容可能无法更新
    </div>
  </Transition>

  <ToastHost />
</template>

<style scoped>
.offline-enter-active,
.offline-leave-active {
  transition: opacity 0.25s ease;
}
.offline-enter-from,
.offline-leave-to {
  opacity: 0;
}
</style>
