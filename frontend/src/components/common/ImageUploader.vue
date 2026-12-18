<script setup lang="ts">
/**
 * 图片上传：对接 POST /api/files/images
 * 支持预览、删除、单张失败重试；仅 jpg/png/webp，默认 ≤5MB、最多 5 张
 */
import { computed, ref } from 'vue'
import { ImagePlus, Loader2, RefreshCw, X } from 'lucide-vue-next'
import { http } from '@/api/http'
import { showToast } from '@/composables/useToast'

interface PendingImage {
  key: string
  name: string
  preview: string
  file: File
  status: 'uploading' | 'error'
}

const props = withDefaults(
  defineProps<{
    modelValue: string[]
    max?: number
    maxSizeMB?: number
    disabled?: boolean
  }>(),
  {
    max: 5,
    maxSizeMB: 5,
    disabled: false,
  },
)

const emit = defineEmits<{ 'update:modelValue': [value: string[]] }>()

const ACCEPT_TYPES = ['image/jpeg', 'image/png', 'image/webp']
const inputRef = ref<HTMLInputElement | null>(null)
const pending = ref<PendingImage[]>([])
let seq = 0

const canAddMore = computed(
  () => !props.disabled && props.modelValue.length + pending.value.length < props.max,
)

function openPicker() {
  if (canAddMore.value) inputRef.value?.click()
}

function onPick(event: Event) {
  const input = event.target as HTMLInputElement
  const files = Array.from(input.files ?? [])
  input.value = ''
  void addFiles(files)
}

async function addFiles(files: File[]) {
  const remain = props.max - props.modelValue.length - pending.value.length
  if (remain <= 0) {
    showToast(`最多上传 ${props.max} 张图片`, 'error')
    return
  }

  const accepted: File[] = []
  for (const file of files.slice(0, remain)) {
    if (!ACCEPT_TYPES.includes(file.type)) {
      showToast(`「${file.name}」格式不支持，仅支持 jpg / png / webp`, 'error')
      continue
    }
    if (file.size > props.maxSizeMB * 1024 * 1024) {
      showToast(`「${file.name}」超过 ${props.maxSizeMB}MB`, 'error')
      continue
    }
    accepted.push(file)
  }
  if (files.length > remain) showToast(`最多上传 ${props.max} 张，已忽略多余文件`)

  for (const file of accepted) {
    const item: PendingImage = {
      key: `img-${++seq}`,
      name: file.name,
      preview: URL.createObjectURL(file),
      file,
      status: 'uploading',
    }
    pending.value = [...pending.value, item]
    void upload(item)
  }
}

async function upload(item: PendingImage) {
  item.status = 'uploading'
  const formData = new FormData()
  // 后端契约：字段名必须是 files（List<MultipartFile>），单张也走同一字段
  formData.append('files', item.file, item.name)
  try {
    // 后端 data 为 URL 字符串数组
    const urls = await http.upload<string[]>('/files/images', formData)
    const url = urls?.[0]
    if (!url) throw new Error('上传成功但未返回图片地址')
    emit('update:modelValue', [...props.modelValue, url])
    removePending(item.key)
  } catch (error) {
    item.status = 'error'
    showToast(error instanceof Error ? error.message : '图片上传失败', 'error')
  }
}

function removePending(key: string) {
  const target = pending.value.find((item) => item.key === key)
  if (target) URL.revokeObjectURL(target.preview)
  pending.value = pending.value.filter((item) => item.key !== key)
}

function removeUrl(url: string) {
  emit('update:modelValue', props.modelValue.filter((item) => item !== url))
}
</script>

<template>
  <div>
    <input
      ref="inputRef"
      type="file"
      class="hidden"
      accept="image/jpeg,image/png,image/webp"
      multiple
      @change="onPick"
    />

    <div class="grid grid-cols-3 gap-3 sm:grid-cols-5">
      <!-- 已上传 -->
      <div
        v-for="url in modelValue"
        :key="url"
        class="group relative aspect-square overflow-hidden rounded-xl border border-[#E4DCCB] bg-[#EFE8DA]"
      >
        <img :src="url" alt="已上传图片" class="h-full w-full object-cover" />
        <button
          v-if="!disabled"
          class="absolute top-1 right-1 flex h-6 w-6 cursor-pointer items-center justify-center rounded-full border-none bg-[#2C2620]/70 text-[#F8F4EC] transition-colors hover:bg-[#8F3626]"
          aria-label="删除图片"
          @click="removeUrl(url)"
        >
          <X class="h-3.5 w-3.5" />
        </button>
      </div>

      <!-- 上传中 / 失败待重试 -->
      <div
        v-for="item in pending"
        :key="item.key"
        class="group relative aspect-square overflow-hidden rounded-xl border border-[#E4DCCB] bg-[#EFE8DA]"
      >
        <img :src="item.preview" :alt="item.name" class="h-full w-full object-cover" />
        <div
          v-if="item.status === 'uploading'"
          class="absolute inset-0 flex items-center justify-center bg-[#2C2620]/45 text-[#F8F4EC]"
        >
          <Loader2 class="h-5 w-5 animate-spin" />
        </div>
        <div v-else class="absolute inset-0 flex flex-col items-center justify-center gap-1 bg-[#8F3626]/55 text-[#F8F4EC]">
          <span class="text-[11px]">上传失败</span>
          <button
            class="flex cursor-pointer items-center gap-1 rounded-full bg-[#F8F4EC] px-2 py-0.5 text-[11px] text-[#8F3626]"
            @click="upload(item)"
          >
            <RefreshCw class="h-3 w-3" />
            重试
          </button>
        </div>
        <button
          class="absolute top-1 right-1 flex h-6 w-6 cursor-pointer items-center justify-center rounded-full border-none bg-[#2C2620]/70 text-[#F8F4EC] transition-colors hover:bg-[#8F3626]"
          aria-label="移除图片"
          @click="removePending(item.key)"
        >
          <X class="h-3.5 w-3.5" />
        </button>
      </div>

      <!-- 添加按钮 -->
      <button
        v-if="canAddMore"
        type="button"
        class="flex aspect-square cursor-pointer flex-col items-center justify-center gap-1 rounded-xl border border-dashed border-[#C9BDA6] bg-[#FBF8F1] text-[#8C5E38] transition-colors hover:border-[#B0472F] hover:text-[#B0472F] disabled:cursor-not-allowed disabled:opacity-40"
        :disabled="disabled"
        @click="openPicker"
      >
        <ImagePlus class="h-5 w-5" />
        <span class="text-[11px]">添加图片</span>
      </button>
    </div>

    <p class="mt-2 text-[12px] text-[#9AA29C]">
      仅支持 jpg / png / webp，单张 ≤{{ maxSizeMB }}MB，最多 {{ max }} 张（已上传 {{ modelValue.length }}/{{ max }}）
    </p>
  </div>
</template>
