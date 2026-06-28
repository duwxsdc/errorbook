import request from '../utils/request'

// 获取今日待复习任务列表
export function getTodayTasks() {
  return request.get('/api/v1/review/today')
}

// 标记复习结果 result: UNDERSTOOD 已掌握 / STILL_NOT 仍不会
export function markReview(taskId, result) {
  return request.put(`/api/v1/review/${taskId}/mark`, { result })
}
