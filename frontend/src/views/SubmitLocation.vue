<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fileApi, submissionApi, workApi } from '@/api'

const route = useRoute()
const router = useRouter()

const works = ref<any[]>([])
const images = ref<string[]>([])
const submitting = ref(false)
const idempotencyKey = ref<string>(crypto.randomUUID())

const form = reactive({
  workId: route.query.workId ? Number(route.query.workId) : undefined,
  name: '',
  latitude: undefined as number | undefined,
  longitude: undefined as number | undefined,
  reason: '',
  description: ''
})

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

async function submit() {
  if (!form.workId) return ElMessage.warning('请选择所属作品')
  if (!form.name.trim()) return ElMessage.warning('请填写点位名称')
  if (form.latitude == null || form.longitude == null) return ElMessage.warning('请填写经纬度')
  if (!form.reason.trim()) return ElMessage.warning('请填写投稿理由')
  if (!images.value.length) return ElMessage.warning('请至少上传 1 张佐证图片')

  submitting.value = true
  try {
    await submissionApi.create(
      {
        workId: form.workId,
        name: form.name.trim(),
        latitude: form.latitude,
        longitude: form.longitude,
        reason: form.reason.trim(),
        description: form.description || undefined,
        images: images.value
      },
      idempotencyKey.value
    )
    ElMessage.success('投稿已提交，审核通过后会生成点位')
    router.push({ name: 'profile', query: { tab: 'submissions' } })
  } catch {
    // 失败提示已由请求拦截器统一给出；重置幂等键便于用户修正后重试
    idempotencyKey.value = crypto.randomUUID()
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  works.value = (await workApi.page({ page: 1, size: 50 })).list
})
</script>

<template>
  <div class="sw-container">
    <div class="sw-section-title">
      <h2>投稿一个实景点位</h2>
      <span>需提供坐标、投稿理由与 1~5 张佐证图片，管理员审核通过后生成点位</span>
    </div>
    <section class="sw-card">
      <el-form label-width="90px">
        <el-form-item label="所属作品" required>
          <el-select v-model="form.workId" placeholder="选择作品" style="width: 260px">
            <el-option v-for="work in works" :key="work.id" :label="work.title" :value="work.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="点位名称" required>
          <el-input v-model="form.name" maxlength="60" placeholder="例如：老城茶馆" />
        </el-form-item>
        <el-form-item label="经纬度" required>
          <div class="coord-row">
            <el-input-number v-model="form.latitude" :precision="6" :step="0.0001" :controls="false" placeholder="纬度" />
            <el-input-number v-model="form.longitude" :precision="6" :step="0.0001" :controls="false" placeholder="经度" />
            <span class="sw-muted">例如 30.259600 / 120.130200</span>
          </div>
        </el-form-item>
        <el-form-item label="投稿理由" required>
          <el-input
            v-model="form.reason"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="说明书中哪一段情节对应这个地点"
          />
        </el-form-item>
        <el-form-item label="点位描述">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="现场环境、交通提示等（可选）" />
        </el-form-item>
        <el-form-item label="佐证图片" required>
          <el-upload
            list-type="picture-card"
            :limit="5"
            accept="image/jpeg,image/png,image/webp"
            :http-request="uploadImage"
            :on-remove="handleRemove"
          >
            <span class="upload-plus">+</span>
          </el-upload>
        </el-form-item>
      </el-form>
      <div class="actions">
        <el-button type="primary" :loading="submitting" @click="submit">提交投稿</el-button>
        <span class="sw-muted">疑似重复点位会被拦截并提示相似结果</span>
      </div>
    </section>
  </div>
</template>

<style scoped>
.coord-row {
  display: flex;
  gap: 12px;
  align-items: center;
}

.upload-plus {
  font-size: 26px;
  color: #9aa79a;
}

.actions {
  display: flex;
  align-items: center;
  gap: 14px;
  padding-left: 90px;
}
</style>
