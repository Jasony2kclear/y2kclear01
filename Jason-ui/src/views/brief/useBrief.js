import { computed, ref, watch, onScopeDispose } from 'vue'
import { dayjs } from 'element-plus'

export function useBrief(getDailyBrief) {
  const dateFormat = new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Shanghai' })
  const today = ref(dateFormat.format(new Date()))
  const day = ref(today.value)
  const timer = setInterval(() => {
    const next = dateFormat.format(new Date())
    if (day.value === today.value) day.value = next
    today.value = next
  }, 60000)
  onScopeDispose(() => clearInterval(timer))
  const future = date => dayjs(date).format('YYYY-MM-DD') > today.value
  function move(delta) {
    day.value = dayjs(day.value).add(delta, 'day').format('YYYY-MM-DD')
  }

  const rows = ref([])
  const loading = ref(false)
  const failed = ref(false)
  const columns = computed(() => [
    { key: 'NEWS', label: '每日科技新闻', color: '#3977d5' },
    { key: 'CASES', label: '网络安全案例', color: '#d97724' },
    { key: 'TIPS', label: '网络安全提示', color: '#11877c' }
  ].map(column => ({ ...column, items: rows.value.filter(item => item.category === column.key) })))

  let sequence = 0
  async function load() {
    const id = ++sequence
    rows.value = []
    failed.value = false
    loading.value = true
    try {
      const { data } = await getDailyBrief(day.value)
      if (id === sequence) rows.value = data
    } catch {
      if (id === sequence) failed.value = true
    } finally {
      if (id === sequence) loading.value = false
    }
  }
  watch(day, load, { immediate: true })
  return { day, today, future, move, columns, loading, failed, load }
}
