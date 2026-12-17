<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { routeApi, type RoutePayload } from '@/api'
import RouteForm from '@/components/RouteForm.vue'
import { routeSourceText, routeStatusText, routeStatusType } from '@/utils/format'

const list = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const status = ref<number | undefined>(undefined)
const loading = ref(false)

const dialogVisible = ref(false)
const editing = ref<any>(null)
const saving = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await routeApi.adminPage({ status: status.value, page: page.value, size: size.value })
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editing.value = null
  dialogVisible.value = true
}

async function openEdit(row: any) {
  const detail = await routeApi.detail(row.id)
  editing.value = detail
  dialogVisible.value = true
}

async function save(payload: RoutePayload) {
  saving.value = true
  try {
    if (editing.value) {
      await routeApi.adminUpdate(editing.value.id, payload)
      ElMessage.success('路线已更新')
    } else {
      await routeApi.adminCreate(payload)
      ElMessage.success('官方路线已创建并发布')
    }
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row: any) {
  const next = row.status === 2 ? 5 : 2
  await ElMessageBox.confirm(
    next === 2 ? `确认发布「${row.name}」？` : `下架后用户端不可见，确认下架「${row.name}」？`,
    '路线状态',
    { type: 'warning' }
  )
  await routeApi.adminChangeStatus(row.id, next)
  ElMessage.success('状态已更新')
  await load()
}

onMounted(load)
</script>

<template>
  <div>
    <div class="admin-title">
      <h2>路线管理</h2>
      <el-button type="primary" @click="openCreate">新增官方路线</el-button>
    </div>

    <div class="toolbar">
      <el-select v-model="status" placeholder="全部状态" clearable style="width: 160px" @change="() => { page = 1; load() }">
        <el-option label="草稿" :value="0" />
        <el-option label="待审核" :value="1" />
        <el-option label="已发布" :value="2" />
        <el-option label="审核拒绝" :value="3" />
        <el-option label="已撤回" :value="4" />
        <el-option label="已下架" :value="5" />
      </el-select>
      <el-button @click="load">查询</el-button>
    </div>

    <el-table v-loading="loading" :data="list" style="width: 100%">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="name" label="路线名称" min-width="180" />
      <el-table-column prop="workTitle" label="所属作品" min-width="140" />
      <el-table-column label="来源" width="110">
        <template #default="{ row }">
          <el-tag :type="row.sourceType === 1 ? 'success' : 'warning'" effect="plain" size="small">
            {{ routeSourceText(row.sourceType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="stopCount" label="站数" width="80" />
      <el-table-column prop="creatorName" label="创建人" width="110" />
      <el-table-column label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="routeStatusType(row.status) as any" effect="plain">
            {{ routeStatusText[row.status] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200">
        <template #default="{ row }">
          <el-button text type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-if="[2, 5].includes(row.status)" text :type="row.status === 2 ? 'danger' : 'success'" @click="toggleStatus(row)">
            {{ row.status === 2 ? '下架' : '发布' }}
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

    <el-dialog
      v-model="dialogVisible"
      :title="editing ? '编辑路线' : '新增官方路线'"
      width="900px"
      destroy-on-close
    >
      <RouteForm
        :initial="editing"
        :submitting="saving"
        :submit-text="editing ? '保存' : '创建并发布'"
        @submit="(payload) => save(payload)"
      />
    </el-dialog>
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
