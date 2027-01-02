import request from '@/utils/request'

export function getDailyBrief(day) {
  return request({ url: '/brief/daily', method: 'get', params: { day } })
}
