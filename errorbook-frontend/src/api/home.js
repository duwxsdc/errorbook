import request from '../utils/request'

// 首页概览：今日新增 / 待复习 / 已精通
export function getSummary() {
  return request.get('/api/v1/home/summary')
}

// 最近活动（最近 3 条）
export function getRecentActivities() {
  return request.get('/api/v1/home/recent-activities')
}
