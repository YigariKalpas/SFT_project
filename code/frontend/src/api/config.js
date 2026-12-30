/**
 * 前端运行模式开关（非生产认证提示）
 *
 * - 开发模式（npm run dev，import.meta.env.DEV === true）下，未配置 VITE_USE_MOCK 时默认启用浏览器内 Mock，
 *   便于后端 #50 / #3 尚未合入时先走查页面与交互；
 * - 生产构建（npm run build，import.meta.env.DEV === false）下，未显式设置 VITE_USE_MOCK=true 时
 *   默认关闭 Mock 并调用真实后端 /api，避免可部署产物误启用浏览器 Mock 登录。
 * - 如需打包纯演示版本，请显式执行：VITE_USE_MOCK=true npm run build（仅演示，非生产认证）。
 */
const rawFlag = import.meta.env.VITE_USE_MOCK
export const USING_MOCK =
  rawFlag !== undefined && rawFlag !== ''
    ? String(rawFlag).toLowerCase() === 'true'
    : Boolean(import.meta.env.DEV)
