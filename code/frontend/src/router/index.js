import { createRouter, createWebHashHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuth, ROLE_LABEL } from '@/stores/auth'
import MainLayout from '@/components/MainLayout.vue'
import LoginView from '@/views/auth/LoginView.vue'
import { PORTAL_META, switchPortalForRole } from '@/portals/context'

/**
 * 按角色门户创建路由（PR #56）：
 * - 每个门户只注册自己的业务子路由，公共登录页复用；
 * - hash 路径保持 docs/09 §3.2 的原路径；
 * - 角色不匹配时保留会话并切换到对应角色入口。
 */
export function createPortalRouter(portalKey, children) {
  const portal = PORTAL_META[portalKey]
  if (!portal) throw new Error(`未知角色入口：${portalKey}`)

  const router = createRouter({
    history: createWebHashHistory(),
    routes: [
      {
        path: '/login',
        name: 'login',
        component: LoginView,
        meta: { public: true, uiCode: 'UI-01', title: '登录 / 注册' }
      },
      {
        path: '/',
        component: MainLayout,
        redirect: () => {
          const { isLoggedIn, state, getHomeRoute } = useAuth()
          if (!isLoggedIn.value || !portal.roles.includes(state.role)) return '/login'
          return getHomeRoute(state.role)
        },
        children
      },
      {
        path: '/:pathMatch(.*)*',
        redirect: '/'
      }
    ]
  })

  router.beforeEach((to) => {
    const { state, isLoggedIn, getHomeRoute } = useAuth()

    if (to.meta.public) {
      if (to.path === '/login' && isLoggedIn.value) {
        if (!portal.roles.includes(state.role)) {
          ElMessage.info(`已切换到${ROLE_LABEL[state.role] || state.role}入口`)
          switchPortalForRole(state.role)
          return false
        }
        return getHomeRoute(state.role)
      }
      return true
    }

    if (!isLoggedIn.value) {
      return { path: '/login', query: { redirect: to.fullPath } }
    }

    if (!portal.roles.includes(state.role)) {
      ElMessage.warning('当前账号属于其他角色入口，正在切换')
      switchPortalForRole(state.role)
      return false
    }

    const allowedRoles = to.meta.roles
    if (allowedRoles && allowedRoles.length > 0 && !allowedRoles.includes(state.role)) {
      ElMessage.warning('当前账号无此权限')
      return getHomeRoute(state.role)
    }

    return true
  })

  return router
}
