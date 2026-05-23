import axios from 'axios'
import { Message, Notification } from 'element-ui'

// 创建axios实例
const service = axios.create({
  baseURL: '/api',
  timeout: 60000,
  headers: {
    'Content-Type': 'application/json;charset=utf-8'
  }
})

// 请求拦截器：注入用户身份请求头
service.interceptors.request.use(
  config => {
    // 从 localStorage 读取当前用户信息（模拟登录态）
    const username = localStorage.getItem('yxtyg_username') || 'system'
    const role = localStorage.getItem('yxtyg_role') || 'sys_admin'
    config.headers['X-User-Name'] = encodeURIComponent(username)
    config.headers['X-User-Role'] = encodeURIComponent(role)
    return config
  },
  error => {
    console.error('请求错误：', error)
    return Promise.reject(error)
  }
)

// 响应拦截器
service.interceptors.response.use(
  response => {
    // Blob 响应（文件下载）直接返回完整 response，便于调用方获取 headers
    if (response.config.responseType === 'blob') {
      return response
    }
    const res = response.data
    if (res.code !== 200) {
      // 业务错误（非200），使用顶部通知框提示，3秒后消失
      Notification({
        title: '提示',
        message: res.message || '请求失败',
        type: 'warning',
        duration: 3000
      })
      // 返回数据，让调用方自行处理
      return res
    }
    return res
  },
  error => {
    console.error('响应错误：', error)
    // 系统错误（网络错误、服务器500等），使用消息框提示
    Message.error(error.message || '网络错误')
    return Promise.reject(error)
  }
)

export default service
