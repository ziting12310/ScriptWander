<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { locationApi } from '@/api'

const router = useRouter()
const list = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(12)
const keyword = ref('')
const sort = ref('hot')
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await locationApi.page({
      keyword: keyword.value || undefined,
      sort: sort.value,
      page: page.value,
      size: size.value
    })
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
      <h2>实景点位</h2>
      <span>共 {{ total }} 个已上线点位</span>
    </div>

    <div class="toolbar">
      <el-input v-model="keyword" placeholder="搜索点位名称或描述" clearable style="width: 280px" @keyup.enter="search" />
      <el-select v-model="sort" style="width: 140px" @change="search">
        <el-option label="最热" value="hot" />
        <el-option label="最新" value="new" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
    </div>

    <el-skeleton v-if="loading" :rows="5" animated />
    <div v-else-if="list.length" class="sw-grid cols-4">
      <div
        v-for="location in list"
        :key="location.id"
        class="sw-card sw-link-card"
        @click="router.push({ name: 'location-detail', params: { id: location.id } })"
      >
        <div class="loc-head">
          <h3>{{ location.name }}</h3>
          <span class="sw-tag" :class="location.sourceType === 2 ? 'official' : 'user'">
            {{ location.sourceType === 2 ? '官方' : '投稿' }}
          </span>
        </div>
        <p class="sw-muted">{{ location.checkinCount }} 次打卡</p>
        <p class="works">
          <span v-for="work in location.works || []" :key="work.id" class="work-chip">{{ work.title }}</span>
        </p>
      </div>
    </div>
    <div v-else class="sw-empty">没有找到匹配的点位</div>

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

.loc-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.loc-head h3 {
  margin: 0;
  font-size: 16px;
}

.works {
  margin: 10px 0 0;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.work-chip {
  font-size: 12px;
  background: var(--sw-paper-deep);
  color: var(--sw-ink-light);
  padding: 2px 8px;
  border-radius: 6px;
}

.pager {
  margin-top: 24px;
  justify-content: center;
}
</style>
