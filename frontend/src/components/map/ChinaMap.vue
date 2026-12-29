<script setup lang="ts">
/**
 * ChinaMap · 中国交互地图（书页疆域核心组件）
 *
 * SDK：Leaflet（无 Key，符合 architecture.md「地图服务可替换」约束 NFR-E01）
 * 能力：视野范围加载点位（bbox + 筛选，300ms 防抖）/ 视野外自动隐藏 /
 *       低缩放网格聚合 / 折角书签标记 / 点击选中回传屏幕坐标
 */
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { fetchLocationsMap } from '@/api/locations'
import { showToast } from '@/composables/useToast'
import { wgs84ToGcj02 } from '@/utils/geo'
import type { LocationMapPoint, MapFilters, RouteStop } from '@/types'

const props = defineProps<{
  filters: MapFilters
  selectedId?: number
  routePath?: RouteStop[]
  /** 路线上下文模式：只展示路线成员与连线，隐藏所有与路线无关的书签 */
  routeOnly?: boolean
  /** 单点位聚焦模式：只展示该点位书签（来自详情页「在地图中查看」） */
  focusId?: number | null
}>()

const emit = defineEmits<{
  (e: 'select', payload: { point: LocationMapPoint; x: number; y: number }): void
  (e: 'map-click'): void
  (e: 'count-change', count: number): void
  (e: 'loading', value: boolean): void
  (e: 'data', points: LocationMapPoint[]): void
  (e: 'reposition', pos: { x: number; y: number } | null): void
  /** 视野变化（GCJ-02 中心点），供上层持久化后恢复 */
  (e: 'view-change', view: { lat: number; lng: number; zoom: number }): void
  /** 底图瓦片加载失败，用于切换到文字兜底列表 */
  (e: 'tile-error', failed: boolean): void
}>()

const container = ref<HTMLDivElement | null>(null)
let map: L.Map | null = null
let layer: L.LayerGroup | null = null
/** 路线轨迹层：折线 + 序号标记，与书签层分离，离开路线即清空 */
let routeLayer: L.LayerGroup | null = null
let tiles: L.TileLayer | null = null
let tileErrors = 0
let debounceTimer: number | undefined
let controller: AbortController | null = null
const markerIndex = new Map<number, L.Marker>()
/** 路线序号徽章索引：用于选中高亮与浮卡跟随 */
const routeMarkerIndex = new Map<number, L.Marker>()
/** 最近一次视野加载到的点位：路线站点从书签层剔除时需重新过滤 */
let lastPoints: LocationMapPoint[] = []
/** 从点位详情「在地图中查看」进入时，等待书签加载完成后自动高亮并打开该点位浮卡 */
let pendingSelectId: number | null = null
const HOME = { center: [35, 105] as [number, number], zoom: 4 }

const TILE_URL =
  'https://webrd0{s}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}'

/** 创建底图；连续失败 3 次即判定底图不可用，交由上层展示文字兜底 */
function attachTiles(target: L.Map) {
  tileErrors = 0
  tiles = L.tileLayer(TILE_URL, {
    attribution: '&copy; <a target="_blank" href="https://www.amap.com/">高德地图</a>',
    subdomains: ['1', '2', '3', '4'],
    maxZoom: 18,
  })
  tiles.on('tileerror', () => {
    tileErrors += 1
    if (tileErrors === 3) emit('tile-error', true)
  })
  tiles.on('tileload', () => {
    if (tileErrors >= 3) {
      tileErrors = 0
      emit('tile-error', false)
    }
  })
  tiles.addTo(target)
}

/** 渲染路线轨迹：按顺序串联有效站点；站点用序号徽章替代书签，可点击弹出点位浮卡 */
function renderRoutePath(points: RouteStop[]) {
  routeLayer?.clearLayers()
  routeMarkerIndex.clear()
  if (!map || !routeLayer || !points.length) return
  const layer = routeLayer
  const valid = points
    .filter((p) => p.latitude != null && p.longitude != null)
    .slice()
    .sort((a, b) => a.order - b.order)
  if (!valid.length) return
  const latLngs = valid.map((p) => wgs84ToGcj02(p.latitude!, p.longitude!))
  if (latLngs.length >= 2) {
    L.polyline(latLngs, {
      color: '#B0472F',
      weight: 3,
      dashArray: '7 6',
      opacity: 0.8,
      lineJoin: 'round',
      lineCap: 'round',
    }).addTo(layer)
  }
  valid.forEach((p, i) => {
    const classes = ['sw-route-stop']
    if (p.checked) classes.push('is-checked')
    if (p.locationId === props.selectedId) classes.push('is-selected')
    const badge = L.marker(latLngs[i], {
      icon: L.divIcon({
        className: classes.join(' '),
        html: `<span>${p.order}</span>`,
        iconSize: [28, 28],
        iconAnchor: [14, 14],
      }),
      zIndexOffset: 600,
    })
    badge.on('click', () => {
      if (!map) return
      // 优先取当前视野加载到的完整点位；未加载到时用路线成员信息兜底
      const point: LocationMapPoint = lastPoints.find((pt) => pt.id === p.locationId) ?? {
        id: p.locationId,
        name: p.name ?? '',
        latitude: p.latitude!,
        longitude: p.longitude!,
        checkinCount: 0,
        sourceType: 1,
        tags: [],
      }
      const pt = map.latLngToContainerPoint(latLngs[i])
      emit('select', { point, x: pt.x, y: pt.y })
    })
    routeMarkerIndex.set(p.locationId, badge)
    layer.addLayer(badge)
  })
}

function emitView() {
  if (!map) return
  const c = map.getCenter()
  emit('view-change', { lat: c.lat, lng: c.lng, zoom: map.getZoom() })
}

/** 折角书签标记：官方点位朱砂色 / 普通点位黛青色 */
function bookmarkIcon(p: LocationMapPoint, selected: boolean): L.DivIcon {
  const color = p.sourceType === 2 ? '#B0472F' : '#3C4F4E'
  const html =
    `<svg width="24" height="32" viewBox="0 0 24 32">` +
    `<path d="M2 1 H22 V30 L12 22 L2 30 Z" fill="${color}"/>` +
    `<path d="M22 30 L14 30 L22 22 Z" fill="rgba(35,43,43,0.32)"/>` +
    `<rect x="7" y="7" width="10" height="2.4" rx="1.2" fill="rgba(248,244,236,0.85)"/>` +
    `<rect x="7" y="11.4" width="7" height="2.4" rx="1.2" fill="rgba(248,244,236,0.55)"/>` +
    `</svg><span class="sw-bookmark-label">${p.name}</span>`
  return L.divIcon({
    className: `sw-bookmark${selected ? ' is-selected' : ''}`,
    html,
    iconSize: [24, 32],
    iconAnchor: [12, 30],
  })
}

/** 网格聚合气泡 */
function clusterIcon(n: number): L.DivIcon {
  return L.divIcon({
    className: 'sw-cluster',
    html: `<div class="sw-cluster-bubble"><span>${n}</span><em>处地点</em></div>`,
    iconSize: [56, 56],
    iconAnchor: [28, 28],
  })
}

function addMarker(p: LocationMapPoint) {
  if (!map || !layer) return
  // 底图为高德瓦片（GCJ-02），点位数据为 WGS84，渲染前转换避免偏移
  const [gLat, gLng] = wgs84ToGcj02(p.latitude, p.longitude)
  const m = L.marker([gLat, gLng], {
    icon: bookmarkIcon(p, p.id === props.selectedId),
    riseOnHover: true,
  })
  m.on('click', () => {
    if (!map) return
    const pt = map.latLngToContainerPoint([gLat, gLng])
    emit('select', { point: p, x: pt.x, y: pt.y })
  })
  markerIndex.set(p.id, m)
  layer.addLayer(m)
}

/** 当前是否处于路线模式：只要显式开启或已有路线成员，就只显示路线站点 */
function isRouteMode(): boolean {
  return Boolean(props.routeOnly) || (props.routePath?.length ?? 0) > 0
}

/** 是否只显示当前查看的单个点位书签 */
function isSingleFocusMode(): boolean {
  return !isRouteMode() && props.focusId != null
}

/** 单点位模式下当前要展示的点位 */
function focusPoints(points: LocationMapPoint[]): LocationMapPoint[] {
  return points.filter((p) => p.id === props.focusId)
}

/** 路线站点对应的点位列表（用于地图数据回传与文字兜底） */
function routeOnlyPoints(): LocationMapPoint[] {
  return (props.routePath ?? [])
    .filter((p) => p.latitude != null && p.longitude != null)
    .slice()
    .sort((a, b) => a.order - b.order)
    .map(
      (p): LocationMapPoint =>
        lastPoints.find((pt) => pt.id === p.locationId) ?? {
          id: p.locationId,
          name: p.name ?? '',
          latitude: p.latitude!,
          longitude: p.longitude!,
          checkinCount: 0,
          sourceType: 1,
          tags: [],
        },
    )
}

/** 回传当前实际展示在地图上的点位与数量（路线模式只算路线站点） */
function emitVisibleData(points: LocationMapPoint[]) {
  if (isRouteMode()) {
    emit('count-change', routeOnlyPoints().length)
    emit('data', routeOnlyPoints())
    return
  }
  if (isSingleFocusMode()) {
    const only = focusPoints(points)
    emit('count-change', only.length)
    emit('data', only)
    return
  }
  emit('count-change', points.length)
  emit('data', points)
}

function render(points: LocationMapPoint[]) {
  if (!map || !layer) return
  layer.clearLayers()
  markerIndex.clear()
  // 路线模式：只保留路线成员（由序号徽章接管），隐藏所有与路线无关的书签
  // 非路线模式：正常展示全部书签，路线成员（若有）由序号徽章接管避免叠图标
  const routeIds = new Set((props.routePath ?? []).map((s) => s.locationId))
  const bookmarks = isRouteMode()
    ? []
    : isSingleFocusMode()
      ? focusPoints(points)
      : routeIds.size
        ? points.filter((p) => !routeIds.has(p.id))
        : points
  const zoom = map.getZoom()
  if (zoom < 5 && bookmarks.length > 4) {
    // 低缩放网格聚合（缩放级别越低格子越大）
    const scale = Math.pow(2, 4 - zoom)
    const cellLng = 8 * scale
    const cellLat = 5 * scale
    const groups = new Map<string, LocationMapPoint[]>()
    for (const p of bookmarks) {
      const key = `${Math.floor(p.longitude / cellLng)}:${Math.floor(p.latitude / cellLat)}`
      const arr = groups.get(key)
      if (arr) arr.push(p)
      else groups.set(key, [p])
    }
    for (const g of groups.values()) {
      if (g.length === 1) {
        addMarker(g[0])
        continue
      }
      const lat = g.reduce((s, p) => s + p.latitude, 0) / g.length
      const lng = g.reduce((s, p) => s + p.longitude, 0) / g.length
      const cm = L.marker(wgs84ToGcj02(lat, lng), { icon: clusterIcon(g.length) })
      cm.on('click', () => {
        const b = L.latLngBounds(g.map((p) => [p.latitude, p.longitude] as [number, number]))
        map?.flyToBounds(b.pad(0.25), { maxZoom: 6 })
      })
      layer.addLayer(cm)
    }
  } else {
    for (const p of bookmarks) addMarker(p)
  }
}

async function refresh() {
  if (!map) return
  // 取消上一次仍在途的请求，避免快速平移时旧结果覆盖新视野
  controller?.abort()
  const current = new AbortController()
  controller = current
  emit('loading', true)
  try {
    const b = map.getBounds()
    const pts = await fetchLocationsMap(
      { minLng: b.getWest(), minLat: b.getSouth(), maxLng: b.getEast(), maxLat: b.getNorth() },
      props.filters,
      current.signal,
    )
    if (controller !== current) return
    lastPoints = pts
    render(pts)
    emitVisibleData(pts)
    // 选中的点位被过滤 / 移出视野后，关闭浮卡（路线模式下路线站点独立于书签接口，不据此关闭）
    if (!isRouteMode() && props.selectedId != null && !pts.some((p) => p.id === props.selectedId)) {
      emit('reposition', null)
    }
    // 指定了待聚焦点位：书签返回后自动选中并打开浮卡（确保不是只飞到坐标而没有书签）
    if (!isRouteMode() && pendingSelectId != null) {
      const target = pts.find((p) => p.id === pendingSelectId)
      if (target && map) {
        pendingSelectId = null
        const [gLat, gLng] = wgs84ToGcj02(target.latitude, target.longitude)
        const pt = map.latLngToContainerPoint([gLat, gLng])
        emit('select', { point: target, x: pt.x, y: pt.y })
      }
    }
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') return
    if (controller !== current) return
    // 失败时保留已有标记，避免地图闪空（E-02）
    showToast('地图书签加载失败，请稍后重试', 'error')
  } finally {
    if (controller === current) emit('loading', false)
  }
}

function scheduleRefresh() {
  window.clearTimeout(debounceTimer)
  debounceTimer = window.setTimeout(refresh, 300)
}

function repositionSelected() {
  const id = props.selectedId
  if (id == null || !map) return
  const m = markerIndex.get(id) ?? routeMarkerIndex.get(id)
  if (!m) return
  const ll = m.getLatLng()
  if (!map.getBounds().contains(ll)) {
    emit('reposition', null)
    return
  }
  const pt = map.latLngToContainerPoint(ll)
  emit('reposition', { x: pt.x, y: pt.y })
}

onMounted(() => {
  if (!container.value) return
  map = L.map(container.value, {
    center: HOME.center,
    zoom: HOME.zoom,
    minZoom: 3,
    maxZoom: 16,
    zoomControl: false,
    maxBounds: L.latLngBounds([10, 70], [55, 140]),
    maxBoundsViscosity: 0.9,
  })
  // 底图：高德灰调瓦片（无 Key、中文标注，贴合宣纸墨色基调）
  // GCJ-02 坐标系 → 书签渲染前经 wgs84ToGcj02 校正
  // 如需更换底图（CARTO / OSM / AMap JS SDK），仅需修改 attachTiles，符合 NFR-E01 可替换约束
  attachTiles(map)
  layer = L.layerGroup().addTo(map)
  routeLayer = L.layerGroup().addTo(map)
  map.on('moveend', () => {
    scheduleRefresh()
    repositionSelected()
    emitView()
  })
  map.on('zoomend', emitView)
  map.on('click', () => emit('map-click'))
  void refresh()
  window.addEventListener('sw-online', onOnline)
})

function onOnline() {
  tileErrors = 0
  tiles?.redraw()
  emit('tile-error', false)
  void refresh()
}

onBeforeUnmount(() => {
  window.removeEventListener('sw-online', onOnline)
  window.clearTimeout(debounceTimer)
  controller?.abort()
  map?.remove()
  map = null
  layer = null
  routeLayer = null
  tiles = null
  markerIndex.clear()
  routeMarkerIndex.clear()
  lastPoints = []
})

watch(() => props.filters, scheduleRefresh, { deep: true })

watch(() => props.routePath, (val) => {
  // 路线站点在书签层的去留取决于 routePath，变化时两层一起重绘
  renderRoutePath(val ?? [])
  render(lastPoints)
  if (isRouteMode()) emitVisibleData(lastPoints)
}, { deep: true })

watch(
  () => props.routeOnly,
  () => {
    render(lastPoints)
    emitVisibleData(lastPoints)
  },
)

watch(
  () => props.focusId,
  () => {
    render(lastPoints)
    emitVisibleData(lastPoints)
  },
)

watch(
  () => props.selectedId,
  (id) => {
    for (const [pid, m] of markerIndex) {
      m.getElement()?.classList.toggle('is-selected', pid === id)
    }
    for (const [pid, m] of routeMarkerIndex) {
      m.getElement()?.classList.toggle('is-selected', pid === id)
    }
  },
)

/** 传入 WGS84 坐标，内部转换为底图所需的 GCJ-02 */
function flyTo(lat: number, lng: number, zoom = 6) {
  const [gLat, gLng] = wgs84ToGcj02(lat, lng)
  map?.flyTo([gLat, gLng], zoom, { duration: 0.6 })
}

/** 飞到目标点位并在书签加载后自动选中它（单点位聚焦、快速定位） */
function flyToAndSelect(id: number, lat: number, lng: number, zoom = 12) {
  pendingSelectId = id
  if (!map) return
  const [gLat, gLng] = wgs84ToGcj02(lat, lng)
  // 缩短飞行动画，并在落地后立即刷新，不等平移防抖
  map.once('moveend', () => {
    window.clearTimeout(debounceTimer)
    void refresh()
  })
  map.flyTo([gLat, gLng], zoom, { duration: 0.22 })
}

function resetView() {
  map?.flyTo(HOME.center, HOME.zoom, { duration: 0.6 })
}

/** 恢复视野：入参为 GCJ-02 中心点（与 view-change 回传一致，无需再换算） */
function setView(lat: number, lng: number, zoom: number) {
  if (!map || !Number.isFinite(lat) || !Number.isFinite(lng)) return
  const z = Number.isFinite(zoom) ? Math.min(Math.max(zoom, 3), 16) : HOME.zoom
  map.setView([lat, lng], z, { animate: false })
}

/** 缩放到覆盖全部点位（作品页「在地图上查看全部点位」） */
function fitPoints(points: { latitude: number; longitude: number }[]) {
  if (!map || !points.length) return
  const latLngs = points.map((p) => wgs84ToGcj02(p.latitude, p.longitude))
  if (latLngs.length === 1) {
    map.flyTo(latLngs[0], 9, { duration: 0.6 })
    return
  }
  map.flyToBounds(L.latLngBounds(latLngs), {
    padding: [60, 60],
    maxZoom: 9,
    duration: 0.6,
  })
}

/** 缩放到覆盖整条路线成员：站点常同城/同片，放大级别高于全国作品视野 */
function fitRoutePath(points: { latitude: number; longitude: number }[]) {
  if (!map || !points.length) return
  const latLngs = points.map((p) => wgs84ToGcj02(p.latitude, p.longitude))
  if (latLngs.length === 1) {
    map.flyTo(latLngs[0], 15, { duration: 0.6 })
    return
  }
  map.flyToBounds(L.latLngBounds(latLngs), {
    padding: [80, 80],
    maxZoom: 15,
    duration: 0.6,
  })
}

/** 底图失败后手动重试 */
function retryTiles() {
  if (!map) return
  tiles?.remove()
  attachTiles(map)
  emit('tile-error', false)
  void refresh()
}

defineExpose({ flyTo, flyToAndSelect, resetView, setView, fitPoints, fitRoutePath, retryTiles })
</script>

<template>
  <!-- isolate：收敛 Leaflet 内部 z-index，避免地图层级溢出盖住弹窗 / 下拉菜单 -->
  <div ref="container" class="isolate h-full w-full"></div>
</template>

<!-- 样式需全局作用：divIcon 的 HTML 由 Leaflet 动态插入，scoped 无法命中 -->
<style>
.sw-bookmark {
  position: relative;
  background: transparent;
  border: none;
  cursor: pointer;
}
.sw-bookmark svg {
  display: block;
  filter: drop-shadow(0 2px 3px rgba(44, 38, 32, 0.35));
  transition: transform 0.18s ease;
}
.sw-bookmark:hover svg {
  transform: scale(1.12);
}
.sw-bookmark.is-selected svg {
  transform: scale(1.18);
  filter: drop-shadow(0 3px 7px rgba(176, 71, 47, 0.5));
}
.sw-bookmark-label {
  position: absolute;
  left: 28px;
  top: 0;
  white-space: nowrap;
  font-size: 11px;
  line-height: 18px;
  color: #5a625f;
  background: rgba(248, 244, 236, 0.94);
  border: 1px solid #d9d0be;
  border-radius: 2px;
  padding: 0 6px;
  opacity: 0;
  transition: opacity 0.15s ease;
  pointer-events: none;
}
.sw-bookmark:hover .sw-bookmark-label,
.sw-bookmark.is-selected .sw-bookmark-label {
  opacity: 1;
}
.sw-cluster {
  background: transparent;
  border: none;
}
.sw-cluster-bubble {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  border-radius: 9999px;
  background: rgba(248, 244, 236, 0.92);
  border: 1.5px solid #3c4f4e;
  box-shadow: 0 2px 8px rgba(44, 38, 32, 0.18);
  cursor: pointer;
  transition: transform 0.18s ease;
}
.sw-cluster-bubble:hover {
  transform: scale(1.08);
}
.sw-cluster-bubble span {
  font-size: 16px;
  font-weight: 600;
  color: #2c2620;
  line-height: 1;
}
.sw-cluster-bubble em {
  font-style: normal;
  font-size: 10px;
  color: #7c746a;
  margin-top: 2px;
}
.sw-route-stop {
  background: transparent;
  border: none;
  cursor: pointer;
}
.sw-route-stop span {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 9999px;
  background: #b0472f;
  border: 2px solid #f8f4ec;
  color: #f8f4ec;
  font-size: 13px;
  font-weight: 700;
  line-height: 1;
  box-shadow: 0 2px 6px rgba(44, 38, 32, 0.35);
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}
.sw-route-stop:hover span {
  transform: scale(1.1);
}
.sw-route-stop.is-selected span {
  transform: scale(1.18);
  box-shadow: 0 3px 9px rgba(176, 71, 47, 0.5);
}
.sw-route-stop.is-checked span {
  background: #4f7a5a;
}
.sw-route-stop.is-checked.is-selected span {
  box-shadow: 0 3px 9px rgba(79, 122, 90, 0.5);
}
.leaflet-container {
  background: #f8f4ec;
  font-family: 'Noto Sans SC', sans-serif;
}
.leaflet-control-attribution {
  background: rgba(248, 244, 236, 0.85) !important;
  font-size: 10px;
  color: #9aa29c;
}
.leaflet-control-attribution a {
  color: #7c746a;
}
</style>
