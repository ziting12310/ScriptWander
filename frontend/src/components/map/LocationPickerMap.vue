<script setup lang="ts">
/**
 * LocationPickerMap · 投稿页选点地图
 * 点击地图落点回传 WGS84 经纬度（底图为高德瓦片 GCJ-02，需反向变换）；
 * 从外部输入坐标时可 flyTo 定位。仅用于选点，不做点位加载。
 */
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { gcj02ToWgs84, wgs84ToGcj02 } from '@/utils/geo'

const props = defineProps<{
  latitude?: number | null
  longitude?: number | null
}>()

const emit = defineEmits<{ pick: [coords: { latitude: number; longitude: number }] }>()

const container = ref<HTMLDivElement | null>(null)
let map: L.Map | null = null
let marker: L.Marker | null = null

const markerIcon = L.divIcon({
  className: '',
  html:
    '<span style="display:block;width:16px;height:16px;border-radius:9999px;background:#B0472F;' +
    'border:2px solid #F8F4EC;box-shadow:0 1px 5px rgba(44,38,32,0.45)"></span>',
  iconSize: [16, 16],
  iconAnchor: [8, 8],
})

function hasCoords(): boolean {
  return (
    typeof props.latitude === 'number' &&
    typeof props.longitude === 'number' &&
    Number.isFinite(props.latitude) &&
    Number.isFinite(props.longitude) &&
    !(props.latitude === 0 && props.longitude === 0)
  )
}

/** 按当前 props 刷新落点标记 */
function syncMarker() {
  if (!map) return
  if (!hasCoords()) {
    marker?.remove()
    marker = null
    return
  }
  const [lat, lng] = wgs84ToGcj02(props.latitude as number, props.longitude as number)
  if (!marker) {
    marker = L.marker([lat, lng], { icon: markerIcon, keyboard: false }).addTo(map)
  } else {
    marker.setLatLng([lat, lng])
  }
}

/** 传入 WGS84 坐标，地图居中该点 */
function flyTo(lat: number, lng: number, zoom = 13) {
  syncMarker()
  map?.flyTo(wgs84ToGcj02(lat, lng), zoom, { duration: 0.7 })
}

onMounted(() => {
  if (!container.value) return
  map = L.map(container.value, {
    center: [35, 105],
    zoom: 4,
    minZoom: 3,
    maxZoom: 18,
    zoomControl: false,
    maxBounds: L.latLngBounds([10, 70], [55, 140]),
    maxBoundsViscosity: 0.9,
  })
  L.control.zoom({ position: 'bottomright' }).addTo(map)
  L.tileLayer('https://webrd0{s}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}', {
    attribution: '&copy; <a target="_blank" href="https://www.amap.com/">高德地图</a>',
    subdomains: ['1', '2', '3', '4'],
    maxZoom: 18,
  }).addTo(map)
  map.on('click', (event: L.LeafletMouseEvent) => {
    // 点击得到的是底图 GCJ-02 坐标，入库前转回 WGS84
    const [latitude, longitude] = gcj02ToWgs84(event.latlng.lat, event.latlng.lng)
    emit('pick', {
      latitude: Number(latitude.toFixed(6)),
      longitude: Number(longitude.toFixed(6)),
    })
  })
  syncMarker()
  if (hasCoords()) {
    const [lat, lng] = wgs84ToGcj02(props.latitude as number, props.longitude as number)
    map.setView([lat, lng], 10)
  }
})

onBeforeUnmount(() => {
  map?.remove()
  map = null
  marker = null
})

watch(() => [props.latitude, props.longitude], syncMarker)

defineExpose({ flyTo })
</script>

<template>
  <!-- isolate：把 Leaflet 内部 400~1000 的 z-index 关进独立层叠上下文，避免地图盖住退出确认弹窗、导航下拉等浮层 -->
  <div ref="container" class="isolate h-full w-full"></div>
</template>

<style scoped>
:deep(.leaflet-container) {
  background: #f8f4ec;
  font-family: 'Noto Sans SC', sans-serif;
  cursor: crosshair;
}
:deep(.leaflet-control-attribution) {
  background: rgba(248, 244, 236, 0.85) !important;
  font-size: 10px;
  color: #9aa29c;
}
:deep(.leaflet-control-attribution a) {
  color: #7c746a;
}
</style>
