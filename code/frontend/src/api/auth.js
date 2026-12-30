import http from './http'
import { USING_MOCK } from './config'
import { mockLogin, mockRegister } from './mock'

export { USING_MOCK }

/**
 * (1) 注册：公开仅允许 STUDENT（CN-030）
 */
export function registerApi(payload) {
  const body = {
    username: payload.username,
    password: payload.password,
    role: 'STUDENT'
  }
  return USING_MOCK ? mockRegister(body) : http.post('/auth/register', body)
}

/**
 * (2) 登录：返回 { token, role, expiresIn }
 */
export function loginApi(payload) {
  const body = {
    username: payload.username,
    password: payload.password
  }
  return USING_MOCK ? mockLogin(body) : http.post('/auth/login', body)
}
