<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { locationApi, workApi, type RoutePayload } from '@/api'

/**
 * 路线表单：名称 / 所属作品 / 简介 + 有序成员点位
 * 成员仅能选已上线点位，顺序由上下移动决定，重复点位会被前端拦截
 */
const props = defineProps<{
  initial?: any
  submitText?: string
  publishText?: string
  submitting?: boolean
}>()

const emit = defineEmits<{ (e: 'submit', payload: RoutePayload, mode: 'save' | 'publish'): void }>()

const works = ref<any[]>([])
const locations = ref<any[]>([])
const selected = ref<Array<{ locationId: number; name: string; note: string }>>([])
const loadingLocations = ref(false)

const form = reactive({
  name: '',
  workId: undefined as number | undefined,
  summary: ''
})

function isSelected(id: number) {
  return selected.value.some((item) => item.locationId === id)
}

function toggle(location: any) {
  const index = selected.value.findIndex((item) => item.locationId === location.id)
  if (index >= 0) {
    selected.value.splice(index, 1)
    return
  }
  selected.value.push({ locationId: location.id, name: location.name, note: '' })
}

function move(index: number, offset: number) {
  const target = index + offset
  if (target < 0 || target >= selected.value.length) return
  const list = selected.value
  const temp = list[index]
  list[index] = list[target]
  list[target] = temp
}

function remove(index: number) {
  selected.value.splice(index, 1)
}

async function loadLocations(workId: number) {
  loadingLocations.value = true
  try {
    locations.value = (await locationApi.page({ workId, page: 1, size: 50 })).list
  } finally {
    loadingLocations.value = false
  }
}

function handleWorkChange(value: number) {
  selected.value = []
  if (value) loadLocations(value)
}

function submit(mode: 'save' | 'publish' = 'save') {
  if (!form.name.trim()) {
    ElMessage.warning('请填写路线名称')
    return
  }
  if (!form.workId) {
    ElMessage.warning('请选择所属作品')
    return
  }
  if (selected.value.length < 2) {
    ElMessage.warning('路线至少需要 2 个点位')
    return
  }
  emit('submit', {
    name: form.name.trim(),
    workId: form.workId,
    summary: form.summary || undefined,
    stops: selected.value.map((item, index) => ({
      locationId: item.locationId,
      order: index + 1,
      note: item.note || undefined
    }))
  }, mode)
}

onMounted(async () => {
  works.value = (await workApi.page({ page: 1, size: 50 })).list
  if (props.initial) {
    form.name = props.initial.name || ''
    form.workId = props.initial.workId
    form.summary = props.initial.summary || ''
    if (form.workId) {
      await loadLocations(form.workId)
    }
    if (props.initial.stops?.length) {
      selected.value = props.initial.stops.map((stop: any) => ({
        locationId: stop.locationId,
        name: stop.name,
        note: stop.note || ''
      }))
    }
  }
})

watch(
  () => props.initial,
  (value) => {
    if (!value) return
    form.name = value.name || ''
    form.workId = value.workId
    form.summary = value.summary || ''
  }
)
</script>

<template>
  <div>
    <el-form label-width="90px">
      <el-form-item label="路线名称" required>
        <el-input v-model="form.name" maxlength="60" placeholder="例如：西湖夜读线" />
      </el-form-item>
      <el-form-item label="所属作品" required>
        <el-select v-model="form.workId" placeholder="选择作品" style="width: 260px" @change="handleWorkChange">
          <el-option v-for="work in works" :key="work.id" :label="work.title" :value="work.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="路线简介">
        <el-input
          v-model="form.summary"
          type="textarea"
          :rows="3"
          maxlength="200"
          show-word-limit
          placeholder="用一两句话说明这条线怎么走、适合什么时候去"
        />
      </el-form-item>
    </el-form>

    <div class="picker">
      <div class="picker-col">
        <p class="col-title">可选点位（仅已上线）</p>
        <el-empty v-if="!form.workId" description="请先选择作品" :image-size="70" />
        <div v-else v-loading="loadingLocations" class="loc-pool">
          <div
            v-for="location in locations"
            :key="location.id"
            class="pool-item"
            :class="{ picked: isSelected(location.id) }"
            @click="toggle(location)"
          >
            <span>{{ location.name }}</span>
            <span class="sw-muted">{{ location.checkinCount }} 次</span>
          </div>
          <div v-if="!locations.length && !loadingLocations" class="sw-empty">该作品暂无上线点位</div>
        </div>
      </div>

      <div class="picker-col">
        <p class="col-title">已选站点（顺序即路线顺序）</p>
        <div v-if="!selected.length" class="sw-empty">点击左侧点位加入路线</div>
        <div v-for="(item, index) in selected" :key="item.locationId" class="picked-item">
          <span class="picked-index">{{ index + 1 }}</span>
          <div class="picked-body">
            <b>{{ item.name }}</b>
            <el-input v-model="item.note" size="small" maxlength="60" placeholder="该站备注（可选）" />
          </div>
          <div class="picked-actions">
            <el-button text size="small" :disabled="index === 0" @click="move(index, -1)">上移</el-button>
            <el-button
              text
              size="small"
              :disabled="index === selected.length - 1"
              @click="move(index, 1)"
            >
              下移
            </el-button>
            <el-button text size="small" type="danger" @click="remove(index)">移除</el-button>
          </div>
        </div>
        <p class="sw-muted" style="margin-top: 12px">有效成员少于 2 个时无法提交发布</p>
      </div>
    </div>

    <div class="form-actions">
      <el-button type="primary" :loading="submitting" @click="submit('save')">
        {{ submitText || '保存' }}
      </el-button>
      <el-button v-if="publishText" :loading="submitting" @click="submit('publish')">
        {{ publishText }}
      </el-button>
    </div>
  </div>
</template>

<style scoped>
.picker {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
  margin-top: 8px;
}

.col-title {
  margin: 0 0 10px;
  font-size: 13px;
  color: var(--sw-ink-light);
}

.loc-pool {
  border: 1px solid var(--sw-border);
  border-radius: 12px;
  padding: 8px;
  min-height: 200px;
  max-height: 340px;
  overflow: auto;
  background: var(--sw-card);
}

.pool-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 9px 12px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 14px;
}

.pool-item:hover {
  background: var(--sw-paper-deep);
}

.pool-item.picked {
  background: rgba(79, 111, 91, 0.12);
  color: var(--sw-green);
  font-weight: 600;
}

.picked-item {
  display: flex;
  gap: 10px;
  align-items: center;
  padding: 10px;
  border: 1px solid var(--sw-border);
  border-radius: 10px;
  margin-bottom: 8px;
  background: var(--sw-card);
}

.picked-index {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background: var(--sw-green);
  color: #fff;
  font-size: 13px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 26px;
}

.picked-body {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 0;
}

.picked-actions {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.form-actions {
  margin-top: 20px;
  display: flex;
  gap: 12px;
}
</style>
