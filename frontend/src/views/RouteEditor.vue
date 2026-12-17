<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { routeApi, type RoutePayload } from '@/api'
import RouteForm from '@/components/RouteForm.vue'

const router = useRouter()
const submitting = ref(false)

async function save(payload: RoutePayload, mode: 'save' | 'publish') {
  submitting.value = true
  try {
    const created = await routeApi.createDraft(payload)
    if (mode === 'publish') {
      try {
        await routeApi.submitDraft(created.id)
        ElMessage.success('路线已提交审核')
      } catch {
        ElMessage.warning('草稿已保存，但有效成员不足 2 个，暂不能提交审核')
      }
    } else {
      ElMessage.success('草稿已保存')
    }
    router.push({ name: 'profile', query: { tab: 'routes' } })
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="sw-container">
    <div class="sw-section-title">
      <h2>创建我的路线</h2>
      <span>先保存草稿，再提交审核；有效成员需 ≥ 2 个</span>
    </div>
    <section class="sw-card">
      <RouteForm
        submit-text="保存草稿"
        publish-text="保存并提交审核"
        :submitting="submitting"
        @submit="save"
      />
    </section>
  </div>
</template>
