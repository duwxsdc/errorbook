import request from '../utils/request'

// 获取我的空间页面数据（学生信息 + 统计 + 用户配置）
export function getMySpace() {
  return request.get('/api/v1/myspace')
}

// 更新学生姓名/年级
export function updateProfile(name, grade) {
  return request.put('/api/v1/myspace/profile', null, { params: { name, grade } })
}

// 更新用户个性化配置（名言 + AI 思考开关）
export function updateConfig(config) {
  return request.put('/api/v1/myspace/config', config)
}

// 获取当前应展示的激励名言
export function getCurrentMotto() {
  return request.get('/api/v1/myspace/motto')
}

// 上传头像图片，返回新头像URL
export function uploadAvatar(file) {
  const form = new FormData()
  form.append('file', file)
  return request.post('/api/v1/myspace/avatar', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}
