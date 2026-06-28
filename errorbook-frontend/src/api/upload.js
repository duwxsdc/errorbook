import request from '../utils/request'
import { useConfigStore } from '../stores/config'

// 上传错题图片（仅上传原始图片，返回 {fileKey, accessUrl, ...}）
// 后端会按 yyyyMMddHHmmss_UUID.后缀 命名归档
export function uploadImage(file) {
  const form = new FormData()
  form.append('file', file)
  return request.post('/api/v1/storage/upload', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

// 触发错题分析：创建错题 + OCR + AI 解析 + 生成复习任务，返回 {questionId}
// cropArea 可选：{ x, y, width, height } 像素坐标，仅裁剪区域送 OCR
export function analyzeQuestion({ fileKey, subject, scenario, cropArea }) {
  const config = useConfigStore()
  return request.post('/api/v1/questions/analyze', { 
    fileKey, 
    subject, 
    scenario, 
    cropArea,
    withThoughtProcess: config.showAiThought
  })
}
