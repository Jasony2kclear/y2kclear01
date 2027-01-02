import { test } from 'node:test'
import assert from 'node:assert/strict'
import { effectScope, nextTick } from 'vue'
import { useBrief } from '../src/views/brief/useBrief.js'

function setup(t) {
  const scope = effectScope()
  t.after(() => scope.stop())
  const pending = []
  const brief = scope.run(() => useBrief(day => new Promise((resolve, reject) => {
    pending.push({ day, resolve, reject })
  })))
  return { ...brief, pending }
}

test('跨年切换日期时仅展示最新请求的三栏内容', async t => {
  const { day, move, columns, pending } = setup(t)
  day.value = '2025-01-01'
  move(-1)
  await nextTick()
  assert.equal(pending[1].day, '2024-12-31')
  pending[1].resolve({ data: ['TIPS', 'NEWS', 'CASES', 'NEWS'].map(category => ({ category })) })
  await nextTick()
  pending[0].resolve({ data: [] })
  await nextTick()
  assert.deepEqual(columns.value.map(c => c.items.length), [2, 1, 1])
  move(1)
  assert.equal(day.value, '2025-01-01')
})

test('请求失败后可以重新加载空列表', async t => {
  const { pending, load, loading, failed, columns } = setup(t)
  pending[0].reject(new Error('offline'))
  await nextTick()
  assert.equal(failed.value, true)
  const retry = load()
  assert.equal(loading.value, true)
  pending[1].resolve({ data: [] })
  await retry
  assert.equal(loading.value, false)
  assert.equal(failed.value, false)
  assert.ok(columns.value.every(c => !c.items.length))
})
