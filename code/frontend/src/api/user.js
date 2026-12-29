import http from './http'
import { USING_MOCK } from './config'
import {
  mockGetProfile,
  mockUpdateProfile,
  mockListAddresses,
  mockCreateAddress,
  mockUpdateAddress,
  mockDeleteAddress,
  mockGetMyRiderProfile,
  mockApplyRider,
  mockListRiderApplications,
  mockReviewRider,
  mockCreateShift
} from './mock'

/**
 * (3) 个人资料查询/更新
 * 真实模式身份由 Bearer Token 解析（#50/#3 已合并，CN-049），不再传 userId 过渡参数。
 */
export function getProfileApi(userId) {
  return USING_MOCK
    ? mockGetProfile(userId)
    : http.get('/user/profile')
}

export function updateProfileApi(userId, payload) {
  const body = { nickName: payload.nickName, phoneMasked: payload.phoneMasked }
  return USING_MOCK
    ? mockUpdateProfile(userId, body)
    : http.put('/user/profile', body)
}

/**
 * (4) 地址簿 CRUD
 */
export function listAddressesApi(userId) {
  return USING_MOCK
    ? mockListAddresses(userId)
    : http.get('/user/address')
}

export function createAddressApi(userId, payload) {
  const body = {
    building: payload.building,
    room: payload.room,
    note: payload.note || '',
    isDefault: Boolean(payload.isDefault)
  }
  return USING_MOCK
    ? mockCreateAddress(userId, body)
    : http.post('/user/address', body)
}

export function updateAddressApi(userId, id, payload) {
  const body = {
    building: payload.building,
    room: payload.room,
    note: payload.note || '',
    isDefault: Boolean(payload.isDefault)
  }
  return USING_MOCK
    ? mockUpdateAddress(userId, id, body)
    : http.put(`/user/address/${id}`, body)
}

export function deleteAddressApi(userId, id) {
  return USING_MOCK
    ? mockDeleteAddress(userId, id)
    : http.delete(`/user/address/${id}`)
}

/**
 * (23) 勤工助学骑手申请（学生端）
 */
export function applyRiderApi(userId, payload) {
  const body = {
    studentNo: payload.studentNo,
    slots: payload.slots,
    intent: payload.intent || ''
  }
  return USING_MOCK ? mockApplyRider(userId, body) : http.post('/rider/apply', body)
}

/**
 * 获取当前登录用户的骑手档案
 * CN-048：28 组冻结接口不含骑手档案查询；真实模式返回 null 并由 UI-13 显式标注“Mock 演示/后续接口”。
 */
export function getMyRiderProfileApi(userId) {
  return USING_MOCK ? mockGetMyRiderProfile(userId) : Promise.resolve(null)
}

/**
 * 站长端：骑手申请与档案列表
 * CN-048：28 组冻结接口不含待审申请/骑手档案列表查询；真实模式返回 [] 并由 UI-19 显式标注“Mock 演示/后续接口”。
 */
export function listRiderApplicationsApi() {
  return USING_MOCK ? mockListRiderApplications() : Promise.resolve([])
}

/**
 * (24) 站长单级审核骑手申请：APPROVED / REJECTED
 */
export function reviewRiderApi(id, payload) {
  const body = {
    result: payload.result,
    reason: payload.reason || ''
  }
  return USING_MOCK ? mockReviewRider(id, body) : http.put(`/admin/rider/${id}/review`, body)
}

/**
 * (25) 站长新增排班
 */
export function createShiftApi(payload) {
  const body = {
    riderId: Number(payload.riderId),
    day: payload.day,
    start: payload.start,
    end: payload.end
  }
  return USING_MOCK ? mockCreateShift(body) : http.post('/shift', body)
}
