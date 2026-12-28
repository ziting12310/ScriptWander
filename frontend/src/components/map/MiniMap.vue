<script setup lang="ts">
/**
 * MiniMap · 点位详情页定位缩略图（不可交互，点击由外层跳转全屏地图）
 */
import { onBeforeUnmount, onMounted, ref } from 'vue'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { wgs84ToGcj02 } from '@/utils/geo'

const props = defineProps<{ latitude: number; longitude: number }>()

const container = ref<HTMLDivElement | null>(null)
let map: L.Map | null = null

onMounted(() => {
  if (!container.value) return
  const [lat, lng] = wgs84ToGcj02(props.latitude, props.longitude)
  map = L.map(container.value, {
    center: [lat, lng],
    zoom: 10,
    zoomControl: false,
    attributionControl: false,
    dragging: false,
    scrollWheelZoom: false,
    doubleClickZoom: false,
    boxZoom: false,
    keyboard: false,
    touchZoom: false,
  })
  L.tileLayer('https://webrd0{s}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}', {
    subdomains: ['1', '2', '3', '4'],
    maxZoom: 18,
  }).addTo(map)
  L.marker([lat, lng], {
    icon: L.divIcon({
      className: '',
      html: '<span style="display:block;width:14px;height:14px;border-radius:9999px;background:#B0472F;border:2px solid #F8F4EC;box-shadow:0 1px 4px rgba(44,38,32,0.45)"></span>',
      iconSize: [14, 14],
      iconAnchor: [7, 7],
    }),
  }).addTo(map)
})

onBeforeUnmount(() => {
  map?.remove()
  map = null
})
</script>

<template>
  <!-- isolate：收敛 Leaflet 内部 z-index，避免小地图盖住确认弹窗等浮层 -->
  <div ref="container" class="isolate h-full w-full"></div>
</template>
