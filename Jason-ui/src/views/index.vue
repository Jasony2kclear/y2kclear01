<template>
  <main class="dashboard">
    <header>
      <h1>系统概览</h1>
      <el-button :loading="busy" icon="Refresh" @click="refresh">刷新监控</el-button>
    </header>
    <Weather />
    <div class="panels">
      <section class="panel">
        <header><h2>运行状态</h2><small v-if="server">{{ updated }} 采集</small></header>
        <p v-if="!server">{{ serverMessage }}</p>
        <template v-else>
          <div class="metrics">
            <div v-for="[label, value, detail] in metrics" :key="label">
              {{ label }}
              <strong>{{ value }}%</strong>
              <el-progress :percentage="value" :show-text="false" :stroke-width="7"
                :color="value >= 90 ? '#e58532' : '#138b98'" />
              <small>{{ detail }}</small>
            </div>
          </div>
          <footer>Java 服务已运行 {{ server.jvm.runTime }}</footer>
        </template>
      </section>
      <section class="panel">
        <h2>环境信息</h2>
        <p v-if="!server">{{ serverMessage }}</p>
        <dl v-else>
          <dt>主机名</dt><dd>{{ server.sys.computerName }}</dd>
          <dt>服务器 IP</dt><dd>{{ server.sys.computerIp }}</dd>
          <dt>操作系统</dt><dd>{{ server.sys.osName }} · {{ server.sys.osArch }}</dd>
          <dt>Java 版本</dt><dd>{{ server.jvm.version }}</dd>
          <dt>启动时间</dt><dd>{{ server.jvm.startTime }}</dd>
        </dl>
      </section>
    </div>
    <section class="panel">
      <header><h2>操作日志</h2><small>最近 6 条</small></header>
      <p v-if="!logs">{{ logMessage }}</p>
      <el-table v-else :data="logs" empty-text="暂无操作记录">
        <el-table-column prop="operTime" label="操作时间" width="180" />
        <el-table-column prop="title" label="模块" min-width="120" show-overflow-tooltip />
        <el-table-column prop="operName" label="操作人" min-width="110" show-overflow-tooltip />
        <el-table-column prop="operLocation" label="操作地点" min-width="150" show-overflow-tooltip />
        <el-table-column label="结果" width="80">
          <template #default="{ row }">
            <el-tag :type="Number(row.status) === 0 ? 'success' : 'danger'" size="small">
              {{ Number(row.status) === 0 ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </section>
  </main>
</template>

<script setup name="Index">
import { ref, computed, onMounted, onActivated, onDeactivated, onUnmounted } from 'vue'
import Weather from './home/Weather.vue'
import { checkPermi } from '@/utils/permission'
import { getServer } from '@/api/monitor/server'
import { list } from '@/api/monitor/operlog'

const server = ref(null)
const logs = ref(null)
const busy = ref(false)
const updated = ref('')
const serverMessage = ref('无权查看服务器监控')
const logMessage = ref('无权查看操作日志')
const metrics = computed(() => {
  const { cpu, mem, jvm } = server.value
  return [
    ['CPU 使用率', +(100 - cpu.free).toFixed(1), cpu.cpuNum + ' 核'],
    ['内存使用率', mem.usage, mem.used + ' / ' + mem.total + ' GB'],
    ['JVM 使用率', jvm.usage, jvm.used + ' / ' + jvm.total + ' MB']
  ]
})

async function fetchServer() {
  if (!checkPermi(['monitor:server:list'])) return
  serverMessage.value = '正在采集服务器信息…'
  try {
    const { data } = await getServer()
    if (!data?.cpu || !data.mem || !data.jvm || !data.sys) throw new Error()
    server.value = data
    updated.value = new Date().toLocaleTimeString('zh-CN', { hour12:false })
  } catch {
    server.value = null
    serverMessage.value = '服务器信息暂不可用，请刷新重试'
  }
}

async function fetchLogs() {
  if (!checkPermi(['monitor:operlog:list'])) return
  logMessage.value = '正在加载日志…'
  try {
    const { rows } = await list({ pageNum:1, pageSize:6 })
    if (!Array.isArray(rows)) throw new Error()
    logs.value = rows
  } catch {
    logs.value = null
    logMessage.value = '日志暂不可用，请刷新重试'
  }
}

async function refresh() {
  if (busy.value) return
  busy.value = true
  try {
    await Promise.all([fetchServer(), fetchLogs()])
  } finally {
    busy.value = false
  }
}

let timer
function start() {
  if (timer) return
  refresh()
  timer = setInterval(() => {
    if (!document.hidden) refresh()
  }, 60000)
}
function stop() {
  clearInterval(timer)
  timer = null
}
onMounted(start)
onActivated(start)
onDeactivated(stop)
onUnmounted(stop)
</script>

<style scoped>
.dashboard {
  display:grid; gap:18px; grid-template-columns:minmax(0,1fr); padding:24px;
  background:var(--el-bg-color-page); color:var(--el-text-color-primary); font-size:14px
}
header { display:flex; align-items:center; justify-content:space-between }
h1,h2 { margin:0; font-weight:600 }
h1 { font-size:23px }
h2 { font-size:17px }
.panels { display:grid; grid-template-columns:3fr 2fr; gap:18px }
.panel {
  min-width:0; padding:22px; background:var(--el-bg-color);
  border:1px solid var(--el-border-color-lighter); border-radius:14px
}
.metrics { display:grid; grid-template-columns:repeat(3,1fr); gap:22px; margin:26px 0 }
strong { display:block; font-size:28px; margin:10px 0; font-variant-numeric:tabular-nums }
small,dt,footer,p { color:var(--el-text-color-secondary); font-size:13px }
.metrics small { display:block; margin-top:10px }
footer { padding-top:15px; border-top:1px solid var(--el-border-color-lighter) }
dl { display:grid; grid-template-columns:auto 1fr; gap:16px; margin:22px 0 0 }
dd { margin:0; text-align:right; overflow-wrap:anywhere }
.el-table { margin-top:16px }
@media(max-width:1050px) {
  .panels { grid-template-columns:minmax(0,1fr) }
}
@media(max-width:600px) {
  .dashboard { padding:12px; gap:12px }
  .panel { padding:16px }
  .metrics { grid-template-columns:1fr; gap:16px }
  strong { float:right; margin:0; font-size:16px }
  .el-progress { margin-top:10px }
}
</style>
