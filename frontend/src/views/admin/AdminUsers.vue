<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { userApi } from '@/api'
import { fmtTime, submissionStatusText } from '@/utils/format'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const list = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')
const status = ref<number | undefined>(undefined)
const loading = ref(false)

const drawerVisible = ref(false)
const currentUser = ref<any>(null)
const recordType = ref('checkin')
const records = ref<any[]>([])
const recordTotal = ref(0)
const recordPage = ref(1)
const recordLoading = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await userApi.page({ keyword: keyword.value || undefined, status: status.value, page: page.value, size: size.value })
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function toggleStatus(row: any) {
  const next = row.status === 1 ? 0 : 1
  await ElMessageBox.confirm(
    next === 0 ? `封禁后「${row.username}」的登录态会立即失效，确认封禁？` : `确认解禁「${row.username}」？`,
    '账号状态',
    { type: 'warning' }
  )
  await userApi.changeStatus(row.id, next)
  ElMessage.success('状态已更新')
  await load()
}

async function openRecords(row: any) {
  currentUser.value = row
  recordType.value = 'checkin'
  recordPage.value = 1
  drawerVisible.value = true
  await loadRecords()
}

async function loadRecords() {
  recordLoading.value = true
  try {
    const data = await userApi.records(currentUser.value.id, { type: recordType.value, page: recordPage.value, size: 8 })
    records.value = data.list
    recordTotal.value = data.total
  } finally {
    recordLoading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="admin-title">
      <h2>用户管理</h2>
      <span class="sw-muted">封禁后该用户的 token 立即失效</span>
    </div>

    <div class="toolbar">
      <el-input v-model="keyword" placeholder="搜索用户名或邮箱" clearable style="width: 240px" @keyup.enter="load" />
      <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px" @change="load">
        <el-option label="正常" :value="1" />
        <el-option label="封禁" :value="0" />
      </el-select>
      <el-button @click="load">查询</el-button>
    </div>

    <el-table v-loading="loading" :data="list" style="width: 100%">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="username" label="用户名" min-width="140" />
      <el-table-column prop="email" label="邮箱" min-width="200" />
      <el-table-column label="角色" width="110">
        <template #default="{ row }">
          <el-tag :type="row.role === 'ADMIN' ? 'success' : 'info'" effect="plain" size="small">
            {{ row.role === 'ADMIN' ? '管理员' : '书友' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'" effect="plain">
            {{ row.status === 1 ? '正常' : '封禁' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="注册时间" width="160">
        <template #default="{ row }">{{ fmtTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="最近登录" width="160">
        <template #default="{ row }">{{ fmtTime(row.lastLoginAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="190">
        <template #default="{ row }">
          <el-button text type="primary" @click="openRecords(row)">记录</el-button>
          <el-button
            v-if="row.id !== userStore.profile?.id"
            text
            :type="row.status === 1 ? 'danger' : 'success'"
            @click="toggleStatus(row)"
          >
            {{ row.status === 1 ? '封禁' : '解禁' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-if="total > size"
      class="pager"
      layout="prev, pager, next"
      :total="total"
      :page-size="size"
      :current-page="page"
      @current-change="(p: number) => { page = p; load() }"
    />

    <el-drawer v-model="drawerVisible" :title="`${currentUser?.username} 的行为记录`" size="520px">
      <el-radio-group v-model="recordType" style="margin-bottom: 14px" @change="() => { recordPage = 1; loadRecords() }">
        <el-radio-button label="checkin">打卡记录</el-radio-button>
        <el-radio-button label="submission">投稿记录</el-radio-button>
      </el-radio-group>

      <el-table v-loading="recordLoading" :data="records" size="small">
        <template v-if="recordType === 'checkin'">
          <el-table-column prop="locationName" label="点位" min-width="140" />
          <el-table-column prop="content" label="感想" min-width="160" />
          <el-table-column label="时间" width="150">
            <template #default="{ row }">{{ fmtTime(row.checkinTime) }}</template>
          </el-table-column>
        </template>
        <template v-else>
          <el-table-column prop="name" label="点位名称" min-width="140" />
          <el-table-column prop="workTitle" label="作品" min-width="120" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">{{ submissionStatusText[row.status] }}</template>
          </el-table-column>
          <el-table-column label="时间" width="150">
            <template #default="{ row }">{{ fmtTime(row.createdAt) }}</template>
          </el-table-column>
        </template>
        <template #empty>
          <div class="sw-empty">暂无记录</div>
        </template>
      </el-table>

      <el-pagination
        v-if="recordTotal > 8"
        class="pager"
        layout="prev, pager, next"
        :total="recordTotal"
        :page-size="8"
        :current-page="recordPage"
        @current-change="(p: number) => { recordPage = p; loadRecords() }"
      />
    </el-drawer>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}

.pager {
  margin-top: 16px;
  justify-content: center;
}
</style>
