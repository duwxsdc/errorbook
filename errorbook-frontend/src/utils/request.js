import axios from 'axios'
import { dadTip } from './dadTip'

// axios 实例：baseURL 优先读取 vite env，默认走相对路径由 Vite 代理转发到后端
// （dev 模式下 Vite 代理 /api -> http://localhost:8080，局域网/手机访问也能正常转发）
const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || '',
  timeout: 30000,
})

// 生成请求ID（UUID v4），用于后端日志联调
function genRequestId() {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID()
  }
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0
    const v = c === 'x' ? r : (r & 0x3) | 0x8
    return v.toString(16)
  })
}

// 请求拦截：统一注入 X-Request-Id
service.interceptors.request.use(
  (config) => {
    config.headers['X-Request-Id'] = genRequestId()
    return config
  },
  (error) => Promise.reject(error),
)

// 响应拦截：统一解包 Result{code,message,data,requestId}
// code !== 200 时 Vant Toast 提示并 reject
// blob 响应（PDF 导出）直接返回 Blob，交由调用方下载
service.interceptors.response.use(
  (response) => {
    if (response.config.responseType === 'blob') {
      return response.data
    }
    const res = response.data
    if (res && typeof res === 'object' && 'code' in res) {
      if (res.code === 200) {
        return res.data
      }
      dadTip(res.message || '请求失败', { type: 'error' })
      return Promise.reject(new Error(res.message || 'Error'))
    }
    return res
  },
  (error) => {
    const msg = error?.response?.data?.message || error.message || '网络异常'
    dadTip(msg, { type: 'error' })
    return Promise.reject(error)
  },
)

// 解析后端返回的文件路径（如头像、图片等）
// 后端返回的 URL 通常为 /file/local/xxx.jpg 的绝对路径
// 开发模式下由 Vite 代理 /file -> 后端，可直接使用
// 部署到远端后，需要拼接 VITE_API_BASE 前缀才能正确访问
export function resolveFileUrl(path) {
  if (!path) return ''
  // 已经是完整 URL（http/https 开头）则直接返回
  if (/^https?:\/\//i.test(path)) return path
  const base = import.meta.env.VITE_API_BASE || ''
  // 拼接 base（base 为空时等同于原路径）
  return base + path
}

// 通用下载工具：Blob → 触发浏览器下载
export function downloadBlob(blob, filename) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  URL.revokeObjectURL(url)
}

export default service
