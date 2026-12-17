<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { locationApi, routeApi, workApi } from '@/api'
import MapBoard from '@/components/MapBoard.vue'
import { routeSourceText } from '@/utils/format'

const router = useRouter()
const works = ref<any[]>([])
const locations = ref<any[]>([])
const routes = ref<any[]>([])
const loading = ref(true)

onMounted(async () => {
  try {
    const [hotWorks, routePage, markers] = await Promise.all([
      workApi.hot(6),
      routeApi.page({ page: 1, size: 3 }),
      locationApi.map({})
    ])
    works.value = hotWorks
    routes.value = routePage.list
    locations.value = markers
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="sw-container">
    <section class="sw-hero">
      <h1>在真实坐标里，重读你爱的那本书</h1>
      <p>
        纸间行迹把小说中的实景点位落到地图上：你可以按点位打卡、留下现场照片，
        也可以沿一条有顺序的打卡路线，把故事走完一遍。
      </p>
      <div class="hero-actions">
        <el-button type="warning" size="large" @click="router.push({ name: 'routes' })">看看打卡路线</el-button>
        <el-button size="large" plain @click="router.push({ name: 'submit' })">投稿一个点位</el-button>
      </div>
    </section>

    <div class="sw-section-title">
      <h2>点位分布</h2>
      <span>点击圆点进入点位详情</span>
    </div>
    <el-skeleton v-if="loading" :rows="4" animated />
    <MapBoard
      v-else
      :points="locations"
      height="360px"
      @select="(id) => router.push({ name: 'location-detail', params: { id } })"
    />

    <div class="sw-section-title">
      <h2>热门作品</h2>
      <span>按点位打卡总量排序</span>
    </div>
    <div class="sw-grid cols-3">
      <div
        v-for="work in works"
        :key="work.id"
        class="sw-card sw-link-card"
        @click="router.push({ name: 'work-detail', params: { id: work.id } })"
      >
        <div class="work-head">
          <div class="sw-cover work-cover">{{ work.title.slice(0, 2) }}</div>
          <div>
            <h3>{{ work.title }}</h3>
            <p class="sw-muted">{{ work.author }}</p>
            <p class="sw-muted">{{ work.locationCount }} 个点位</p>
          </div>
        </div>
        <p class="work-summary">{{ work.summary || '暂无简介' }}</p>
      </div>
    </div>

    <div class="sw-section-title">
      <h2>精选路线</h2>
      <span>路线是点位的有序编排，进度由点位打卡汇总</span>
    </div>
    <div class="sw-grid cols-3">
      <div
        v-for="route in routes"
        :key="route.id"
        class="sw-card sw-link-card"
        @click="router.push({ name: 'route-detail', params: { id: route.id } })"
      >
        <div class="route-top">
          <span class="sw-tag" :class="route.sourceType === 1 ? 'official' : 'user'">
            {{ routeSourceText(route.sourceType) }}
          </span>
          <span class="sw-muted">{{ route.stopCount }} 站</span>
        </div>
        <h3>{{ route.name }}</h3>
        <p class="sw-muted">{{ route.workTitle }}</p>
        <p class="work-summary">{{ route.summary }}</p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.hero-actions {
  margin-top: 26px;
  display: flex;
  gap: 12px;
}

.work-head {
  display: flex;
  gap: 14px;
}

.work-cover {
  width: 76px;
  aspect-ratio: 3 / 4;
  flex: 0 0 76px;
  font-size: 15px;
}

.work-head h3 {
  margin: 2px 0 8px;
  font-size: 17px;
}

.work-head p {
  margin: 2px 0;
}

.work-summary {
  margin: 14px 0 0;
  font-size: 13px;
  color: var(--sw-ink-light);
  line-height: 1.8;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.route-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

h3 {
  margin: 10px 0 4px;
}
</style>
