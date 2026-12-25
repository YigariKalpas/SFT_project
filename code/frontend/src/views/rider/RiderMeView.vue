<template>
  <div class="dd-rider-me">
    <div class="dd-header-row">
      <h1 class="dd-page-title">UI-13 骑手 · 我的</h1>
      <el-tag v-if="USING_MOCK" type="warning" effect="light">Mock 演示模式 · 非生产认证</el-tag>
    </div>

    <el-row :gutter="16" v-loading="loading">
      <el-col :xs="24" :md="10">
        <el-card shadow="never" class="dd-card">
          <template #header>
            <div class="dd-card-header">
              <span>骑手档案</span>
              <el-tag size="small" :type="statusTagType">{{ statusLabel }}</el-tag>
            </div>
          </template>

          <el-descriptions :column="1" border>
            <el-descriptions-item label="账号">{{ profile?.username || state.username }}</el-descriptions-item>
            <el-descriptions-item label="昵称">{{ profile?.nickname || '—' }}</el-descriptions-item>
            <el-descriptions-item label="骑手 ID">
              {{ profile?.id ?? '—' }}
              <span class="dd-hint">（统一指 rider_profile.id）</span>
            </el-descriptions-item>
            <el-descriptions-item label="学号">{{ profile?.studentNo || '—' }}</el-descriptions-item>
            <el-descriptions-item label="脱敏手机号">{{ profile?.maskedPhone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="审核机制">站长单级审核（无复审）</el-descriptions-item>
            <el-descriptions-item label="意向时段">
              {{ profile?.slots?.length ? profile.slots.join('、') : '—' }}
            </el-descriptions-item>
          </el-descriptions>

          <el-alert
            type="info"
            :closable="false"
            show-icon
            title="仅当天有排班且 ACTIVE 可被派发与确认（否则返回 2101）"
            style="margin-top: 14px"
          />

          <div class="dd-quick-links">
            <el-button size="small" type="primary" plain @click="$router.push('/r-today')">今日进度</el-button>
            <el-button size="small" plain @click="$router.push('/r-workdays')">本月有效日</el-button>
            <el-button size="small" plain @click="$router.push('/r-settlement')">月度结算</el-button>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="14">
        <el-card shadow="never" class="dd-card">
          <template #header>
            <div class="dd-card-header">
              <span>排班表</span>
              <el-tag size="small" type="success">接口 (25)</el-tag>
            </div>
          </template>

          <el-table :data="shifts" border stripe empty-text="当前暂无排班记录，请联系站长安排">
            <el-table-column prop="day" label="日期" width="130" />
            <el-table-column label="时段" min-width="150">
              <template #default="{ row }">{{ row.startTime }} – {{ row.endTime }}</template>
            </el-table-column>
            <el-table-column label="状态" width="110" align="center">
              <template #default>
                <el-tag type="success" size="small">已排班</el-tag>
              </template>
            </el-table-column>
          </el-table>

          <el-alert
            v-if="profile && profile.status !== 'ACTIVE'"
            type="warning"
            :closable="false"
            show-icon
            title="当前骑手状态非 ACTIVE，暂不能接单"
            style="margin-top: 14px"
          />
          <el-alert
            v-else-if="!USING_MOCK"
            type="info"
            :closable="false"
            show-icon
            title="真实模式下骑手档案查询待后端接口联调（#50 / #3 合并后启用）"
            style="margin-top: 14px"
          />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useAuth } from '@/stores/auth'
import { USING_MOCK } from '@/api/config'
import { getMyRiderProfileApi } from '@/api/user'

const { state } = useAuth()
const loading = ref(false)
const profile = ref(null)

const shifts = computed(() => profile.value?.shifts || [])
const statusLabel = computed(() => {
  const s = profile.value?.status
  if (s === 'ACTIVE') return 'ACTIVE（已通过）'
  if (s === 'PENDING') return 'PENDING（待审核）'
  if (s === 'REJECTED') return 'REJECTED（已驳回）'
  return '待联调'
})
const statusTagType = computed(() => {
  const s = profile.value?.status
  if (s === 'ACTIVE') return 'success'
  if (s === 'PENDING') return 'warning'
  if (s === 'REJECTED') return 'danger'
  return 'info'
})

async function load() {
  loading.value = true
  try {
    profile.value = await getMyRiderProfileApi(state.userId)
  } catch (err) {
    ElMessage.error(err.message || '加载骑手档案失败')
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.dd-header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.dd-header-row .dd-page-title {
  margin-bottom: 0;
}

.dd-card {
  border-radius: var(--dd-radius-card);
  border-color: var(--dd-divider);
}

.dd-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-weight: 600;
}

.dd-hint {
  font-size: 12px;
  color: var(--dd-text-placeholder);
  margin-left: 4px;
}

.dd-quick-links {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
}
</style>
