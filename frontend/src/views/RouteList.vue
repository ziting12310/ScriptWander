<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { routeApi, workApi } from '@/api'
import { routeSourceText } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const list = ref<any[]>([])
const works = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(9)
const keyword = ref('')
const sourceType = ref('')
const workId = ref<number | undefined>(route.query.workId ? Number(route.query.workId) : undefined)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await routeApi.page({
      workId: workId.value,
      keyword: keyword.value || undefined,
      sourceType: sourceType.value || undefined,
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

onMounted(async () => {
  works.value = (await workApi.page({ page: 1, size: 50 })).list
  await load()
})
</script>

<template>
  <div class="sw-container">
    <div class="sw-section-title">
      <h2>打卡路线</h2>
      <span>共 {{ total }} 条已发布路线</span>
    </div>
    <el-alert
      class="tip"
      type="info"
      :closable="false"
      title="路线是点位的有序编排层，本身不是打卡对象；路线进度由成员点位的打卡记录实时汇总。"
    />

    <div class="toolbar">
      <el-input v-model="keyword" placeholder="搜索路线名称" clearable style="width: 220px" @keyup.enter="search" />
      <el-select v-model="workId" placeholder="全部作品" clearable style="width: 180px" @change="search">
        <el-option v-for="work in works" :key="work.id" :label="work.title" :value="work.id" />
      </el-select>
      <el-select v-model="sourceType" placeholder="全部来源" clearable style="width: 150px" @change="search">
        <el-option label="官方路线" value="official" />
        <el-option label="书友自建" value="user" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="router.push({ name: 'route-new' })">创建我的路线</el-button>
    </div>

    <el-skeleton v-if="loading" :rows="5" animated />
    <div v-else-if="list.length" class="sw-grid cols-3">
      <div
        v-for="item in list"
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
        <p class="sw-muted">{{ item.workTitle }} · {{ item.creatorName || '官方' }}</p>
        <p class="summary">{{ item.summary || '暂无简介' }}</p>
      </div>
    </div>
    <div v-else class="sw-empty">还没有符合条件的路线</div>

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
.tip {
  margin-bottom: 16px;
}

.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 18px;
  flex-wrap: wrap;
}

.route-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

h3 {
  margin: 0 0 6px;
  font-size: 17px;
}

.summary {
  margin: 12px 0 0;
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
