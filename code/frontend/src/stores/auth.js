import { reactive, computed } from 'vue'

const STORAGE_KEY = 'didian_auth'

export const ROLE_HOME = Object.freeze({
  STUDENT: '/s-home',
  RIDER: '/r-dispatch',
  STATION: '/st-inbound',
  ADMIN: '/st-inbound'
})

export const ROLE_LABEL = Object.freeze({
  STUDENT: '学生',
  RIDER: '骑手',
  STATION: '站长',
  ADMIN: '管理员'
})

function decodeBase64Url(segment) {
  const normalized = segment.replace(/-/g, '+').replace(/_/g, '/')
  const padded = normalized.padEnd(Math.ceil(normalized.length / 4) * 4, '=')
  const binary = atob(padded)
  const bytes = Uint8Array.from(binary, (ch) => ch.charCodeAt(0))
  return new TextDecoder('utf-8').decode(bytes)
}

function parseUserIdFromToken(token) {
  if (!token || typeof token !== 'string') return null
  // Mock token 格式：mock.<ROLE>.<id>.<ts>
  if (token.startsWith('mock.')) {
    const parts = token.split('.')
    const id = Number(parts[2])
    return Number.isFinite(id) && id > 0 ? id : null
  }
  // 标准 JWT：按 base64url 规则补齐 padding 后读取 payload.sub（不做验签）
  const segments = token.split('.')
  if (segments.length === 3) {
    try {
      const payload = JSON.parse(decodeBase64Url(segments[1]))
      const sub = Number(payload?.sub)
      return Number.isFinite(sub) && sub > 0 ? sub : null
    } catch {
      return null
    }
  }
  return null
}

function emptySession() {
  return { token: '', role: '', username: '', userId: null, expiresAt: 0 }
}

function loadPersisted() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (!raw) return emptySession()
    const parsed = JSON.parse(raw)
    const valid = parsed
      && typeof parsed.token === 'string'
      && parsed.token.length > 0
      && Object.prototype.hasOwnProperty.call(ROLE_HOME, parsed.role)
      && Number(parsed.expiresAt) > Date.now()
    if (!valid) {
      localStorage.removeItem(STORAGE_KEY)
      return emptySession()
    }
    return {
      token: parsed.token,
      role: parsed.role,
      username: typeof parsed.username === 'string' ? parsed.username : '',
      userId: Number.isFinite(Number(parsed.userId)) && Number(parsed.userId) > 0
        ? Number(parsed.userId)
        : parseUserIdFromToken(parsed.token),
      expiresAt: Number(parsed.expiresAt)
    }
  } catch {
    return emptySession()
  }
}

const state = reactive(loadPersisted())

export function useAuth() {
  const isLoggedIn = computed(() => {
    if (!state.token) return false
    return Boolean(state.expiresAt) && Date.now() < state.expiresAt
  })

  function setSession({ token, role, username, userId, expiresIn = 7200 }) {
    const normalizedRole = String(role || '').toUpperCase()
    if (!ROLE_HOME[normalizedRole]) {
      throw new Error('登录返回的角色不受支持：' + role)
    }
    const seconds = Number(expiresIn) > 0 ? Number(expiresIn) : 7200
    state.token = token || ''
    state.role = normalizedRole
    state.username = username || ''
    state.userId = Number.isFinite(Number(userId)) && Number(userId) > 0
      ? Number(userId)
      : parseUserIdFromToken(token)
    state.expiresAt = Date.now() + seconds * 1000
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify({ ...state }))
    } catch {
      // 仅内存会话仍可完成本次演示；刷新后需要重新登录。
    }
  }

  function clearSession() {
    state.token = ''
    state.role = ''
    state.username = ''
    state.userId = null
    state.expiresAt = 0
    try {
      localStorage.removeItem(STORAGE_KEY)
    } catch {
      // localStorage 不可用时只清理内存态。
    }
  }

  function getHomeRoute(role = state.role) {
    return ROLE_HOME[role] || '/login'
  }

  return {
    state,
    isLoggedIn,
    setSession,
    clearSession,
    getHomeRoute
  }
}
