import { createRouter, createWebHashHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuth } from '@/stores/auth'
import MainLayout from '@/components/MainLayout.vue'
import LoginView from '@/views/auth/LoginView.vue'
import PlaceholderPage from '@/components/PlaceholderPage.vue'
import StudentMeView from '@/views/student/StudentMeView.vue'
import RiderMeView from '@/views/rider/RiderMeView.vue'
import StationRidersView from '@/views/station/StationRidersView.vue'

/**
 * 路由严格对照 docs/09-界面设计规约.md §3.2（hash 路由与原型一致）
 */
const routes = [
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
      const { isLoggedIn, getHomeRoute } = useAuth()
      return isLoggedIn.value ? getHomeRoute() : '/login'
    },
    children: [
      // 学生视图（UI-02 ~ UI-07）
      {
        path: 's-home',
        name: 's-home',
        component: PlaceholderPage,
        meta: {
          roles: ['STUDENT'],
          uiCode: 'UI-02',
          title: '任务',
          issue: 'I-37',
          apis: ['(20) 试算', '(6) 发布', '(10) 我的任务'],
          desc: '按驿站分组展示可代取入口、五档价格表与最近任务。'
        }
      },
      {
        path: 's-publish',
        name: 's-publish',
        component: PlaceholderPage,
        meta: {
          roles: ['STUDENT'],
          uiCode: 'UI-03',
          title: '发布代取',
          issue: 'I-37',
          apis: ['(20) 试算', '(6) 发布'],
          desc: '填写驿站、运单后 4 位、6 位取件码、楼栋房间与件型（M/L/F），实时试算后提交。'
        }
      },
      {
        path: 's-tasks',
        name: 's-tasks',
        component: PlaceholderPage,
        meta: {
          roles: ['STUDENT'],
          uiCode: 'UI-04',
          title: '我的任务',
          issue: 'I-37',
          apis: ['(10) 我的任务', '(11) 确认收到', '(12) 取消（仅 PENDING）'],
          desc: '状态 tabs 与时间轴，支持确认收到与待派发取消。'
        }
      },
      {
        path: 's-parcels',
        name: 's-parcels',
        component: PlaceholderPage,
        meta: {
          roles: ['STUDENT'],
          uiCode: 'UI-05',
          title: '我的包裹',
          issue: 'I-37',
          apis: ['(18) 取件码查询', '(22) 消息'],
          desc: '待取包裹列表、取件码脱敏展示、库位与驿站营业时间。'
        }
      },
      {
        path: 's-messages',
        name: 's-messages',
        component: PlaceholderPage,
        meta: {
          roles: ['STUDENT'],
          uiCode: 'UI-06',
          title: '消息',
          issue: '后续迭代',
          apis: ['(22) GET /api/messages', 'POST /api/messages/{id}/read'],
          desc: '站内信列表（派发、催取、取件码通知）。'
        }
      },
      {
        path: 's-me',
        name: 's-me',
        component: StudentMeView,
        meta: {
          roles: ['STUDENT'],
          uiCode: 'UI-07',
          title: '我的 / 地址簿',
          issue: 'I-14',
          apis: ['(3) 资料', '(4) 地址簿', '(23) 骑手申请'],
          desc: '个人资料维护、默认唯一地址簿与勤工助学骑手申请入口。'
        }
      },

      // 骑手视图（UI-08 ~ UI-13 + 共用 UI-06）
      {
        path: 'r-dispatch',
        name: 'r-dispatch',
        component: PlaceholderPage,
        meta: {
          roles: ['RIDER'],
          uiCode: 'UI-08',
          title: '派发清单',
          issue: 'I-37',
          apis: ['(7) 派发清单', '(8) 确认', '(9) 拒接'],
          desc: '本批任务列表、容量分占用（M=2/L=4/F=3，上限 6 分）、60 秒确认倒计时与批量确认。'
        }
      },
      {
        path: 'r-progress',
        name: 'r-progress',
        component: PlaceholderPage,
        meta: {
          roles: ['RIDER'],
          uiCode: 'UI-09',
          title: '进行中',
          issue: 'I-37',
          apis: ['(10) 我的任务', '(11) 出发/送达'],
          desc: '已接单/配送中任务执行出发与送达。'
        }
      },
      {
        path: 'r-today',
        name: 'r-today',
        component: PlaceholderPage,
        meta: {
          roles: ['RIDER'],
          uiCode: 'UI-10',
          title: '今日进度',
          issue: 'I-44',
          apis: ['(26) GET /api/rider/today'],
          desc: '当日已送达重量/件数及距 20 kg 或 10 件有效日阈值差额。'
        }
      },
      {
        path: 'r-workdays',
        name: 'r-workdays',
        component: PlaceholderPage,
        meta: {
          roles: ['RIDER'],
          uiCode: 'UI-11',
          title: '本月有效日',
          issue: 'I-44',
          apis: ['(27) GET /api/rider/workdays', '(28) 月度补助'],
          desc: '月历视图仅标记绿色 VALID 有效日，展示 15 天封顶进度与补助预估。'
        }
      },
      {
        path: 'r-settlement',
        name: 'r-settlement',
        component: PlaceholderPage,
        meta: {
          roles: ['RIDER'],
          uiCode: 'UI-12',
          title: '结算',
          issue: '后续迭代',
          apis: ['(21) 结算单列表/确认', '(28) 月度补助'],
          desc: '月度补助单查询与确认（模拟支付）。'
        }
      },
      {
        path: 'r-messages',
        name: 'r-messages',
        component: PlaceholderPage,
        meta: {
          roles: ['RIDER'],
          uiCode: 'UI-06',
          title: '消息',
          issue: '后续迭代',
          apis: ['(22) GET /api/messages'],
          desc: '站内信通知列表。'
        }
      },
      {
        path: 'r-me',
        name: 'r-me',
        component: RiderMeView,
        meta: {
          roles: ['RIDER'],
          uiCode: 'UI-13',
          title: '我的',
          issue: 'I-14',
          apis: ['(23)-(26) 骑手档案与排班'],
          desc: '骑手档案、审核状态与今日排班信息。'
        }
      },

      // 站长视图（UI-14 ~ UI-21）
      {
        path: 'st-inbound',
        name: 'st-inbound',
        component: PlaceholderPage,
        meta: {
          roles: ['STATION', 'ADMIN'],
          uiCode: 'UI-14',
          title: '入库',
          issue: 'I-26',
          apis: ['(15) 入库', '(16) CSV 导入', '(17) 上架'],
          desc: '单条入库（拒小件/超重）、CSV 批量导入与错误清单下载。'
        }
      },
      {
        path: 'st-slots',
        name: 'st-slots',
        component: PlaceholderPage,
        meta: {
          roles: ['STATION', 'ADMIN'],
          uiCode: 'UI-15',
          title: '库位',
          issue: 'I-26',
          apis: ['(17) 上架'],
          desc: '推荐库位与上架列表（复用 recommendSlot/slotCode，CN-030）。'
        }
      },
      {
        path: 'st-pickup',
        name: 'st-pickup',
        component: PlaceholderPage,
        meta: {
          roles: ['STATION', 'ADMIN'],
          uiCode: 'UI-16',
          title: '取件',
          issue: 'I-26',
          apis: ['(18) 取件码核销'],
          desc: '6 位取件码或运单后 4 位 + 手机尾号人工核销（5 次错误锁 10 分钟）。'
        }
      },
      {
        path: 'st-overdue',
        name: 'st-overdue',
        component: PlaceholderPage,
        meta: {
          roles: ['STATION', 'ADMIN'],
          uiCode: 'UI-17',
          title: '滞留',
          issue: 'I-26',
          apis: ['(19) 滞留列表/退回'],
          desc: '滞留 3 天催取、7 天确认退回清单。'
        }
      },
      {
        path: 'st-batches',
        name: 'st-batches',
        component: PlaceholderPage,
        meta: {
          roles: ['STATION', 'ADMIN'],
          uiCode: 'UI-18',
          title: '批次',
          issue: '后续迭代',
          apis: ['(13) 手动触发批次', '(14) 批次列表/详情', '(12) 改派'],
          desc: '15 分钟窗口批次列表、手动触发与改派人工调度。'
        }
      },
      {
        path: 'st-riders',
        name: 'st-riders',
        component: StationRidersView,
        meta: {
          roles: ['STATION', 'ADMIN'],
          uiCode: 'UI-19',
          title: '用户（骑手管理）',
          issue: 'I-14',
          apis: ['(23) 申请', '(24) 单级审核', '(25) 排班'],
          desc: '骑手入驻单级审核（通过/驳回）与排班管理。'
        }
      },
      {
        path: 'st-stats',
        name: 'st-stats',
        component: PlaceholderPage,
        meta: {
          roles: ['STATION', 'ADMIN'],
          uiCode: 'UI-20',
          title: '统计（本期顺延）',
          issue: '本期顺延（CN-030）',
          apis: ['本期不交付/顺延（CN-030）'],
          desc: '运营 KPI 统计与进入有效日页的入口。'
        }
      },
      {
        path: 'st-workdays',
        name: 'st-workdays',
        component: PlaceholderPage,
        meta: {
          roles: ['STATION', 'ADMIN'],
          uiCode: 'UI-21',
          title: '有效日',
          issue: 'I-44',
          apis: ['(27) 有效日', '(28) 月度补助'],
          desc: '当日与当月有效日汇总（复核接口 I-43 本期顺延，CN-030）。'
        }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to) => {
  const { state, isLoggedIn, getHomeRoute } = useAuth()

  if (to.meta.public) {
    if (to.path === '/login' && isLoggedIn.value) {
      return getHomeRoute()
    }
    return true
  }

  if (!isLoggedIn.value) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  const allowedRoles = to.meta.roles
  if (allowedRoles && allowedRoles.length > 0 && !allowedRoles.includes(state.role)) {
    ElMessage.warning('当前账号无此权限')
    return getHomeRoute()
  }

  return true
})

export default router
