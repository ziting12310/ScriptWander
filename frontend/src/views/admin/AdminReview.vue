<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { reviewApi } from '@/api'
import { fmtTime, submissionStatusText, submissionStatusType } from '@/utils/format'

const activeTab = ref('submissions')

const list = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const status = ref(0)
const loading = ref(false)
const selection = ref<any[]>([])

const detailVisible = ref(false)
const detail = ref<any>(null)

const commentDialog = reactive({ visible: false, action: 'approve', single: null as any, comment: '' })
const batchDialog = reactive({ visible: false, action: 'approve', comment: '' })

const routeList = ref<any[]>([])
const routeTotal = ref(0)
const routePage = ref(1)
const routeLoading = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await reviewApi.submissions({ status: status.value, page: page.value, size: size.value })
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function loadRoutes() {
  routeLoading.value = true
  try {
    const data = await reviewApi.pendingRoutes({ page: routePage.value, size: size.value })
    routeList.value = data.list
    routeTotal.value = data.total
  } finally {
    routeLoading.value = false
  }
}

async function openDetail(row: any) {
  detail.value = await reviewApi.submissionDetail(row.id)
  detailVisible.value = true
}

function openComment(action: string, row: any) {
  commentDialog.action = action
  commentDialog.single = row
  commentDialog.comment = ''
  commentDialog.visible = true
}

async function submitComment() {
  if (commentDialog.action === 'reject' && !commentDialog.comment.trim()) {
    ElMessage.warning('拒绝时必须填写审核意见')
    return
  }
  const row = commentDialog.single
  if (commentDialog.action === 'approve') {
    await reviewApi.approve(row.id, commentDialog.comment || undefined)
    ElMessage.success('已通过，点位已生成')
  } else {
    await reviewApi.reject(row.id, commentDialog.comment)
    ElMessage.success('已拒绝')
  }
  commentDialog.visible = false
  await load()
}

function openBatch(action: string) {
  if (!selection.value.length) {
    ElMessage.warning('请先选择记录')
    return
  }
  batchDialog.action = action
  batchDialog.comment = ''
  batchDialog.visible = true
}

async function submitBatch() {
  if (batchDialog.action === 'reject' && !batchDialog.comment.trim()) {
    ElMessage.warning('拒绝时必须填写审核意见')
    return
  }
  const ids = selection.value.map((item) => item.id)
  const result = await reviewApi.batch(ids, batchDialog.action, batchDialog.comment || undefined)
  batchDialog.visible = false
  ElMessage.success(`成功 ${result.successCount} 条，失败 ${result.failIds.length} 条`)
  await load()
}

async function approveRoute(row: any) {
  await ElMessageBox.confirm(`确认通过路线「${row.name}」？`, '路线审核', { type: 'warning' })
  await reviewApi.approveRoute(row.id)
  ElMessage.success('路线已发布')
  await loadRoutes()
}

async function rejectRoute(row: any) {
  const { value } = await ElMessageBox.prompt('请填写拒绝原因', '拒绝路线', {
    inputPlaceholder: '例如：成员点位顺序与书中描写不一致'
  })
  await reviewApi.rejectRoute(row.id, value)
  ElMessage.success('已拒绝')
  await loadRoutes()
}

onMounted(async () => {
  await Promise.all([load(), loadRoutes()])
})
</script>

<template>
  <div>
    <div class="admin-title">
      <h2>审核中心</h2>
      <span class="sw-muted">投稿审核通过后自动生成上线点位</span>
    </div>

    <el-tabs v-model="activeTab">
      <el-tab-pane label="投稿审核" name="submissions">
        <div class="toolbar">
          <el-select v-model="status" style="width: 150px" @change="() => { page = 1; load() }">
            <el-option label="待审核" :value="0" />
            <el-option label="已通过" :value="1" />
            <el-option label="已拒绝" :value="2" />
            <el-option label="已撤回" :value="3" />
          </el-select>
          <el-button type="success" plain @click="openBatch('approve')">批量通过</el-button>
          <el-button type="danger" plain @click="openBatch('reject')">批量拒绝</el-button>
        </div>

        <el-table
          v-loading="loading"
          :data="list"
          style="width: 100%"
          @selection-change="(rows: any[]) => (selection = rows)"
        >
          <el-table-column type="selection" width="46" :selectable="(row: any) => row.status === 0" />
          <el-table-column prop="name" label="点位名称" min-width="150" />
          <el-table-column prop="workTitle" label="所属作品" min-width="140" />
          <el-table-column prop="submitterName" label="投稿人" width="120" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="submissionStatusType(row.status) as any" effect="plain">
                {{ submissionStatusText[row.status] }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="提交时间" width="160">
            <template #default="{ row }">{{ fmtTime(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="220">
            <template #default="{ row }">
              <el-button text type="primary" @click="openDetail(row)">详情</el-button>
              <template v-if="row.status === 0">
                <el-button text type="success" @click="openComment('approve', row)">通过</el-button>
                <el-button text type="danger" @click="openComment('reject', row)">拒绝</el-button>
              </template>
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
      </el-tab-pane>

      <el-tab-pane label="路线审核" name="routes">
        <el-table v-loading="routeLoading" :data="routeList" style="width: 100%">
          <el-table-column prop="name" label="路线名称" min-width="180" />
          <el-table-column prop="workTitle" label="所属作品" min-width="140" />
          <el-table-column prop="creatorName" label="创建人" width="120" />
          <el-table-column prop="stopCount" label="站数" width="80" />
          <el-table-column label="提交时间" width="160">
            <template #default="{ row }">{{ fmtTime(row.updatedAt || row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="170">
            <template #default="{ row }">
              <el-button text type="success" @click="approveRoute(row)">通过</el-button>
              <el-button text type="danger" @click="rejectRoute(row)">拒绝</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <div class="sw-empty">暂无待审核的自建路线</div>
          </template>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-drawer v-model="detailVisible" title="投稿详情" size="480px">
      <template v-if="detail">
        <p class="field"><span>点位名称</span>{{ detail.name }}</p>
        <p class="field"><span>所属作品</span>{{ detail.workTitle }}</p>
        <p class="field"><span>投稿人</span>{{ detail.submitterName }}</p>
        <p class="field">
          <span>坐标</span>{{ Number(detail.latitude).toFixed(6) }}, {{ Number(detail.longitude).toFixed(6) }}
        </p>
        <p class="field"><span>投稿理由</span>{{ detail.reason }}</p>
        <p class="field"><span>点位描述</span>{{ detail.description || '-' }}</p>
        <p class="field"><span>图片</span></p>
        <div class="images">
          <el-image
            v-for="(img, index) in detail.images"
            :key="index"
            :src="img"
            class="image"
            fit="cover"
            :preview-src-list="detail.images"
            preview-teleported
          />
        </div>
        <p class="field"><span>相似点位</span></p>
        <el-empty v-if="!detail.similar?.length" description="未发现相似点位" :image-size="60" />
        <ul v-else class="similar">
          <li v-for="item in detail.similar" :key="item.id">
            {{ item.name }} · 距离 {{ item.distance }} 米
          </li>
        </ul>
      </template>
    </el-drawer>

    <el-dialog v-model="commentDialog.visible" :title="commentDialog.action === 'approve' ? '审核通过' : '审核拒绝'" width="460px">
      <el-input
        v-model="commentDialog.comment"
        type="textarea"
        :rows="4"
        maxlength="500"
        show-word-limit
        :placeholder="commentDialog.action === 'reject' ? '必须填写拒绝原因' : '审核意见（可选）'"
      />
      <template #footer>
        <el-button @click="commentDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="submitComment">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="batchDialog.visible" :title="batchDialog.action === 'approve' ? '批量通过' : '批量拒绝'" width="460px">
      <el-input
        v-model="batchDialog.comment"
        type="textarea"
        :rows="4"
        maxlength="500"
        show-word-limit
        :placeholder="batchDialog.action === 'reject' ? '必须填写拒绝原因' : '审核意见（可选）'"
      />
      <template #footer>
        <el-button @click="batchDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="submitBatch">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 14px;
}

.pager {
  margin-top: 16px;
  justify-content: center;
}

.field {
  display: flex;
  gap: 12px;
  font-size: 14px;
  line-height: 1.8;
}

.field span {
  flex: 0 0 70px;
  color: var(--sw-ink-light);
}

.images {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 10px;
}

.image {
  width: 104px;
  height: 104px;
  border-radius: 8px;
}

.similar {
  padding-left: 18px;
  color: var(--sw-clay);
  font-size: 13px;
}
</style>
