<template>
  <section class="weather">
    <div>
      <div>{{ now.toLocaleDateString('zh-CN', {dateStyle:'full'}) }} · 本地时间</div>
      <strong>{{ now.toLocaleTimeString('zh-CN', {hour12:false}) }}</strong>
    </div>
    <div>
      <div class="controls">
        <el-select v-model="city" style="width:130px" size="small" @change="choose">
          <el-option v-for="(_, name) in cities" :key="name" :value="name" />
          <el-option v-if="city === '当前位置'" value="当前位置" disabled />
        </el-select>
        <button title="将近似坐标发送至 Open-Meteo 查询天气" @click="locate">使用定位</button>
      </div>
      <div class="forecast" aria-live="polite">
        <template v-if="weather">
          <b>{{ weather.temperature_2m }}°C</b> {{ condition(weather.weather_code) }}
          · 湿度 {{ weather.relative_humidity_2m }}% · 风速 {{ weather.wind_speed_10m }} km/h
        </template>
        <button v-else-if="failed" @click="load">天气暂不可用，点击重试</button>
        <span v-else>正在查询天气…</span>
      </div>
      <small>{{ notice || coords.join('°, ') + '°' }} · <a href="https://open-meteo.com/" target="_blank" rel="noopener">Open-Meteo</a></small>
    </div>
  </section>
</template>

<script setup>
import { ref, onMounted, onUnmounted, onActivated, onDeactivated } from 'vue'

const cities = {
  上海:[31.23,121.47], 北京:[39.90,116.41], 广州:[23.13,113.26], 深圳:[22.54,114.06],
  杭州:[30.27,120.15], 南京:[32.06,118.80], 苏州:[31.30,120.59], 成都:[30.57,104.07],
  重庆:[29.56,106.55], 武汉:[30.59,114.31], 西安:[34.34,108.94], 天津:[39.12,117.20]
}
const now = ref(new Date())
const city = ref('上海')
const coords = ref(cities[city.value])
const notice = ref('')
const weather = ref(null)
const failed = ref(false)
let clock, timer, controller, locationId = 0

function condition(code) {
  if (code <= 3) return ['晴','晴间多云','多云','阴'][code]
  if (code <= 48) return '雾'
  if (code <= 57) return '毛毛雨'
  if (code <= 67) return '雨'
  if (code <= 77) return '雪'
  if (code <= 82) return '阵雨'
  return code <= 86 ? '阵雪' : '雷暴'
}

async function load() {
  controller?.abort()
  const request = new AbortController()
  controller = request
  const { signal } = controller
  const timeout = setTimeout(() => request.abort(), 10000)
  const [latitude, longitude] = coords.value
  const params = new URLSearchParams({
    latitude, longitude, current:'temperature_2m,weather_code,relative_humidity_2m,wind_speed_10m'
  })
  failed.value = false
  try {
    const response = await fetch('https://api.open-meteo.com/v1/forecast?' + params, {signal, referrerPolicy:'no-referrer'})
    const { current } = await response.json()
    if (!response.ok || !Number.isFinite(current?.temperature_2m)) throw new Error()
    if (signal === controller.signal) weather.value = current
  } catch {
    if (signal === controller.signal) {
      weather.value = null
      failed.value = true
    }
  } finally {
    clearTimeout(timeout)
  }
}

function choose(name, point = cities[name]) {
  locationId++
  notice.value = ''
  city.value = name
  coords.value = point
  weather.value = null
  load()
}

function locate() {
  const id = ++locationId
  const error = () => {
    if (id === locationId) notice.value = '定位不可用，请选择城市'
  }
  if (!navigator.geolocation) return error()
  notice.value = '正在定位…'
  navigator.geolocation.getCurrentPosition(({ coords }) => {
    if (id === locationId) choose('当前位置', [coords.latitude, coords.longitude].map(n => n.toFixed(2)))
  }, error, { timeout: 10000 })
}

function start() {
  if (clock) return
  now.value = new Date()
  clock = setInterval(() => now.value = new Date(), 1000)
  load()
  timer = setInterval(load, 900000)
}
function stop() {
  locationId++
  notice.value = ''
  clearInterval(clock)
  clearInterval(timer)
  clock = null
  controller?.abort()
}
onMounted(start)
onActivated(start)
onDeactivated(stop)
onUnmounted(stop)
</script>

<style scoped>
.weather {
  display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:20px;
  padding:26px 32px; border-radius:16px; color:white; font-size:14px;
  background:radial-gradient(circle at 71% 150%, #68e8df22 35%, transparent 35.2%),
    radial-gradient(circle at 66% 160%, #ffffff10 44%, transparent 44.2%),
    linear-gradient(115deg,#153059,#18578a 58%,#0a8087);
}
strong { display:block; margin-top:8px; font:600 44px/1.1 system-ui; font-variant-numeric:tabular-nums }
.controls,.forecast { display:flex; flex-wrap:wrap; align-items:center; gap:10px }
.forecast { min-height:42px }
b { font-size:24px }
button { background:none; border:none; color:white; cursor:pointer; padding:0 }
button:hover,a { text-decoration:underline }
small { color:#dcf7ff }
</style>
