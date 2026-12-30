<template>
  <div class="dd-layout">
    <header class="dd-header">
      <div class="dd-header-inner">
        <div class="dd-brand" @click="goHome">
          <span class="dd-brand-logo">递点</span>
          <span class="dd-brand-sub">DiDian</span>
          <el-tag size="small" :type="roleTagType" effect="light">{{ roleLabel }}</el-tag>
        </div>

        <nav class="dd-nav" aria-label="主导航">
          <router-link
            v-for="item in navItems"
            :key="item.path"
            :to="item.path"
            class="dd-nav-item"
            :class="{ active: activeNav === item.path }"
          >
            {{ item.label }}
          </router-link>
        </nav>

        <div class="dd-user">
          <el-tag v-if="USING_MOCK" size="small" type="warning" effect="plain">Mock 演示</el-tag>
          <span class="dd-username">{{ state.username || '未命名' }}</span>
          <el-button size="small" plain @click="handleLogout">退出</el-button>
        </div>
      </div>
    </header>

    <main class="dd-main">
      <div class="dd-page-container">
        <router-view />
      </div>
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuth, ROLE_LABEL } from '@/stores/auth'
import { USING_MOCK } from '@/api/config'

const route = useRoute()
const router = useRouter()
const { state, clearSession, getHomeRoute } = useAuth()

const NAV_BY_ROLE = {
  STUDENT: [
    { path: '/s-home', label: '任务' },
    { path: '/s-tasks', label: '我的任务' },
    { path: '/s-parcels', label: '我的包裹' },
    { path: '/s-messages', label: '消息' },
    { path: '/s-me', label: '我的' }
  ],
  RIDER: [
    { path: '/r-dispatch', label: '派发清单' },
    { path: '/r-progress', label: '进行中' },
    { path: '/r-today', label: '今日进度' },
    { path: '/r-workdays', label: '本月有效日' },
    { path: '/r-settlement', label: '结算' },
    { path: '/r-messages', label: '消息' },
    { path: '/r-me', label: '我的' }
  ],
  STATION: [
    { path: '/st-inbound', label: '入库' },
    { path: '/st-slots', label: '库位' },
    { path: '/st-pickup', label: '取件' },
    { path: '/st-overdue', label: '滞留' },
    { path: '/st-batches', label: '批次' },
    { path: '/st-riders', label: '用户' },
    { path: '/st-stats', label: '统计' }
  ],
  ADMIN: [
    { path: '/st-inbound', label: '入库' },
    { path: '/st-slots', label: '库位' },
    { path: '/st-pickup', label: '取件' },
    { path: '/st-overdue', label: '滞留' },
    { path: '/st-batches', label: '批次' },
    { path: '/st-riders', label: '用户' },
    { path: '/st-stats', label: '统计' }
  ]
}

const navItems = computed(() => NAV_BY_ROLE[state.role] || [])
const activeNav = computed(() => {
  if (route.path === '/s-publish') return '/s-home'
  if (route.path === '/st-workdays') return '/st-stats'
  return route.path
})
const roleLabel = computed(() => ROLE_LABEL[state.role] || state.role || '访客')
const roleTagType = computed(() => {
  if (state.role === 'STATION' || state.role === 'ADMIN') return 'warning'
  if (state.role === 'RIDER') return 'success'
  return 'primary'
})

function goHome() {
  router.push(getHomeRoute())
}

function handleLogout() {
  clearSession()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.dd-layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.dd-header {
  background: var(--dd-bg-card);
  border-bottom: 1px solid var(--dd-divider);
  position: sticky;
  top: 0;
  z-index: 20;
}

.dd-header-inner {
  max-width: var(--dd-content-max-width);
  margin: 0 auto;
  padding: 0 16px;
  height: 56px;
  display: flex;
  align-items: center;
  gap: 24px;
}

.dd-brand {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  flex-shrink: 0;
}

.dd-brand-logo {
  font-size: 18px;
  font-weight: 700;
  color: var(--dd-primary);
}

.dd-brand-sub {
  font-size: 12px;
  color: var(--dd-text-placeholder);
}

.dd-nav {
  display: flex;
  align-items: center;
  gap: 4px;
  overflow-x: auto;
  flex: 1;
}

.dd-nav-item {
  padding: 6px 12px;
  border-radius: var(--dd-radius-control);
  color: var(--dd-text-secondary);
  text-decoration: none;
  white-space: nowrap;
  font-size: 14px;
  transition: all 0.15s ease;
}

.dd-nav-item:hover {
  color: var(--dd-primary);
  background: #ecf5ff;
}

.dd-nav-item.active {
  color: var(--dd-primary);
  background: #ecf5ff;
  font-weight: 600;
}

.dd-user {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.dd-username {
  color: var(--dd-text-secondary);
  font-size: 13px;
}

.dd-main {
  flex: 1;
}

@media (max-width: 900px) {
  .dd-header-inner {
    gap: 12px;
  }
  .dd-username {
    display: none;
  }
}
</style>
