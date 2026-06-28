import request from '../utils/request'

// 统计概览：错题总数 / 已精通 / 掌握率 / 进步率
export function getOverview() {
  return request.get('/api/v1/stats/overview')
}

// 学科分布：4 学科错题数 [{name, count}]
export function getSubjectDistribution() {
  return request.get('/api/v1/stats/subject-distribution')
}

// 薄弱知识点 TOP10 [{name, count, subject}]
export function getWeakPoints() {
  return request.get('/api/v1/stats/weak-points')
}

// 近 7 天学习趋势 [{day, count}]
export function getTrend() {
  return request.get('/api/v1/stats/trend')
}
