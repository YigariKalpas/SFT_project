import PlaceholderPage from '@/components/PlaceholderPage.vue'
import StudentMeView from '@/views/student/StudentMeView.vue'

/** 学生端视图（UI-02 ~ UI-07）；路由路径与 docs/09 §3.2 保持一致。 */
export default [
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
  }
]
