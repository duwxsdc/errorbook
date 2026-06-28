import request from '../utils/request'

// 错题详情（含 AI 分析 + 状态字典）
export function getQuestion(id) {
  return request.get(`/api/v1/questions/${id}`)
}

// 更新错题状态 statusCode: UNMASTERED/REVIEWING/MASTERED/REPEAT
export function updateStatus(id, statusCode) {
  return request.put(`/api/v1/questions/${id}/status`, { statusCode })
}

// 更新错题备注
export function updateRemark(id, remark) {
  return request.put(`/api/v1/questions/${id}/remark`, { remark })
}

// 单题导出 PDF（返回 Blob）
export function exportPdf(id) {
  return request.post(`/api/v1/questions/${id}/export-pdf`, {}, { responseType: 'blob' })
}

// 加入复习队列
export function addReview(id) {
  return request.post(`/api/v1/questions/${id}/add-review`)
}

// 错题分页查询
export function getQuestions(params) {
  return request.get('/api/v1/questions', { params })
}

// 批量导出 PDF（返回 Blob）
export function batchExportPdf(ids) {
  return request.post('/api/v1/questions/batch/export-pdf', { ids }, { responseType: 'blob' })
}

// 批量更新状态
export function batchUpdateStatus(ids, statusCode) {
  return request.put('/api/v1/questions/batch/status', { ids, statusCode })
}

// 批量删除
export function batchDelete(ids) {
  return request.delete('/api/v1/questions/batch', { data: { ids } })
}

// 归档单题
export function archiveQuestion(id) {
  return request.put(`/api/v1/questions/${id}/archive`)
}

// 取消归档
export function unarchiveQuestion(id) {
  return request.put(`/api/v1/questions/${id}/unarchive`)
}

// 重试解析
export function retryAnalyze(id) {
  return request.post(`/api/v1/questions/${id}/retry-analyze`)
}
