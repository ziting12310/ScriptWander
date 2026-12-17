<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fileApi, locationApi } from '@/api'
import { fmtTime } from '@/utils/format'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const locationId = Number(route.params.id)
const location = ref<any>(null)
const checkins = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(5)
const loading = ref(true)

const content = ref('')
const images = ref<string[]>([])
const submitting = ref(false)

async function loadDetail() {
  location.value = await locationApi.detail(locationId)
}

async function loadCheckins() {
  const data = await locationApi.checkins(locationId, { page: page.value, size: size.value })
  checkins.value = data.list
  total.value = data.total
}

async function uploadImage(options: any) {
  const res = await fileApi.upload(options.file)
  images.value.push(res.url)
  return res
}

function handleRemove(file: any) {
  const url = file.response?.url
  if (url) {
    images.value = images.value.filter((item) => item !== url)
  }
}

async function submitCheckin() {
  if (!userStore.isLogin) {
    ElMessage.warning('登录后才能打卡')
    router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  if (!images.value.length) {
    ElMessage.warning('请至少上传 1 张现场照片')
    return
  }
  submitting.value = true
  try {
    await locationApi.checkin(locationId, { content: content.value || undefined, images: images.value })
    ElMessage.success('打卡成功，记录已保存')
    content.value = ''
    images.value = []
    page.value = 1
    await Promise.all([loadDetail(), loadCheckins()])
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  try {
    await Promise.all([loadDetail(), loadCheckins()])
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="sw-container">
    <el-skeleton v-if="loading" :rows="6" animated />
    <template v-else-if="location">
      <section class="sw-card loc-hero">
        <div>
          <h1>{{ location.name }}</h1>
          <p class="sw-muted">
            {{ Number(location.latitude).toFixed(4) }}, {{ Number(location.longitude).toFixed(4) }} ·
            {{ location.checkinCount }} 次打卡
          </p>
          <p class="reason">{{ location.reason }}</p>
          <p class="desc">{{ location.description }}</p>
          <p class="works">
            出现在：
            <router-link
              v-for="work in location.works || []"
              :key="work.id"
              :to="{ name: 'work-detail', params: { id: work.id } }"
              class="work-link"
            >
              《{{ work.title }}》
            </router-link>
          </p>
        </div>
        <div class="sw-cover loc-cover">{{ location.name.slice(0, 2) }}</div>
      </section>

      <div class="sw-section-title">
        <h2>在这里打卡</h2>
        <span>必须上传 1~5 张现场照片，打卡记录锚定单个点位</span>
      </div>
      <section class="sw-card">
        <el-upload
          list-type="picture-card"
          :limit="5"
          accept="image/jpeg,image/png,image/webp"
          :http-request="uploadImage"
          :on-remove="handleRemove"
        >
          <span class="upload-plus">+</span>
        </el-upload>
        <el-input
          v-model="content"
          type="textarea"
          :rows="3"
          maxlength="500"
          show-word-limit
          placeholder="写下你此刻的所见所想（可选）"
          class="content-input"
        />
        <div class="submit-line">
          <el-button type="primary" :loading="submitting" @click="submitCheckin">提交打卡</el-button>
          <span class="sw-muted">同一地点 1 分钟内不可重复打卡</span>
        </div>
      </section>

      <div class="sw-section-title">
        <h2>近期打卡</h2>
        <span>共 {{ total }} 条</span>
      </div>
      <section class="sw-card">
        <div v-if="!checkins.length" class="sw-empty">还没有人在这里打卡</div>
        <div v-for="item in checkins" :key="item.id" class="checkin-item">
          <div class="checkin-head">
            <b>{{ item.user?.username }}</b>
            <span class="sw-muted">{{ fmtTime(item.checkinTime) }}</span>
          </div>
          <p v-if="item.content" class="checkin-content">{{ item.content }}</p>
          <div v-if="item.images?.length" class="checkin-images">
            <el-image
              v-for="(img, index) in item.images"
              :key="index"
              :src="img"
              fit="cover"
              class="checkin-img"
              :preview-src-list="item.images"
              preview-teleported
            >
              <template #error>
                <div class="img-fallback">现场照片</div>
              </template>
            </el-image>
          </div>
        </div>
        <el-pagination
          v-if="total > size"
          class="pager"
          layout="prev, pager, next"
          :total="total"
          :page-size="size"
          :current-page="page"
          @current-change="(p: number) => { page = p; loadCheckins() }"
        />
      </section>
    </template>
  </div>
</template>

<style scoped>
.loc-hero {
  display: flex;
  gap: 26px;
  justify-content: space-between;
}

.loc-hero h1 {
  margin: 0 0 8px;
  font-size: 26px;
}

.reason {
  margin: 18px 0 8px;
  line-height: 1.9;
}

.desc {
  color: var(--sw-ink-light);
  line-height: 1.9;
}

.works {
  font-size: 13px;
  color: var(--sw-ink-light);
}

.work-link {
  color: var(--sw-green);
  margin-right: 6px;
}

.loc-cover {
  width: 170px;
  flex: 0 0 170px;
  font-size: 20px;
}

.upload-plus {
  font-size: 26px;
  color: #9aa79a;
}

.content-input {
  margin: 16px 0;
}

.submit-line {
  display: flex;
  align-items: center;
  gap: 14px;
}

.checkin-item {
  padding: 16px 0;
  border-bottom: 1px dashed var(--sw-border);
}

.checkin-item:last-of-type {
  border-bottom: none;
}

.checkin-head {
  display: flex;
  gap: 12px;
  align-items: baseline;
}

.checkin-content {
  margin: 8px 0;
  line-height: 1.8;
}

.checkin-images {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.checkin-img {
  width: 108px;
  height: 108px;
  border-radius: 10px;
}

.img-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #94a08f;
  background: linear-gradient(140deg, #dfe7db, #c6d3c1);
}

.pager {
  margin-top: 16px;
  justify-content: center;
}
</style>
