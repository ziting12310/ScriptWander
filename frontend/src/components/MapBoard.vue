<script setup lang="ts">
import { computed } from 'vue'

/**
 * 离线示意地图：按经纬度把点位投影到网格画布上。
 * 课程设计不接入真实地图 SDK，仅用于表达"点位分布"。
 */
const props = defineProps<{
  points: Array<{ id: number; name: string; latitude: number | string; longitude: number | string; checkinCount?: number }>
  height?: string
  interactive?: boolean
}>()

const emit = defineEmits<{ (e: 'select', id: number): void }>()

const projected = computed(() => {
  const valid = props.points.filter((p) => p.latitude != null && p.longitude != null)
  if (!valid.length) return []
  const lats = valid.map((p) => Number(p.latitude))
  const lngs = valid.map((p) => Number(p.longitude))
  let minLat = Math.min(...lats)
  let maxLat = Math.max(...lats)
  let minLng = Math.min(...lngs)
  let maxLng = Math.max(...lngs)
  if (maxLat - minLat < 0.01) {
    minLat -= 0.005
    maxLat += 0.005
  }
  if (maxLng - minLng < 0.01) {
    minLng -= 0.005
    maxLng += 0.005
  }
  const pad = 0.1
  return valid.map((p) => {
    const x = (Number(p.longitude) - minLng) / (maxLng - minLng)
    const y = (Number(p.latitude) - minLat) / (maxLat - minLat)
    return {
      ...p,
      x: (pad + x * (1 - pad * 2)) * 100,
      y: (pad + (1 - y) * (1 - pad * 2)) * 100
    }
  })
})

function handleClick(id: number) {
  if (props.interactive === false) return
  emit('select', id)
}
</script>

<template>
  <div class="map-board" :style="{ height: height || '320px' }">
    <div v-if="!projected.length" class="map-empty">暂无可展示的点位</div>
    <div
      v-for="point in projected"
      :key="point.id"
      class="map-point"
      :style="{ left: `${point.x}%`, top: `${point.y}%` }"
      :title="`${point.name}·打卡 ${point.checkinCount ?? 0} 次`"
      @click="handleClick(point.id)"
    >
      <span class="dot"></span>
      <span class="label">{{ point.name }}</span>
    </div>
    <div class="map-hint">离线示意地图 · 点位按经纬度投影</div>
  </div>
</template>

<style scoped>
.map-board {
  position: relative;
  border-radius: 16px;
  border: 1px solid var(--sw-border);
  background-color: #eef3ea;
  background-image: linear-gradient(rgba(79, 111, 91, 0.12) 1px, transparent 1px),
    linear-gradient(90deg, rgba(79, 111, 91, 0.12) 1px, transparent 1px);
  background-size: 48px 48px;
  overflow: hidden;
}

.map-point {
  position: absolute;
  transform: translate(-50%, -50%);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  cursor: pointer;
}

.dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: var(--sw-clay);
  box-shadow: 0 0 0 5px rgba(180, 100, 60, 0.18);
  transition: transform 0.16s ease;
}

.map-point:hover .dot {
  transform: scale(1.35);
}

.label {
  font-size: 12px;
  color: #3a4a3f;
  white-space: nowrap;
  background: rgba(255, 253, 248, 0.82);
  padding: 1px 6px;
  border-radius: 6px;
}

.map-hint {
  position: absolute;
  right: 12px;
  bottom: 10px;
  font-size: 11px;
  color: #7a8479;
}

.map-empty {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--sw-ink-light);
}
</style>
