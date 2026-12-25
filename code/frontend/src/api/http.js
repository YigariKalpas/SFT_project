import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useAuth } from '@/stores/auth'

/**
 * 错误码用户友好文案（对齐 docs/08-接口约束规约.md §4 & docs/09-界面设计规约.md §5）
 */
export const ERROR_MSG_MAP = {
  1001: '登录已过期，请重新登录',
  1002: '当前账号无此权限',
  1003: '登录失败次数过多，请 10 分钟后重试',
  1101: '参数错误，请检查输入',
  1102: '未找到可代取包裹',
  2002: '当前状态不能执行此操作',
  2003: '本批容量已满，任务将转入下一批',
  2004: '派发已失效，任务已被改派',
  2005: '确认时间已过',
  2101: '账号尚未通过站长审核，暂不能接单',
  3001: '库位已被占用，请重新选择推荐库位',
  3002: '取件码错误',
  3003: '尝试次数过多，请 10 分钟后重试',
  4001: '本期结算单已生成',
  4101: '本月已满 15 个有效工作日，不再累计',
  5000: '系统开小差了，请稍后重试'
}

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json; charset=utf-8'
  }
})

http.interceptors.request.use((config) => {
  const { state } = useAuth()
  const isAuthEntry = config.url === '/auth/login' || config.url === '/auth/register'
  if (state.token && !isAuthEntry) {
    config.headers.Authorization = `Bearer ${state.token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body.code === 'number') {
      if (body.code === 1) {
        return body.data
      }
      const msg = body.msg || ERROR_MSG_MAP[body.code] || '操作失败'
      const err = new Error(msg)
      err.code = body.code
      err.data = body.data
      err.httpStatus = response.status
      return Promise.reject(err)
    }
    return body
  },
  (error) => {
    const status = error.response?.status
    const body = error.response?.data
    const code = body?.code
    const msg = body?.msg || ERROR_MSG_MAP[code] || error.message || '网络异常，请稍后重试'

    if (status === 401 || code === 1001) {
      const { clearSession } = useAuth()
      clearSession()
      ElMessage.error(ERROR_MSG_MAP[1001])
      if (window.location.hash !== '#/login' && !window.location.pathname.endsWith('/login')) {
        window.location.hash = '#/login'
      }
    }

    const wrapped = new Error(msg)
    wrapped.code = code ?? (status === 400 ? 1101 : status === 429 ? 1003 : 5000)
    wrapped.data = body?.data
    wrapped.httpStatus = status
    return Promise.reject(wrapped)
  }
)

export default http
