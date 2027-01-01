import PlaceholderPage from '@/components/PlaceholderPage.vue'
import StationRidersView from '@/views/station/StationRidersView.vue'

/** 站长端视图（UI-14 ~ UI-21；ADMIN 复用站长入口）。 */
export default [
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
