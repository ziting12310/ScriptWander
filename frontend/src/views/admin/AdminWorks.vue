<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { workApi } from '@/api'

const list = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')
const status = ref<number | undefined>(undefined)
const loading = ref(false)

const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({ title: '', author: '', summary: '', coverUrl: '' })
const saving = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await workApi.adminPage({ keyword: keyword.value || undefined, status: status.value, page: page.value, size: size.value })
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { title: '', author: '', summary: '', coverUrl: '' })
  dialogVisible.value = true
}

function openEdit(row: any) {
  editingId.value = row.id
  Object.assign(form, { title: row.title, author: row.author, summary: row.summary, coverUrl: row.coverUrl })
  dialogVisible.value = true
}

async function save() {
  if (!form.title.trim() || !form.author.trim()) {
    ElMessage.warning('书名与作者不能为空')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await workApi.update(editingId.value, { ...form })
      ElMessage.success('已保存')
    } else {
      await workApi.create({ ...form })
      ElMessage.success('已新增作品')
    }
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row: any) {
  const next = row.status === 1 ? 0 : 1
  await ElMessageBox.confirm(
    next === 1 ? `确认上架《${row.title}》？` : `下架后用户端不可见，确认下架《${row.title}》？`,
    '状态变更',
    { type: 'warning' }
  )
  await workApi.changeStatus(row.id, next)
  ElMessage.success('状态已更新')
  await load()
}

onMounted(load)
</script>

<template>
  <div>
    <div class="admin-title">
      <h2>作品管理</h2>
      <el-button type="primary" @click="openCreate">新增作品</el-button>
    </div>

    <div class="toolbar">
      <el-input v-model="keyword" placeholder="搜索书名或作者" clearable style="width: 220px" @keyup.enter="load" />
      <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px" @change="load">
        <el-option label="上线" :value="1" />
        <el-option label="下架" :value="0" />
      </el-select>
      <el-button @click="load">查询</el-button>
    </div>

    <el-table v-loading="loading" :data="list" style="width: 100%">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="title" label="书名" min-width="160" />
      <el-table-column prop="author" label="作者" width="120" />
      <el-table-column prop="locationCount" label="点位数" width="90" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain">
            {{ row.status === 1 ? '上线' : '下架' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180">
        <template #default="{ row }">
          <el-button text type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button text :type="row.status === 1 ? 'danger' : 'success'" @click="toggleStatus(row)">
            {{ row.status === 1 ? '下架' : '上架' }}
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

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑作品' : '新增作品'" width="520px">
      <el-form label-width="80px">
        <el-form-item label="书名" required>
          <el-input v-model="form.title" maxlength="60" />
        </el-form-item>
        <el-form-item label="作者" required>
          <el-input v-model="form.author" maxlength="40" />
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="form.summary" type="textarea" :rows="4" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="封面地址">
          <el-input v-model="form.coverUrl" placeholder="可选，留空用默认封面" />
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
