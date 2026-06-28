import request from '../utils/request'

// 上传错题图片（仅上传，返回 {fileKey, accessUrl, ...}）
export function uploadImage(file) {
  const form = new FormData()
  form.append('file', file)
  return request.post('/api/v1/storage/upload', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

// 触发错题分析：创建错题 + OCR + AI 解析 + 生成复习任务，返回 {questionId}
export function analyzeQuestion({ fileKey, subject, scenario }) {
  return request.post('/api/v1/questions/analyze', { fileKey, subject, scenario })
}
