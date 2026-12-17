<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { locationApi } from '@/api'
import { sourceTypeText } from '@/utils/format'

const list = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')
const status = ref<number | undefined>(undefined)
const loading = ref(false)

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const saving = ref(false)
const form = reactive({ name: '', latitude: 0, longitude: 0, description: '', coverUrl: '' })

async function load() {
  loading.value = true
  try {
    const data = await locationApi.adminPage({
      keyword: keyword.value || undefined,
      status: status.value,
      page: page.value,
      size: size.value
    })
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function openEdit(row: any) {
  editingId.value = row.id
  Object.assign(form, {
    name: row.name,
    latitude: Number(row.latitude),
    longitude: Number(row.longitude),
    description: row.description || '',
    coverUrl: row.coverUrl || ''
  })
  dialogVisible.value = true
}

async function save() {
  if (!form.name.trim()) {
    ElMessage.warning('点位名称不能为空')
    return
  }
  saving.value = true
  try {
    await locationApi.update(editingId.value as number, { ...form })
    ElMessage.success('已保存')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row: any) {
  const next = row.status === 1 ? 0 : 1
  await ElMessageBox.confirm(
    next === 1 ? `确认上线「${row.name}」？` : `下架后该点位会从路线进度分母中剔除，确认下架「${row.name}」？`,
    '状态变更',
    { type: 'warning' }
  )
  await locationApi.changeStatus(row.id, next)
  ElMessage.success('状态已更新')
  await load()
}

async function markOfficial(row: any) {
  await ElMessageBox.confirm(`将「${row.name}」标记为官方点位？`, '标记官方', { type: 'warning' })
  await locationApi.markOfficial(row.id)
  ElMessage.success('已标记为官方点位')
  await load()
}

onMounted(load)
</script>

<template>
  <div>
    <div class="admin-title">
      <h2>点位管理</h2>
      <span class="sw-muted">点位由投稿审核自动生成，可修正信息与上下架</span>
    </div>

    <div class="toolbar">
      <el-input v-model="keyword" placeholder="搜索点位名称" clearable style="width: 220px" @keyup.enter="load" />
      <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px" @change="load">
        <el-option label="上线" :value="1" />
        <el-option label="下架" :value="0" />
      </el-select>
      <el-button @click="load">查询</el-button>
    </div>

    <el-table v-loading="loading" :data="list" style="width: 100%">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="name" label="点位名称" min-width="150" />
      <el-table-column label="坐标" width="200">
        <template #default="{ row }">
          {{ Number(row.latitude).toFixed(5) }}, {{ Number(row.longitude).toFixed(5) }}
        </template>
      </el-table-column>
      <el-table-column prop="checkinCount" label="打卡数" width="90" />
      <el-table-column label="来源" width="110">
        <template #default="{ row }">
          <el-tag :type="row.sourceType === 2 ? 'success' : 'warning'" effect="plain" size="small">
            {{ sourceTypeText(row.sourceType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain">
            {{ row.status === 1 ? '上线' : '下架' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="230">
        <template #default="{ row }">
          <el-button text type="primary" @click="openEdit(row)">修正</el-button>
          <el-button text :type="row.status === 1 ? 'danger' : 'success'" @click="toggleStatus(row)">
            {{ row.status === 1 ? '下架' : '上线' }}
          </el-button>
          <el-button v-if="row.sourceType !== 2" text type="warning" @click="markOfficial(row)">标记官方</el-button>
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

    <el-dialog v-model="dialogVisible" title="修正点位信息" width="520px">
      <el-form label-width="80px">
        <el-form-item label="名称" required>
          <el-input v-model="form.name" maxlength="60" />
        </el-form-item>
        <el-form-item label="纬度" required>
          <el-input-number v-model="form.latitude" :precision="6" :step="0.0001" :controls="false" />
        </el-form-item>
        <el-form-item label="经度" required>
          <el-input-number v-model="form.longitude" :precision="6" :step="0.0001" :controls="false" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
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
