<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { checkinApi, routeApi, submissionApi } from '@/api'
import { fmtTime, routeStatusText, routeStatusType, submissionStatusText, submissionStatusType } from '@/utils/format'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activeTab = ref((route.query.tab as string) || 'checkins')
const stats = ref({ submissionTotal: 0, submissionApproved: 0, checkinTotal: 0, workCount: 0 })

const checkins = ref<any[]>([])
const checkinTotal = ref(0)
const checkinPage = ref(1)

const submissions = ref<any[]>([])
const submissionTotal = ref(0)
const submissionPage = ref(1)

const routes = ref<any[]>([])
const routeTotal = ref(0)
const routePage = ref(1)
const size = ref(8)

async function loadStats() {
  stats.value = await checkinApi.stats()
}

async function loadCheckins() {
  const data = await checkinApi.mine({ page: checkinPage.value, size: size.value })
  checkins.value = data.list
  checkinTotal.value = data.total
}

async function loadSubmissions() {
  const data = await submissionApi.mine({ page: submissionPage.value, size: size.value })
  submissions.value = data.list
  submissionTotal.value = data.total
}

async function loadRoutes() {
  const data = await routeApi.mine({ page: routePage.value, size: size.value })
  routes.value = data.list
  routeTotal.value = data.total
}

async function removeCheckin(row: any) {
  await ElMessageBox.confirm('删除后该次打卡不再计入路线进度，确定删除？', '删除打卡', { type: 'warning' })
  await checkinApi.remove(row.id)
  ElMessage.success('打卡记录已删除')
  await Promise.all([loadCheckins(), loadStats()])
}

async function withdrawSubmission(row: any) {
  await ElMessageBox.confirm('撤回后该投稿不再进入审核队列，确定撤回？', '撤回投稿', { type: 'warning' })
  await submissionApi.withdraw(row.id)
  ElMessage.success('已撤回')
  await loadSubmissions()
}

async function submitRoute(row: any) {
  await routeApi.submitDraft(row.id)
  ElMessage.success('已提交审核')
  await loadRoutes()
}

async function withdrawRoute(row: any) {
  await ElMessageBox.confirm('撤回后管理员将看不到这条路线，确定撤回？', '撤回路线', { type: 'warning' })
  await routeApi.withdrawDraft(row.id)
  ElMessage.success('已撤回')
  await loadRoutes()
}

function progressText(row: any) {
  if (!row.progress) return '-'
  return `${row.progress.completed} / ${row.progress.total}`
}

onMounted(async () => {
  await Promise.all([loadStats(), loadCheckins(), loadSubmissions(), loadRoutes()])
})
</script>

<template>
  <div class="sw-container">
    <section class="sw-card user-card">
      <div class="user-info">
        <div class="avatar">{{ userStore.profile?.username?.slice(0, 1).toUpperCase() }}</div>
        <div>
          <h2>{{ userStore.profile?.username }}</h2>
          <p class="sw-muted">{{ userStore.profile?.email }}</p>
          <span class="sw-tag">{{ userStore.profile?.role === 'ADMIN' ? '管理员' : '书友' }}</span>
        </div>
      </div>
      <div class="stat-grid">
        <div class="stat">
          <b>{{ stats.checkinTotal }}</b>
          <span>打卡次数</span>
        </div>
        <div class="stat">
          <b>{{ stats.workCount }}</b>
          <span>走过的作品</span>
        </div>
        <div class="stat">
          <b>{{ stats.submissionTotal }}</b>
          <span>投稿总数</span>
        </div>
        <div class="stat">
          <b>{{ stats.submissionApproved }}</b>
          <span>投稿通过</span>
        </div>
      </div>
    </section>

    <el-tabs v-model="activeTab" class="tabs">
      <el-tab-pane label="我的打卡" name="checkins">
        <el-table :data="checkins" style="width: 100%">
          <el-table-column label="点位" min-width="160">
            <template #default="{ row }">{{ row.locationName }}</template>
          </el-table-column>
          <el-table-column label="作品" min-width="150">
            <template #default="{ row }">{{ row.workTitle || '-' }}</template>
          </el-table-column>
          <el-table-column label="感想" min-width="220">
            <template #default="{ row }">{{ row.content || '-' }}</template>
          </el-table-column>
          <el-table-column label="打卡时间" width="160">
            <template #default="{ row }">{{ fmtTime(row.checkinTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="150">
            <template #default="{ row }">
              <el-button text type="primary" @click="router.push({ name: 'location-detail', params: { id: row.locationId } })">
                去点位
              </el-button>
              <el-button text type="danger" @click="removeCheckin(row)">删除</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <div class="sw-empty">还没有打卡记录，去点位页看看吧</div>
          </template>
        </el-table>
        <el-pagination
          v-if="checkinTotal > size"
          class="pager"
          layout="prev, pager, next"
          :total="checkinTotal"
          :page-size="size"
          :current-page="checkinPage"
          @current-change="(p: number) => { checkinPage = p; loadCheckins() }"
        />
      </el-tab-pane>

      <el-tab-pane label="我的投稿" name="submissions">
        <el-table :data="submissions" style="width: 100%">
          <el-table-column prop="name" label="点位名称" min-width="150" />
          <el-table-column prop="workTitle" label="所属作品" min-width="150" />
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <el-tag :type="submissionStatusType(row.status) as any" effect="plain">
                {{ submissionStatusText[row.status] }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="reviewComment" label="审核意见" min-width="200">
            <template #default="{ row }">{{ row.reviewComment || '-' }}</template>
          </el-table-column>
          <el-table-column label="提交时间" width="160">
            <template #default="{ row }">{{ fmtTime(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="120">
            <template #default="{ row }">
              <el-button v-if="row.status === 0" text type="danger" @click="withdrawSubmission(row)">
                撤回
              </el-button>
              <span v-else class="sw-muted">-</span>
            </template>
          </el-table-column>
          <template #empty>
            <div class="sw-empty">还没有投稿，去投稿一个点位吧</div>
          </template>
        </el-table>
        <el-pagination
          v-if="submissionTotal > size"
          class="pager"
          layout="prev, pager, next"
          :total="submissionTotal"
          :page-size="size"
          :current-page="submissionPage"
          @current-change="(p: number) => { submissionPage = p; loadSubmissions() }"
        />
      </el-tab-pane>

      <el-tab-pane label="我的路线" name="routes">
        <div class="route-head">
          <span class="sw-muted">这里只展示你创建的路线，进度按你已打卡的成员点位汇总</span>
          <el-button type="primary" size="small" @click="router.push({ name: 'route-new' })">创建路线</el-button>
        </div>
        <div v-if="routes.length" class="route-list">
          <div v-for="row in routes" :key="row.id" class="sw-card route-item">
            <div class="route-main">
              <div class="route-title-line">
                <b>{{ row.name }}</b>
                <el-tag :type="routeStatusType(row.status) as any" effect="plain" size="small">
                  {{ routeStatusText[row.status] }}
                </el-tag>
              </div>
              <p class="sw-muted">《{{ row.workTitle }}》 · {{ row.stopCount }} 站</p>
              <p v-if="row.reviewComment" class="review-comment">审核意见：{{ row.reviewComment }}</p>
              <p class="progress-text">完成度：{{ progressText(row) }}</p>
            </div>
            <div class="route-actions">
              <el-button text type="primary" @click="router.push({ name: 'route-detail', params: { id: row.id } })">
                查看
              </el-button>
              <el-button
                v-if="[0, 3, 4].includes(row.status)"
                text
                type="success"
                @click="submitRoute(row)"
              >
                提交审核
              </el-button>
              <el-button v-if="row.status === 1" text type="danger" @click="withdrawRoute(row)">撤回</el-button>
            </div>
          </div>
        </div>
        <div v-else class="sw-empty">还没有创建路线</div>
        <el-pagination
          v-if="routeTotal > size"
          class="pager"
          layout="prev, pager, next"
          :total="routeTotal"
          :page-size="size"
          :current-page="routePage"
          @current-change="(p: number) => { routePage = p; loadRoutes() }"
        />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<style scoped>
.user-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 30px;
  flex-wrap: wrap;
}

.user-info {
  display: flex;
  gap: 16px;
  align-items: center;
}

.avatar {
  width: 58px;
  height: 58px;
  border-radius: 16px;
  background: var(--sw-green);
  color: #f7f2e7;
  font-size: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.user-info h2 {
  margin: 0 0 4px;
  font-size: 20px;
}

.user-info p {
  margin: 0 0 6px;
}

.stat-grid {
  display: flex;
  gap: 34px;
}

.stat {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.stat b {
  font-size: 24px;
  color: var(--sw-green);
}

.stat span {
  font-size: 12px;
  color: var(--sw-ink-light);
}

.tabs {
  margin-top: 22px;
}

.pager {
  margin-top: 16px;
  justify-content: center;
}

.route-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.route-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  margin-bottom: 12px;
}

.route-title-line {
  display: flex;
  gap: 10px;
  align-items: center;
}

.route-title-line b {
  font-size: 16px;
}

.review-comment {
  color: var(--sw-clay);
  font-size: 13px;
  margin: 6px 0;
}

.progress-text {
  margin: 6px 0 0;
  font-size: 13px;
  color: var(--sw-green);
}

.route-actions {
  display: flex;
  align-items: center;
}
</style>
