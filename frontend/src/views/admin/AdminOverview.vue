<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { statsApi } from '@/api'

const router = useRouter()
const overview = ref<any>({})
const trend = ref<any[]>([])
const loading = ref(true)

const maxCount = computed(() => Math.max(1, ...trend.value.map((item) => Number(item.count))))

const cards = computed(() => [
  { label: '上线作品', value: overview.value.workCount, to: 'admin-works', hint: '作品管理' },
  { label: '上线点位', value: overview.value.locationCount, to: 'admin-locations', hint: '点位管理' },
  { label: '注册用户', value: overview.value.userCount, to: 'admin-users', hint: '用户管理' },
  { label: '累计打卡', value: overview.value.checkinCount, to: 'admin-overview', hint: '打卡记录' },
  { label: '待审投稿', value: overview.value.pendingCount, to: 'admin-review', hint: '审核中心' },
  { label: '已发布路线', value: overview.value.routeCount, to: 'admin-routes', hint: '路线管理' }
])

onMounted(async () => {
  try {
    const [o, t] = await Promise.all([statsApi.overview(), statsApi.trend(6)])
    overview.value = o
    trend.value = t
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div>
    <div class="admin-title">
      <h2>概览</h2>
      <span class="sw-muted">数据来自实时统计接口</span>
    </div>

    <el-skeleton v-if="loading" :rows="4" animated />
    <template v-else>
      <div class="stat-grid">
        <div v-for="card in cards" :key="card.label" class="sw-card stat-card" @click="router.push({ name: card.to })">
          <span class="label">{{ card.label }}</span>
          <b>{{ card.value ?? 0 }}</b>
          <span class="sw-muted">{{ card.hint }}</span>
        </div>
      </div>

      <div class="sw-section-title">
        <h2>近 6 个月打卡趋势</h2>
        <span>按打卡时间聚合</span>
      </div>
      <div class="sw-card chart">
        <div v-if="!trend.length" class="sw-empty">暂无打卡数据</div>
        <div v-for="item in trend" :key="item.month" class="bar-item">
          <span class="bar-count">{{ item.count }}</span>
          <div class="bar" :style="{ height: `${(Number(item.count) / maxCount) * 100}%` }"></div>
          <span class="bar-label">{{ item.month }}</span>
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 14px;
}

.stat-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
  cursor: pointer;
  transition: transform 0.16s ease;
}

.stat-card:hover {
  transform: translateY(-2px);
}

.stat-card .label {
  font-size: 13px;
  color: var(--sw-ink-light);
}

.stat-card b {
  font-size: 26px;
  color: var(--sw-green);
}

.chart {
  height: 240px;
  display: flex;
  align-items: flex-end;
  gap: 26px;
  padding: 24px 28px;
}

.bar-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  height: 100%;
  justify-content: flex-end;
  gap: 6px;
}

.bar {
  width: 42px;
  min-height: 4px;
  border-radius: 8px 8px 0 0;
  background: linear-gradient(180deg, var(--sw-green-light), var(--sw-green));
}

.bar-count {
  font-size: 12px;
  color: var(--sw-ink-light);
}

.bar-label {
  font-size: 12px;
  color: var(--sw-ink-light);
}

@media (max-width: 1200px) {
  .stat-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
</style>
