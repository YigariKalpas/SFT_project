/**
 * I-14 前端开发演示用浏览器内 Mock（非生产认证 / 不写入后端数据库）。
 *
 * - 种子账号与 docs/07 一致，初始口令均为 Dd#123456；
 * - 覆盖 (1)(2) 登录注册 + (3) 资料 + (4) 地址簿 + (23) 骑手申请 + (24) 站长单级审核 + (25) 排班；
 * - 仅在开发模式（npm run dev）或显式 VITE_USE_MOCK=true 时启用。
 */
export const DEMO_PASSWORD = 'Dd#123456'

const LOCK_THRESHOLD = 5
const LOCK_MS = 10 * 60 * 1000

function todayStr() {
  const d = new Date()
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

function nowIso() {
  const d = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

function maskPhone(phone = '') {
  const digits = String(phone).replace(/\D/g, '')
  if (digits.length === 11) {
    return `${digits.slice(0, 3)}****${digits.slice(7)}`
  }
  return phone || '未填写'
}

// id 与 data-h2.sql 的种子账号保持一致，方便后续切到真实接口时核对身份。
const accounts = [
  { id: 1, username: 'admin', password: DEMO_PASSWORD, role: 'ADMIN', nickName: '系统管理员', phoneMasked: '138****0001' },
  { id: 2, username: 'station1', password: DEMO_PASSWORD, role: 'STATION', nickName: '东区站长', phoneMasked: '138****0002' },
  { id: 3, username: 'station2', password: DEMO_PASSWORD, role: 'STATION', nickName: '南区站长', phoneMasked: '138****0003' },
  { id: 4, username: 'student1', password: DEMO_PASSWORD, role: 'STUDENT', nickName: '林同学', phoneMasked: '138****6621' },
  { id: 5, username: 'student2', password: DEMO_PASSWORD, role: 'STUDENT', nickName: '周同学', phoneMasked: '139****9012' },
  { id: 6, username: 'rider1', password: DEMO_PASSWORD, role: 'RIDER', nickName: '骑手一', phoneMasked: '137****2222' }
]

const addresses = [
  { id: 1, userId: 4, building: '梅园 3 栋', room: '402', note: '宿管门口放货架', isDefault: true },
  { id: 2, userId: 4, building: '竹园 1 栋', room: '215', note: '工作日晚上在校', isDefault: false },
  { id: 3, userId: 5, building: '兰园 2 栋', room: '108', note: '', isDefault: true }
]

// rider_profile.id 唯一标识骑手（rider1 => rider_profile.id=1, user.id=6）
const riderProfiles = [
  {
    id: 1,
    userId: 6,
    username: 'rider1',
    nickName: '骑手一',
    phoneMasked: '137****2222',
    studentNo: '202300106',
    slots: ['08:00-12:00', '14:00-20:00'],
    intent: '课余时间充裕，熟悉东区/南区宿舍路线',
    status: 'ACTIVE',
    rejectReason: '',
    appliedAt: '2026-12-15T09:20:00',
    reviewedAt: '2026-12-15T10:05:00'
  },
  {
    id: 2,
    userId: 5,
    username: 'student2',
    nickName: '周同学',
    phoneMasked: '139****9012',
    studentNo: '202300105',
    slots: ['12:00-14:00', '18:00-22:00'],
    intent: '申请勤工助学岗，晚上可稳定配送大件/易损件',
    status: 'PENDING',
    rejectReason: '',
    appliedAt: '2026-12-24T19:15:00',
    reviewedAt: ''
  }
]

const shifts = [
  { id: 1, riderId: 1, day: todayStr(), startTime: '08:00', endTime: '20:00', status: 'SCHEDULED' }
]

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

function findAccountById(userId) {
  return accounts.find((item) => item.id === Number(userId))
}

function serializeUser(account) {
  return {
    id: account.id,
    username: account.username,
    role: account.role,
    nickName: account.nickName || account.username,
    phoneMasked: account.phoneMasked || ''
  }
}

export async function mockRegister(payload = {}) {
  await wait(220)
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
  accounts.push({ id, username, password, role: 'STUDENT', nickName: username, phoneMasked: '' })
  return id
}

export async function mockLogin(payload = {}) {
  await wait(220)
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

export async function mockGetProfile(userId) {
  await wait(120)
  const acc = findAccountById(userId)
  if (!acc) throw apiError(1001, '登录已过期，请重新登录', { httpStatus: 401 })
  return serializeUser(acc)
}

export async function mockUpdateProfile(userId, payload = {}) {
  await wait(160)
  const acc = findAccountById(userId)
  if (!acc) throw apiError(1001, '登录已过期，请重新登录', { httpStatus: 401 })
  const nickName = String(payload.nickName ?? '').trim()
  const phoneMasked = String(payload.phoneMasked ?? '').trim()
  if (!nickName || nickName.length > 64) {
    throw apiError(1101, '昵称须为 1–64 个字符')
  }
  if (phoneMasked && phoneMasked.length > 32) {
    throw apiError(1101, '手机号长度不能超过 32 个字符')
  }
  if (phoneMasked && !/^1\d{10}$/.test(phoneMasked) && !/^1\d{2}\*{4}\d{4}$/.test(phoneMasked)) {
    throw apiError(1101, '手机号格式不正确（请输入 11 位手机号或脱敏格式）')
  }
  acc.nickName = nickName
  if (phoneMasked) {
    acc.phoneMasked = maskPhone(phoneMasked)
  } else {
    acc.phoneMasked = ''
  }
  return true
}

export async function mockListAddresses(userId) {
  await wait(120)
  return addresses
    .filter((item) => item.userId === Number(userId))
    .sort((a, b) => Number(b.isDefault) - Number(a.isDefault) || b.id - a.id)
    .map((item) => ({ ...item }))
}

export async function mockCreateAddress(userId, payload = {}) {
  await wait(160)
  const building = String(payload.building ?? '').trim()
  const room = String(payload.room ?? '').trim()
  const note = String(payload.note ?? '').trim()
  const isDefault = Boolean(payload.isDefault)

  if (!building || building.length > 32) throw apiError(1101, '楼栋不能为空且不超过 32 字')
  if (!room || room.length > 16) throw apiError(1101, '房间不能为空且不超过 16 字')

  const mine = addresses.filter((item) => item.userId === Number(userId))
  const shouldDefault = isDefault || mine.length === 0
  if (shouldDefault) {
    mine.forEach((item) => { item.isDefault = false })
  }
  const id = addresses.length ? Math.max(...addresses.map((item) => item.id)) + 1 : 1
  addresses.push({ id, userId: Number(userId), building, room, note: note.slice(0, 100), isDefault: shouldDefault })
  return id
}

export async function mockUpdateAddress(userId, id, payload = {}) {
  await wait(160)
  const target = addresses.find((item) => item.id === Number(id))
  if (!target) throw apiError(1101, '地址不存在')
  if (target.userId !== Number(userId)) throw apiError(1002, '当前账号无此权限', { httpStatus: 403 })

  const building = String(payload.building ?? target.building).trim()
  const room = String(payload.room ?? target.room).trim()
  const note = String(payload.note ?? target.note ?? '').trim()
  const isDefault = payload.isDefault === undefined ? target.isDefault : Boolean(payload.isDefault)

  if (!building || building.length > 32) throw apiError(1101, '楼栋不能为空且不超过 32 字')
  if (!room || room.length > 16) throw apiError(1101, '房间不能为空且不超过 16 字')

  if (isDefault) {
    addresses
      .filter((item) => item.userId === Number(userId))
      .forEach((item) => { item.isDefault = false })
  }
  target.building = building
  target.room = room
  target.note = note.slice(0, 100)
  target.isDefault = isDefault
  return true
}

export async function mockDeleteAddress(userId, id) {
  await wait(150)
  const idx = addresses.findIndex((item) => item.id === Number(id))
  if (idx < 0) throw apiError(1101, '地址不存在')
  if (addresses[idx].userId !== Number(userId)) throw apiError(1002, '当前账号无此权限', { httpStatus: 403 })
  const wasDefault = addresses[idx].isDefault
  addresses.splice(idx, 1)
  if (wasDefault) {
    const next = addresses.find((item) => item.userId === Number(userId))
    if (next) next.isDefault = true
  }
  return true
}

export async function mockGetMyRiderProfile(userId) {
  await wait(100)
  const profile = riderProfiles.find((item) => item.userId === Number(userId))
  if (!profile) return null
  const acc = findAccountById(userId)
  return {
    ...profile,
    nickName: acc?.nickName || profile.nickName,
    phoneMasked: acc?.phoneMasked || profile.phoneMasked || '',
    shifts: shifts.filter((s) => s.riderId === profile.id).map((s) => ({ ...s }))
  }
}

export async function mockApplyRider(userId, payload = {}) {
  await wait(220)
  const studentNo = String(payload.studentNo ?? '').trim()
  const slots = Array.isArray(payload.slots) ? payload.slots.filter(Boolean) : []
  const intent = String(payload.intent ?? '').trim()
  if (!studentNo || studentNo.length > 32) throw apiError(1101, '学号不能为空且不超过 32 位')
  if (!slots.length) throw apiError(1101, '请至少选择一个可排班时段')
  if (intent.length > 255) throw apiError(1101, '申请说明不超过 255 字')

  const existing = riderProfiles.find((item) => item.userId === Number(userId))
  if (existing && (existing.status === 'PENDING' || existing.status === 'ACTIVE')) {
    return { applicationId: existing.id, status: existing.status }
  }
  const acc = findAccountById(userId)
  if (existing && existing.status === 'REJECTED') {
    existing.studentNo = studentNo
    existing.slots = slots
    existing.intent = intent
    existing.status = 'PENDING'
    existing.rejectReason = ''
    existing.appliedAt = nowIso()
    return { applicationId: existing.id, status: existing.status }
  }
  const id = riderProfiles.length ? Math.max(...riderProfiles.map((item) => item.id)) + 1 : 1
  riderProfiles.push({
    id,
    userId: Number(userId),
    username: acc?.username || `user${userId}`,
    nickName: acc?.nickName || acc?.username || `用户${userId}`,
    phoneMasked: acc?.phoneMasked || '',
    studentNo,
    slots,
    intent,
    status: 'PENDING',
    rejectReason: '',
    appliedAt: nowIso(),
    reviewedAt: ''
  })
  return { applicationId: id, status: 'PENDING' }
}

export async function mockListRiderApplications() {
  await wait(120)
  return riderProfiles.map((item) => ({
    ...item,
    phoneMasked: item.phoneMasked || '',
    shifts: shifts.filter((s) => s.riderId === item.id).map((s) => ({ ...s }))
  }))
}

export async function mockReviewRider(id, payload = {}) {
  await wait(200)
  const target = riderProfiles.find((item) => item.id === Number(id))
  if (!target) throw apiError(1101, '申请记录不存在')
  if (target.status !== 'PENDING') {
    throw apiError(2002, '该申请已被处理，无法重复审核', { httpStatus: 200 })
  }
  const result = String(payload.result ?? '').toUpperCase()
  const reason = String(payload.reason ?? '').trim()
  if (result !== 'APPROVED' && result !== 'REJECTED') {
    throw apiError(1101, '审核结果须为 APPROVED 或 REJECTED')
  }
  if (result === 'REJECTED' && !reason) {
    throw apiError(1101, '驳回时必须填写原因')
  }
  target.reviewedAt = nowIso()
  if (result === 'APPROVED') {
    target.status = 'ACTIVE'
    target.rejectReason = ''
    const acc = findAccountById(target.userId)
    if (acc) acc.role = 'RIDER'
    return { role: 'RIDER' }
  }
  target.status = 'REJECTED'
  target.rejectReason = reason
  return { role: 'STUDENT' }
}

export async function mockCreateShift(payload = {}) {
  await wait(180)
  const riderId = Number(payload.riderId)
  const day = String(payload.day ?? '').trim()
  const start = String(payload.start ?? '').trim()
  const end = String(payload.end ?? '').trim()
  const rider = riderProfiles.find((item) => item.id === riderId)
  if (!rider) throw apiError(1101, '骑手档案不存在')
  if (rider.status !== 'ACTIVE') throw apiError(2101, '骑手未通过审核，不可排班', { httpStatus: 200 })
  if (!/^\d{4}-\d{2}-\d{2}$/.test(day)) throw apiError(1101, '日期格式须为 yyyy-MM-dd')
  if (!start || !end || start >= end) throw apiError(1101, '结束时间须晚于开始时间')

  const id = shifts.length ? Math.max(...shifts.map((item) => item.id)) + 1 : 1
  shifts.push({ id, riderId, day, startTime: start, endTime: end, status: 'SCHEDULED' })
  return { shiftId: id }
}
