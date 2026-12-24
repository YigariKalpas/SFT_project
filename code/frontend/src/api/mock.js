/**
 * W1 前端工程壳的浏览器内 Mock（仅用于前端先行与课堂演示）。
 *
 * - 不发起网络请求，不写入后端数据库；
 * - 种子账号与 docs/07 一致，初始口令均为 Dd#123456；
 * - 仅用于联调前的界面走查；真实环境请设置 VITE_USE_MOCK=false。
 */
export const DEMO_PASSWORD = 'Dd#123456'

const LOCK_THRESHOLD = 5
const LOCK_MS = 10 * 60 * 1000

// id 与 data-h2.sql 的种子账号保持一致，方便后续切到真实接口时核对身份。
const accounts = [
  { id: 1, username: 'admin', password: DEMO_PASSWORD, role: 'ADMIN' },
  { id: 2, username: 'station1', password: DEMO_PASSWORD, role: 'STATION' },
  { id: 3, username: 'station2', password: DEMO_PASSWORD, role: 'STATION' },
  { id: 4, username: 'student1', password: DEMO_PASSWORD, role: 'STUDENT' },
  { id: 5, username: 'student2', password: DEMO_PASSWORD, role: 'STUDENT' },
  { id: 6, username: 'rider1', password: DEMO_PASSWORD, role: 'RIDER' }
]

// 演示注册的账号只保存在当前页面内存中，不持久化任何口令。
const registeredAccounts = []
const failureCounts = new Map()
const lockedUntil = new Map()

const wait = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

function apiError(code, message, { httpStatus = 400, data = null } = {}) {
  const error = new Error(message)
  error.code = code
  error.httpStatus = httpStatus
  error.data = data
  return error
}

export async function mockRegister(payload = {}) {
  await wait(260)
  const username = String(payload.username ?? '').trim()
  const password = String(payload.password ?? '')
  const role = payload.role ?? 'STUDENT'

  if (role !== 'STUDENT') {
    throw apiError(1101, '公开注册仅支持学生账号，骑手请登录后提交申请')
  }
  if (username.length < 3 || username.length > 32) {
    throw apiError(1101, '用户名长度须为 3–32 个字符')
  }
  if (password.length < 6 || password.length > 64) {
    throw apiError(1101, '口令长度须为 6–64 个字符')
  }
  if (accounts.some((item) => item.username === username)) {
    throw apiError(1101, '用户名已存在')
  }

  const id = Math.max(...accounts.map((item) => item.id)) + 1
  const account = { id, username, password, role: 'STUDENT' }
  accounts.push(account)
  registeredAccounts.push(account)
  return id
}

export async function mockLogin(payload = {}) {
  await wait(260)
  const username = String(payload.username ?? '').trim()
  const password = String(payload.password ?? '')
  const now = Date.now()
  const until = lockedUntil.get(username) ?? 0

  if (until > now) {
    const retryAfterSeconds = Math.ceil((until - now) / 1000)
    throw apiError(1003, `登录失败次数过多，请 ${retryAfterSeconds} 秒后重试`, {
      httpStatus: 429,
      data: { retryAfterSeconds }
    })
  }

  const account = accounts.find((item) => item.username === username)
  if (!account || account.password !== password) {
    const attempts = (failureCounts.get(username) ?? 0) + 1
    if (attempts >= LOCK_THRESHOLD) {
      failureCounts.delete(username)
      lockedUntil.set(username, now + LOCK_MS)
      throw apiError(1003, '登录失败次数过多，请 10 分钟后重试', {
        httpStatus: 429,
        data: { retryAfterSeconds: LOCK_MS / 1000 }
      })
    }
    failureCounts.set(username, attempts)
    throw apiError(1101, '用户名或密码错误')
  }

  failureCounts.delete(username)
  lockedUntil.delete(username)
  return {
    token: `mock.${account.role}.${account.id}.${now.toString(36)}`,
    role: account.role,
    expiresIn: 7200
  }
}
