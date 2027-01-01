import PlaceholderPage from '@/components/PlaceholderPage.vue'
import RiderMeView from '@/views/rider/RiderMeView.vue'

/** 骑手端视图（UI-08 ~ UI-13 + 共用 UI-06）。 */
export default [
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
  }
]
