<template>
  <div class="min-h-screen bg-slate-100 p-5 text-slate-900 transition-colors duration-500 dark:bg-slate-950 dark:text-slate-100 sm:p-8">
    <div class="mx-auto max-w-7xl">
      <BaseHeader v-if="!standalone" title="位置模擬器" wide />
      <header v-else class="mb-8 flex items-center justify-between">
        <div><p class="text-xs font-black tracking-[0.2em] text-indigo-500">ANDROID MOCK LOCATION</p><h1 class="mt-1 text-3xl font-black tracking-tight text-slate-900 dark:text-white">位置模擬器</h1></div>
        <span class="rounded-xl bg-indigo-100 px-3 py-2 text-xs font-bold text-indigo-700 dark:bg-indigo-950 dark:text-indigo-200">測試工具</span>
      </header>
    </div>

    <main class="mx-auto max-w-7xl">
      <section class="mb-5 rounded-2xl border p-5 shadow-sm" :class="nativeReady ? 'border-emerald-200 bg-emerald-50 dark:border-emerald-900/60 dark:bg-emerald-950/30' : 'border-amber-200 bg-amber-50 dark:border-amber-900/60 dark:bg-amber-950/30'">
        <p class="font-bold">{{ nativeMessage }}</p>
        <p class="mt-1 text-sm opacity-75">此工具僅供 Android 測試。開始前請在開發人員選項將本 App 設為「模擬位置資訊應用程式」。</p>
      </section>

      <section class="grid gap-4 lg:grid-cols-[minmax(0,1fr)_340px]">
        <div class="overflow-hidden rounded-2xl border border-slate-200/70 bg-white shadow-lg shadow-slate-200/30 dark:border-slate-800/80 dark:bg-slate-900 dark:shadow-none">
          <div class="map-stage relative">
            <l-map ref="mapRef" :zoom="zoom" :center="mapCenter" class="location-map" @ready="onMapReady" @click="onMapClick">
              <l-tile-layer :url="tileUrl" :attribution="tileAttribution" />
              <l-marker :lat-lng="[position.latitude, position.longitude]" :icon="currentIcon"><l-popup>目前模擬位置</l-popup></l-marker>
              <l-marker v-if="destination" :lat-lng="[destination.latitude, destination.longitude]" :icon="destinationIcon"><l-popup>目的地</l-popup></l-marker>
              <l-marker v-for="marker in markers" :key="marker.id" :lat-lng="[marker.latitude, marker.longitude]" :icon="markerIcon(marker)" @click="selectMarker(marker.id)"><l-popup>{{ marker.icon }} {{ marker.name }}</l-popup></l-marker>
              <l-polyline v-if="routeCoordinates.length > 1" :lat-lngs="routeCoordinates" color="#6366f1" :weight="5" :dash-array="routeRunning ? undefined : '10 10'" />
            </l-map>
            <p class="pointer-events-none absolute left-3 top-3 z-[500] rounded-xl bg-slate-950/80 px-3 py-2 text-xs font-bold text-white">{{ mapInstruction }}</p>
          </div>

          <div class="grid gap-3 border-t border-slate-100 p-4 dark:border-slate-800 sm:grid-cols-[1fr_1fr_auto]">
            <label class="text-sm font-bold text-slate-700 dark:text-slate-200">緯度<input v-model.number="inputLatitude" type="number" min="-90" max="90" step="0.000001" class="coordinate-input" /></label>
            <label class="text-sm font-bold text-slate-700 dark:text-slate-200">經度<input v-model.number="inputLongitude" type="number" min="-180" max="180" step="0.000001" class="coordinate-input" /></label>
            <button class="self-end rounded-xl bg-indigo-600 px-5 py-2.5 font-bold text-white disabled:opacity-50" :disabled="isSending" @click="goToInput">到此座標</button>
          </div>
        </div>

        <aside class="space-y-4">
          <section class="rounded-2xl border border-slate-200/70 bg-white p-5 shadow-lg shadow-slate-200/30 dark:border-slate-800/80 dark:bg-slate-900 dark:shadow-none">
            <p class="text-xs font-black tracking-widest text-indigo-500">即時移動</p>
            <div class="mt-4 flex items-center justify-center gap-5">
              <div ref="joystickRef" class="joystick" @pointerdown="startJoystick" @pointermove="moveJoystick" @pointerup="stopJoystick" @pointercancel="stopJoystick"><div class="joystick-knob" :style="joystickStyle">▲</div></div>
              <div class="min-w-0 flex-1"><label class="text-sm font-bold">時速 {{ speedKmh }} km/h<input v-model.number="speedKmh" class="mt-2 w-full accent-indigo-600" type="range" min="1" max="120" step="1" /></label><p class="mt-3 text-xs text-slate-500 dark:text-slate-400">按住圓盤控制方向，放開即停止。</p></div>
            </div>
            <div class="mt-4 grid grid-cols-2 gap-2"><button class="rounded-xl bg-indigo-600 py-2.5 font-bold text-white" :disabled="isSending" @click="sendPosition">輸出目前位置</button><button class="rounded-xl bg-slate-200 py-2.5 font-bold text-slate-700 dark:bg-slate-800 dark:text-slate-200" @click="stopAll">停止</button></div>
            <button class="mt-2 w-full rounded-xl border border-indigo-200 bg-indigo-50 py-2.5 text-sm font-bold text-indigo-700 dark:border-indigo-800 dark:bg-indigo-950/50 dark:text-indigo-200" @click="startFloatingController">開啟背景懸浮搖桿</button>
          </section>

          <section class="rounded-2xl border border-slate-200/70 bg-white p-5 shadow-lg shadow-slate-200/30 dark:border-slate-800/80 dark:bg-slate-900 dark:shadow-none">
            <div class="flex items-center justify-between"><p class="text-xs font-black tracking-widest text-indigo-500">路線圖標</p><button class="rounded-lg bg-indigo-100 px-3 py-1.5 text-xs font-bold text-indigo-700 dark:bg-indigo-950 dark:text-indigo-200" @click="addingMarker = !addingMarker">{{ addingMarker ? '取消放置' : '新增圖標' }}</button></div>
            <p class="mt-2 text-xs text-slate-500 dark:text-slate-400">{{ addingMarker ? '請直接點地圖放置新圖標。' : '選擇圖案與名稱後，可將圖標加入目前路線。' }}</p>
            <div v-if="markers.length" class="mt-3 space-y-2"><div v-for="marker in markers" :key="marker.id" class="flex flex-wrap items-center gap-2 rounded-xl bg-slate-100 p-2 dark:bg-slate-800"><select v-model="marker.icon" class="icon-select" aria-label="選擇圖標圖案" @change="persist"><option v-for="option in iconOptions" :key="option.value" :value="option.value">{{ option.value }} {{ option.label }}</option></select><input v-model.trim="marker.name" class="marker-name min-w-30 flex-1" aria-label="圖標名稱" @change="persist" /><button class="rounded-lg px-2 py-1.5 text-xs font-bold" :class="routeMarkerIds.includes(marker.id) ? 'bg-indigo-600 text-white' : 'bg-white text-indigo-600 shadow-sm dark:bg-slate-700 dark:text-indigo-300'" @click="toggleRouteMarker(marker.id)">{{ routeMarkerIds.includes(marker.id) ? '已加入' : '加入路線' }}</button><button class="px-1 text-sm font-bold text-red-500" @click="removeMarker(marker.id)">刪除</button></div></div>
            <p v-else class="mt-3 text-sm text-slate-500">尚未建立圖標。</p>
          </section>

          <section class="rounded-2xl border border-slate-200/70 bg-white p-5 shadow-lg shadow-slate-200/30 dark:border-slate-800/80 dark:bg-slate-900 dark:shadow-none">
            <div class="flex items-center justify-between"><p class="text-xs font-black tracking-widest text-indigo-500">目前路線</p><label class="flex items-center gap-2 text-sm font-bold"><input v-model="routeLoop" type="checkbox" @change="persist" />來回走</label></div>
            <p class="mt-2 text-sm text-slate-500 dark:text-slate-400">{{ routeNames || '從上方圖標選擇至少兩個點。' }}</p>
            <div class="mt-3 grid grid-cols-2 gap-2"><button class="rounded-xl bg-indigo-600 py-2.5 font-bold text-white disabled:opacity-50" :disabled="routeMarkerIds.length < 2 || routeRunning" @click="startRoute">開始路線</button><button class="rounded-xl bg-slate-200 py-2.5 font-bold text-slate-700 dark:bg-slate-800 dark:text-slate-200" @click="clearRoute">清除路線</button></div>
          </section>
        </aside>
      </section>
      <p v-if="error" class="mx-auto mt-4 max-w-6xl rounded-xl bg-red-50 p-3 text-sm font-bold text-red-700 dark:bg-red-950/40 dark:text-red-200">{{ error }}</p>
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { LMap, LMarker, LPolyline, LTileLayer, LPopup } from '@vue-leaflet/vue-leaflet'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import BaseHeader from '@/components/BaseHeader.vue'
import { mockLocation } from '@/plugins/mockLocation'

withDefaults(defineProps<{ standalone?: boolean }>(), { standalone: false })

type Position = { latitude: number; longitude: number }
type RouteMarker = Position & { id: string; name: string; icon: string }

const defaultPosition: Position = { latitude: 25.033964, longitude: 121.564468 }
const STORAGE_KEY = 'mock-location-routes-v1'
const position = ref<Position>({ ...defaultPosition })
const destination = ref<Position | null>(null)
const inputLatitude = ref(defaultPosition.latitude)
const inputLongitude = ref(defaultPosition.longitude)
const markers = ref<RouteMarker[]>([])
const iconOptions = [
  { value: '📍', label: '定位' }, { value: '🏠', label: '住家' }, { value: '⭐', label: '星號' },
  { value: '🚩', label: '旗標' }, { value: '🏢', label: '建築' }, { value: '🍜', label: '餐廳' },
  { value: '🅿️', label: '停車' }, { value: '🎯', label: '目標' },
]
const routeMarkerIds = ref<string[]>([])
const routeLoop = ref(true)
const addingMarker = ref(false)
const routeRunning = ref(false)
const speedKmh = ref(8)
const isSending = ref(false)
const error = ref('')
const nativeReady = ref(false)
const nativeMessage = ref('網頁預覽模式：Android 原生 App 才能輸出模擬位置。')
const zoom = ref(15)
const mapCenter = computed<[number, number]>(() => [position.value.latitude, position.value.longitude])
const joystickRef = ref<HTMLElement | null>(null)
const joystickX = ref(0)
const joystickY = ref(0)
let joystickActive = false
let movementTimer: number | undefined
let routeIndex = 0
let routeDirection = 1

const tileUrl = 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png'
const tileAttribution = '© OpenStreetMap contributors'
const mapInstruction = computed(() => addingMarker.value ? '點擊地圖以建立圖標' : '點擊地圖以設定目的地')
const routePoints = computed(() => routeMarkerIds.value.map(id => markers.value.find(marker => marker.id === id)).filter((marker): marker is RouteMarker => !!marker))
const routeCoordinates = computed<[number, number][]>(() => routePoints.value.map(marker => [marker.latitude, marker.longitude]))
const routeNames = computed(() => routePoints.value.map(marker => `${marker.icon} ${marker.name}`).join(' → '))
const joystickStyle = computed(() => ({ transform: `translate(${joystickX.value}px, ${joystickY.value}px) rotate(${Math.atan2(joystickX.value, -joystickY.value) * 180 / Math.PI}deg)` }))

const pin = (emoji: string, color: string) => L.divIcon({ className: 'map-pin-wrap', html: `<span class="map-pin" style="background:${color}">${emoji}</span>`, iconSize: [38, 38], iconAnchor: [19, 19] })
const currentIcon = pin('●', '#4f46e5')
const destinationIcon = pin('⌖', '#e11d48')
const markerIcon = (marker: RouteMarker) => pin(marker.icon, '#0f766e')

function onMapReady() { restore() }
function onMapClick(event: { latlng: { lat: number; lng: number } }) {
  const point = { latitude: event.latlng.lat, longitude: event.latlng.lng }
  if (addingMarker.value) {
    const count = markers.value.length + 1
    markers.value.push({ id: crypto.randomUUID(), name: `圖標 ${count}`, icon: iconOptions[(count - 1) % iconOptions.length].value, ...point })
    addingMarker.value = false
    persist()
    return
  }
  void goToPoint(point)
}
function setDestination(point: Position) { destination.value = point; inputLatitude.value = point.latitude; inputLongitude.value = point.longitude }
async function goToInput() {
  if (!validPosition({ latitude: inputLatitude.value, longitude: inputLongitude.value })) return setError('請輸入有效的經緯度。')
  await goToPoint({ latitude: inputLatitude.value, longitude: inputLongitude.value })
}
async function goToPoint(point: Position) { stopMotion(); position.value = point; setDestination(point); await sendPosition() }
function validPosition(point: Position) { return Number.isFinite(point.latitude) && Number.isFinite(point.longitude) && Math.abs(point.latitude) <= 90 && Math.abs(point.longitude) <= 180 }
function setError(message: string) { error.value = message }
async function sendPosition() {
  error.value = ''
  if (!mockLocation.isAvailable()) { nativeMessage.value = '網頁預覽中：位置已在地圖更新；請以 Android App 執行才能輸出至系統。'; return }
  isSending.value = true
  try {
    await mockLocation.setLocation({ ...position.value, accuracy: 3, speed: speedKmh.value / 3.6, bearing: currentBearing() })
    nativeReady.value = true
    nativeMessage.value = '正在向 Android 系統輸出模擬位置。'
  } catch (reason) { setError(reason instanceof Error ? reason.message : String(reason)); nativeReady.value = false }
  finally { isSending.value = false }
}
function currentBearing() { return joystickActive ? (Math.atan2(joystickX.value, -joystickY.value) * 180 / Math.PI + 360) % 360 : 0 }
function startJoystick(event: PointerEvent) { joystickActive = true; joystickRef.value?.setPointerCapture(event.pointerId); updateJoystick(event); startMovement() }
function moveJoystick(event: PointerEvent) { if (joystickActive) updateJoystick(event) }
function stopJoystick() { joystickActive = false; joystickX.value = 0; joystickY.value = 0; stopMotion() }
function updateJoystick(event: PointerEvent) {
  const element = joystickRef.value
  if (!element) return
  const rect = element.getBoundingClientRect(); const dx = event.clientX - rect.left - rect.width / 2; const dy = event.clientY - rect.top - rect.height / 2
  const ratio = Math.min(1, Math.hypot(dx, dy) / (rect.width / 2 - 25)); joystickX.value = dx * ratio; joystickY.value = dy * ratio
}
function startMovement() { stopMotion(); movementTimer = window.setInterval(() => { if (!joystickActive) return; moveByBearing(currentBearing(), (speedKmh.value / 3.6) * 0.5); void sendPosition() }, 500) }
function moveByBearing(bearing: number, metres: number) { position.value = destinationPoint(position.value, bearing, metres); inputLatitude.value = position.value.latitude; inputLongitude.value = position.value.longitude }
function destinationPoint(start: Position, bearing: number, metres: number): Position { const radius = 6371000; const angular = metres / radius; const theta = bearing * Math.PI / 180; const lat1 = start.latitude * Math.PI / 180; const lon1 = start.longitude * Math.PI / 180; const lat2 = Math.asin(Math.sin(lat1) * Math.cos(angular) + Math.cos(lat1) * Math.sin(angular) * Math.cos(theta)); const lon2 = lon1 + Math.atan2(Math.sin(theta) * Math.sin(angular) * Math.cos(lat1), Math.cos(angular) - Math.sin(lat1) * Math.sin(lat2)); return { latitude: lat2 * 180 / Math.PI, longitude: ((lon2 * 180 / Math.PI + 540) % 360) - 180 } }
function distance(a: Position, b: Position) { const lat = Math.PI / 180; const h = Math.sin((b.latitude - a.latitude) * lat / 2) ** 2 + Math.cos(a.latitude * lat) * Math.cos(b.latitude * lat) * Math.sin((b.longitude - a.longitude) * lat / 2) ** 2; return 6371000 * 2 * Math.atan2(Math.sqrt(h), Math.sqrt(1 - h)) }
function bearingTo(a: Position, b: Position) { const lat = Math.PI / 180; const y = Math.sin((b.longitude - a.longitude) * lat) * Math.cos(b.latitude * lat); const x = Math.cos(a.latitude * lat) * Math.sin(b.latitude * lat) - Math.sin(a.latitude * lat) * Math.cos(b.latitude * lat) * Math.cos((b.longitude - a.longitude) * lat); return (Math.atan2(y, x) * 180 / Math.PI + 360) % 360 }
function startRoute() { const first = routePoints.value[0]; if (!first) return; stopMotion(); position.value = { latitude: first.latitude, longitude: first.longitude }; inputLatitude.value = first.latitude; inputLongitude.value = first.longitude; routeRunning.value = true; routeIndex = 1; routeDirection = 1; void sendPosition(); movementTimer = window.setInterval(routeTick, 500) }
function routeTick() { const points = routePoints.value; if (points.length < 2) return stopAll(); const target = points[routeIndex]; const step = speedKmh.value / 3.6 * 0.5; const remaining = distance(position.value, target); if (remaining <= step) { position.value = { latitude: target.latitude, longitude: target.longitude }; if (routeIndex === points.length - 1) { if (routeLoop.value) routeDirection = -1; else return stopAll() } else if (routeIndex === 0) routeDirection = 1; routeIndex += routeDirection } else moveByBearing(bearingTo(position.value, target), step); inputLatitude.value = position.value.latitude; inputLongitude.value = position.value.longitude; void sendPosition() }
function stopMotion() { if (movementTimer) window.clearInterval(movementTimer); movementTimer = undefined; routeRunning.value = false }
async function stopAll() { stopMotion(); joystickActive = false; joystickX.value = 0; joystickY.value = 0; if (mockLocation.isAvailable()) { try { await mockLocation.stop(); nativeMessage.value = '已停止輸出模擬位置。' } catch (reason) { setError(reason instanceof Error ? reason.message : String(reason)) } } }
async function startFloatingController() { if (!mockLocation.isAvailable()) return setError('背景懸浮控制僅能在 Android App 使用。'); try { const result = await mockLocation.startFloatingController({ ...position.value, speed: speedKmh.value }); if (result.needsOverlayPermission) nativeMessage.value = '請在系統設定允許「顯示在其他 App 上層」後，再回來按一次開啟。'; else nativeMessage.value = '背景懸浮搖桿已開啟；可縮小 App 後繼續控制。' } catch (reason) { setError(reason instanceof Error ? reason.message : String(reason)) } }
function selectMarker(id: string) { const marker = markers.value.find(item => item.id === id); if (marker) setDestination(marker) }
function toggleRouteMarker(id: string) { const index = routeMarkerIds.value.indexOf(id); if (index === -1) routeMarkerIds.value.push(id); else routeMarkerIds.value.splice(index, 1); persist() }
function removeMarker(id: string) { markers.value = markers.value.filter(marker => marker.id !== id); routeMarkerIds.value = routeMarkerIds.value.filter(routeId => routeId !== id); persist() }
function clearRoute() { stopMotion(); routeMarkerIds.value = []; persist() }
function persist() { localStorage.setItem(STORAGE_KEY, JSON.stringify({ markers: markers.value, routeMarkerIds: routeMarkerIds.value, routeLoop: routeLoop.value })) }
function restore() { try { const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) || 'null'); if (saved?.markers) { markers.value = saved.markers; routeMarkerIds.value = saved.routeMarkerIds || []; routeLoop.value = saved.routeLoop !== false } } catch { localStorage.removeItem(STORAGE_KEY) } }
onMounted(async () => { if (mockLocation.isAvailable()) { try { const status = await mockLocation.getStatus(); nativeReady.value = status.isSelectedMockApp; nativeMessage.value = status.message } catch { nativeMessage.value = '無法讀取 Android 模擬位置狀態。' } } })
onBeforeUnmount(() => { stopMotion(); void stopAll() })
</script>

<style scoped>
/* LMap renders its actual container inside the component. `:deep` makes the
   dimensions apply even when Vue does not forward the component class. */
.map-stage :deep(.leaflet-container) { height: min(64vh, 620px) !important; width: 100% !important; }
.coordinate-input { display: block; width: 100%; margin-top: 0.4rem; border: 1px solid rgb(203 213 225); border-radius: 0.75rem; background: white; padding: 0.6rem 0.75rem; color: rgb(15 23 42); font-weight: 600; outline: none; color-scheme: light; }
.coordinate-input:focus { border-color: rgb(99 102 241); box-shadow: 0 0 0 3px rgb(199 210 254); }
.dark .coordinate-input { border-color: rgb(71 85 105); background: rgb(30 41 59); color: rgb(241 245 249); color-scheme: dark; }
.dark .coordinate-input:focus { border-color: rgb(129 140 248); box-shadow: 0 0 0 3px rgb(49 46 129); }
.icon-select { border: 1px solid rgb(203 213 225); border-radius: 0.5rem; background: white; padding: 0.35rem 0.45rem; color: rgb(30 41 59); font-size: 0.75rem; font-weight: 700; outline: none; }
.marker-name { border: 1px solid transparent; border-radius: 0.5rem; background: transparent; padding: 0.35rem 0.45rem; color: rgb(15 23 42); font-size: 0.875rem; font-weight: 700; outline: none; }
.marker-name:focus { border-color: rgb(129 140 248); background: white; }
.dark .icon-select { border-color: rgb(71 85 105); background: rgb(51 65 85); color: rgb(241 245 249); color-scheme: dark; }
.dark .marker-name { color: rgb(241 245 249); }
.dark .marker-name:focus { border-color: rgb(129 140 248); background: rgb(30 41 59); }
.joystick { position: relative; width: 132px; height: 132px; flex: none; border-radius: 9999px; background: radial-gradient(circle at 35% 30%, #818cf8, #312e81); box-shadow: inset 0 4px 10px rgb(255 255 255 / 25%), 0 10px 25px rgb(49 46 129 / 25%); touch-action: none; }
.joystick-knob { position: absolute; left: 41px; top: 41px; display: grid; width: 50px; height: 50px; place-items: center; border-radius: 9999px; background: white; color: #4f46e5; font-size: 16px; box-shadow: 0 5px 12px rgb(15 23 42 / 30%); transition: transform 80ms linear; }
:deep(.map-pin-wrap) { background: transparent; border: 0; }
:deep(.map-pin) { display: grid; width: 38px; height: 38px; place-items: center; border: 3px solid white; border-radius: 9999px; color: white; box-shadow: 0 2px 8px rgb(15 23 42 / 40%); font-size: 18px; }
</style>
