import { ROLE_HOME } from '@/stores/auth'

/** 三个角色入口的元信息；入口 HTML 位于 code/frontend 根目录。 */
export const PORTAL_META = Object.freeze({
  student: { key: 'student', label: '学生端', roles: ['STUDENT'], entry: './student.html' },
  rider: { key: 'rider', label: '骑手端', roles: ['RIDER'], entry: './rider.html' },
  station: { key: 'station', label: '站长端', roles: ['STATION', 'ADMIN'], entry: './station.html' }
})

let activePortal = 'student'

export function setActivePortal(key) {
  if (PORTAL_META[key]) activePortal = key
}

export function getActivePortal() {
  return activePortal
}

export function portalForRole(role) {
  return Object.values(PORTAL_META).find((portal) => portal.roles.includes(role)) || null
}

/** 跨入口跳转：角色不匹配时保留登录态并切到对应角色入口首页。 */
export function switchPortalForRole(role) {
  const portal = portalForRole(role)
  if (!portal || !ROLE_HOME[role]) return false
  const target = new URL(portal.entry, window.location.href)
  window.location.href = `${target.href}#${ROLE_HOME[role]}`
  return true
}
