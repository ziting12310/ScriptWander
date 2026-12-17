<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { routeApi } from '@/api'
import { routeSourceText, routeStatusText } from '@/utils/format'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const routeId = Number(route.params.id)
const detail = ref<any>(null)
const progress = ref<{ completed: number; total: number } | null>(null)
const loading = ref(true)

const percent = ref(0)

onMounted(async () => {
  try {
    detail.value = await routeApi.detail(routeId)
    if (userStore.isLogin) {
      progress.value = await routeApi.progress(routeId).catch(() => null)
    }
    if (progress.value && progress.value.total) {
      percent.value = Math.round((progress.value.completed / progress.value.total) * 100)
    }
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="sw-container">
    <el-skeleton v-if="loading" :rows="6" animated />
    <template v-else-if="detail">
      <section class="sw-card route-hero">
        <div class="hero-main">
          <div class="hero-tags">
            <span class="sw-tag" :class="detail.sourceType === 1 ? 'official' : 'user'">
              {{ routeSourceText(detail.sourceType) }}
            </span>
            <span class="sw-tag">{{ routeStatusText[detail.status] }}</span>
            <span class="sw-muted">{{ detail.stopCount }} 站</span>
          </div>
          <h1>{{ detail.name }}</h1>
          <p class="sw-muted">
            《{{ detail.workTitle }}》 ·
            <router-link :to="{ name: 'work-detail', params: { id: detail.workId } }" class="link">
              查看作品
            </router-link>
          </p>
          <p class="summary">{{ detail.summary || '暂无简介' }}</p>
          <p class="creator">创建人：{{ detail.creatorName || '官方' }}</p>
        </div>
        <div class="progress-box">
          <template v-if="userStore.isLogin && progress">
            <div class="progress-num">{{ progress.completed }} / {{ progress.total }}</div>
            <div class="sw-progress-line"><i :style="{ width: `${percent}%` }"></i></div>
            <p class="sw-muted progress-hint">完成度按成员点位的打卡记录汇总</p>
            <el-tag v-if="progress.total > 0 && progress.completed === progress.total" type="success" effect="dark">
              本路线已完成
            </el-tag>
          </template>
          <template v-else>
            <p class="sw-muted">登录后可查看本人在该路线上的完成度</p>
            <el-button
              type="primary"
              @click="router.push({ name: 'login', query: { redirect: route.fullPath } })"
            >
              登录查看进度
            </el-button>
          </template>
        </div>
      </section>

      <div class="sw-section-title">
        <h2>路线站点</h2>
        <span>按顺序逐站打卡，路线本身不产生打卡记录</span>
      </div>
      <section class="sw-card">
        <div v-for="stop in detail.stops" :key="stop.order" class="sw-stop-item">
          <div class="sw-stop-index" :class="{ done: stop.checked }">{{ stop.order }}</div>
          <div class="stop-body">
            <div class="stop-head">
              <b>{{ stop.name }}</b>
              <el-tag v-if="stop.checked" size="small" type="success" effect="plain">已打卡</el-tag>
              <el-tag v-if="stop.offline" size="small" type="info" effect="plain">点位已下架</el-tag>
            </div>
            <p v-if="stop.note" class="stop-note">{{ stop.note }}</p>
            <p class="sw-muted">
              {{ Number(stop.latitude).toFixed(4) }}, {{ Number(stop.longitude).toFixed(4) }}
            </p>
          </div>
          <el-button
            text
            type="primary"
            :disabled="stop.offline"
            @click="router.push({ name: 'location-detail', params: { id: stop.locationId } })"
          >
            去打卡
          </el-button>
        </div>
      </section>
    </template>
  </div>
</template>

<style scoped>
.route-hero {
  display: flex;
  gap: 30px;
  justify-content: space-between;
}

.hero-main {
  flex: 1;
}

.hero-tags {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-bottom: 10px;
}

h1 {
  margin: 0 0 10px;
  font-size: 26px;
  letter-spacing: 1px;
}

.link {
  color: var(--sw-green);
}

.summary {
  color: var(--sw-ink-light);
  line-height: 1.9;
  margin: 16px 0 10px;
}

.creator {
  font-size: 13px;
  color: var(--sw-ink-light);
}

.progress-box {
  flex: 0 0 260px;
  border-left: 1px dashed var(--sw-border);
  padding-left: 26px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  justify-content: center;
}

.progress-num {
  font-size: 30px;
  font-weight: 600;
  color: var(--sw-green);
}

.progress-hint {
  margin: 0;
}

.stop-body {
  flex: 1;
}

.stop-head {
  display: flex;
  align-items: center;
  gap: 10px;
}

.stop-note {
  margin: 6px 0 4px;
  font-size: 13px;
  color: var(--sw-ink-light);
}
</style>
