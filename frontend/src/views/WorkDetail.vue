<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { routeApi, workApi } from '@/api'
import MapBoard from '@/components/MapBoard.vue'
import { routeSourceText } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const work = ref<any>(null)
const routes = ref<any[]>([])
const loading = ref(true)

onMounted(async () => {
  const id = Number(route.params.id)
  try {
    work.value = await workApi.detail(id)
    routes.value = (await routeApi.page({ workId: id, page: 1, size: 5 })).list
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="sw-container">
    <el-skeleton v-if="loading" :rows="6" animated />
    <template v-else-if="work">
      <section class="sw-card work-hero">
        <div class="sw-cover hero-cover">{{ work.title.slice(0, 2) }}</div>
        <div class="hero-info">
          <h1>{{ work.title }}</h1>
          <p class="sw-muted">{{ work.author }} · {{ work.locations.length }} 个实景点位</p>
          <p class="summary">{{ work.summary || '暂无简介' }}</p>
          <div class="hero-actions">
            <el-button type="primary" @click="router.push({ name: 'routes', query: { workId: work.id } })">
              查看该作品的路线
            </el-button>
            <el-button @click="router.push({ name: 'submit', query: { workId: work.id } })">投稿点位</el-button>
          </div>
        </div>
      </section>

      <div class="sw-section-title">
        <h2>点位地图</h2>
        <span>共 {{ work.locations.length }} 个点位</span>
      </div>
      <MapBoard
        :points="work.locations"
        height="340px"
        @select="(id) => router.push({ name: 'location-detail', params: { id } })"
      />

      <div class="sw-section-title">
        <h2>作品路线</h2>
        <span>按先后顺序把点位串起来走一趟</span>
      </div>
      <div v-if="routes.length" class="sw-grid cols-3">
        <div
          v-for="item in routes"
          :key="item.id"
          class="sw-card sw-link-card"
          @click="router.push({ name: 'route-detail', params: { id: item.id } })"
        >
          <div class="route-top">
            <span class="sw-tag" :class="item.sourceType === 1 ? 'official' : 'user'">
              {{ routeSourceText(item.sourceType) }}
            </span>
            <span class="sw-muted">{{ item.stopCount }} 站</span>
          </div>
          <h3>{{ item.name }}</h3>
          <p class="sw-muted">{{ item.summary || '暂无简介' }}</p>
        </div>
      </div>
      <div v-else class="sw-empty">该作品还没有已发布的路线</div>

      <div class="sw-section-title">
        <h2>点位列表</h2>
        <span>点击进入点位详情打卡</span>
      </div>
      <div class="sw-grid cols-4">
        <div
          v-for="location in work.locations"
          :key="location.id"
          class="sw-card sw-link-card loc-card"
          @click="router.push({ name: 'location-detail', params: { id: location.id } })"
        >
          <h4>{{ location.name }}</h4>
          <p class="sw-muted">{{ location.checkinCount }} 次打卡</p>
          <span class="sw-tag" :class="location.sourceType === 2 ? 'official' : 'user'">
            {{ location.sourceType === 2 ? '官方点位' : '书友投稿' }}
          </span>
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.work-hero {
  display: flex;
  gap: 26px;
}

.hero-cover {
  width: 150px;
  flex: 0 0 150px;
  font-size: 22px;
}

.hero-info h1 {
  margin: 4px 0 10px;
  font-size: 26px;
  letter-spacing: 1px;
}

.summary {
  color: var(--sw-ink-light);
  line-height: 1.9;
  margin: 14px 0 18px;
  max-width: 720px;
}

.route-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

h3 {
  margin: 0 0 8px;
}

.loc-card h4 {
  margin: 0 0 8px;
  font-size: 15px;
}
</style>
