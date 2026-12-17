<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { workApi } from '@/api'

const router = useRouter()
const list = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(9)
const keyword = ref('')
const sort = ref('latest')
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await workApi.page({ keyword: keyword.value || undefined, sort: sort.value, page: page.value, size: size.value })
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

onMounted(load)
</script>

<template>
  <div class="sw-container">
    <div class="sw-section-title">
      <h2>作品</h2>
      <span>共 {{ total }} 部作品已上线</span>
    </div>

    <div class="toolbar">
      <el-input v-model="keyword" placeholder="搜索书名或作者" clearable style="width: 260px" @keyup.enter="search" />
      <el-select v-model="sort" style="width: 140px" @change="search">
        <el-option label="最新" value="latest" />
        <el-option label="最热" value="hot" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
    </div>

    <el-skeleton v-if="loading" :rows="5" animated />
    <div v-else-if="list.length" class="sw-grid cols-3">
      <div
        v-for="work in list"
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
    <div v-else class="sw-empty">没有找到匹配的作品</div>

    <el-pagination
      v-if="total > size"
      class="pager"
      layout="prev, pager, next"
      :total="total"
      :page-size="size"
      :current-page="page"
      @current-change="(p: number) => { page = p; load() }"
    />
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 18px;
}

.work-head {
  display: flex;
  gap: 14px;
}

.work-cover {
  width: 78px;
  aspect-ratio: 3 / 4;
  flex: 0 0 78px;
  font-size: 15px;
}

.work-head h3 {
  margin: 2px 0 8px;
  font-size: 17px;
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

.pager {
  margin-top: 24px;
  justify-content: center;
}
</style>
