<template>
  <main class="brief" v-loading="loading">
    <header>
      <div>
        <h1>科技简报</h1>
        <span>按原文发布日期归档 · 北京时间</span>
      </div>
      <div class="tools">
        <el-button icon="ArrowLeft" aria-label="前一天" @click="move(-1)" />
        <el-date-picker v-model="day" type="date" value-format="YYYY-MM-DD" :clearable="false"
          :disabled-date="future" style="width: 156px" />
        <el-button icon="ArrowRight" aria-label="后一天" :disabled="day >= today" @click="move(1)" />
        <el-button @click="day = today">今天</el-button>
        <el-button icon="Refresh" aria-label="刷新简报" @click="load" />
      </div>
    </header>
    <el-result v-if="failed" icon="warning" title="简报加载失败">
      <template #extra><el-button @click="load">重新加载</el-button></template>
    </el-result>
    <div v-else class="columns">
      <section v-for="column in columns" :key="column.key" :style="{ '--accent': column.color }">
        <h2>{{ column.label }}<small>{{ column.items.length }} 条</small></h2>
        <el-empty v-if="!loading && !column.items.length" description="当日暂无收录" :image-size="72" />
        <a v-for="item in column.items" :key="item.link" :href="item.link" target="_blank" rel="noopener noreferrer">
          {{ item.title }}
          <footer>{{ item.source }} · {{ item.publishedAt.slice(11, 16) }}<span>查看原文 ↗</span></footer>
        </a>
      </section>
    </div>
  </main>
</template>

<script setup name="Brief">
import { getDailyBrief } from '@/api/brief'
import { useBrief } from './useBrief'

const { day, today, future, move, columns, loading, failed, load } = useBrief(getDailyBrief)
</script>

<style scoped>
.brief { padding: 22px; color: var(--el-text-color-primary); }
header, h2, footer, .tools { display: flex; align-items: center; justify-content: space-between; }
header, .tools { flex-wrap: wrap; gap: 8px; }
.tools .el-button { margin: 0; }
h1 { margin: 0 0 6px; font-size: 24px; }
header span, footer, small { font-size: 13px; font-weight: normal; color: var(--el-text-color-secondary); }
.columns { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 16px; margin-top: 22px; }
section { border: 1px solid var(--el-border-color-light); border-radius: 10px; padding: 0 18px; background: var(--el-bg-color); }
h2 { font-size: 17px; border-left: 4px solid var(--accent); padding-left: 10px; margin: 20px 0; }
a { display: block; padding: 16px 0; border-top: 1px solid var(--el-border-color-lighter); line-height: 1.55; overflow-wrap: anywhere; }
a:hover, footer span { color: var(--accent); }
footer { margin-top: 8px; }
@media (max-width: 1040px) { .columns { grid-template-columns: 1fr; } }
</style>
