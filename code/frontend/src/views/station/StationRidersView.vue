<template>
  <div class="dd-riders-page">
    <div class="dd-header-row">
      <h1 class="dd-page-title">UI-19 站长 · 用户（骑手审核与排班）</h1>
      <el-tag v-if="USING_MOCK" type="warning" effect="light">Mock 演示模式 · 非生产认证</el-tag>
      <el-tag v-else type="info" effect="light">列表：Mock 演示 / 后续接口</el-tag>
    </div>

    <el-alert
      v-if="!USING_MOCK"
      type="warning"
      :closable="false"
      show-icon
      title="真实模式范围说明（CN-048）：28 组冻结接口不含待审申请与在岗骑手列表查询"
      description="真实模式仅可执行 (24) 审核与 (25) 排班动作；列表数据仅在 Mock 模式下提供演示，不会将空列表伪装为成功。如需真实列表查询接口，需另开 CN。"
      style="margin-bottom: 14px"
    />

    <el-row :gutter="16" v-loading="loading">
      <!-- 待审申请 -->
      <el-col :xs="24" :lg="13">
        <el-card shadow="never" class="dd-card">
          <template #header>
            <div class="dd-card-header">
              <span>待审骑手申请</span>
              <el-tag size="small" type="warning">接口 (24) · 单级审核</el-tag>
            </div>
          </template>

          <el-alert
            type="info"
            :closable="false"
            show-icon
            title="站长单级审核（无复审）：通过后状态为 ACTIVE 且 user.role=RIDER；驳回必填理由（reject_reason）"
            style="margin-bottom: 12px"
          />

          <el-table
            :data="pendingList"
            border
            stripe
            :empty-text="USING_MOCK ? '暂无待审核申请' : '真实模式无申请列表查询接口（CN-048），请切换 Mock 演示查看'"
          >
            <el-table-column label="申请人" min-width="110">
              <template #default="{ row }">
                <div>{{ row.nickName || row.username }}</div>
                <div class="dd-sub">{{ row.username }}</div>
              </template>
            </el-table-column>
            <el-table-column prop="studentNo" label="学号" width="115" />
            <el-table-column label="可排班时段" min-width="135">
              <template #default="{ row }">{{ (row.slots || []).join('、') || '—' }}</template>
            </el-table-column>
            <el-table-column label="申请时间" width="160">
              <template #default="{ row }">{{ formatTime(row.appliedAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="130" align="center">
              <template #default="{ row }">
                <el-button link type="success" size="small" @click="approve(row)">通过</el-button>
                <el-button link type="danger" size="small" @click="openReject(row)">驳回</el-button>
              </template>
            </el-table-column>
          </el-table>

          <div v-if="rejectedList.length" style="margin-top: 16px">
            <div class="dd-section-subtitle">已驳回记录</div>
            <el-table :data="rejectedList" border size="small">
              <el-table-column prop="username" label="账号" width="100" />
              <el-table-column prop="studentNo" label="学号" width="115" />
              <el-table-column prop="rejectReason" label="驳回原因" min-width="180" />
            </el-table>
          </div>
        </el-card>
      </el-col>

      <!-- 骑手档案与排班 -->
      <el-col :xs="24" :lg="11">
        <el-card shadow="never" class="dd-card">
          <template #header>
            <div class="dd-card-header">
              <span>在岗骑手与排班</span>
              <el-tag size="small" type="success">接口 (25)</el-tag>
            </div>
          </template>

          <el-table
            :data="activeRiders"
            border
            stripe
            size="small"
            :empty-text="USING_MOCK ? '暂无 ACTIVE 骑手' : '真实模式无在岗骑手列表查询接口（CN-048），请切换 Mock 演示查看'"
          >
            <el-table-column prop="id" label="rider_id" width="80" align="center" />
            <el-table-column label="骑手" min-width="120">
              <template #default="{ row }">
                <div>{{ row.nickName || row.username }}</div>
                <div class="dd-sub">{{ row.phoneMasked || '—' }}</div>
              </template>
            </el-table-column>
            <el-table-column label="排班" min-width="160">
              <template #default="{ row }">
                <div v-if="row.shifts?.length">
                  <div v-for="s in row.shifts" :key="s.id" class="dd-shift-line">
                    {{ s.day }} {{ s.startTime }}–{{ s.endTime }}
                  </div>
                </div>
                <span v-else class="dd-sub">未排班</span>
              </template>
            </el-table-column>
          </el-table>

          <el-divider content-position="left">新增排班</el-divider>

          <el-form ref="shiftFormRef" :model="shiftForm" :rules="shiftRules" label-width="80px" size="small">
            <el-form-item label="骑手" prop="riderId">
              <el-select
                v-model="shiftForm.riderId"
                filterable
                allow-create
                default-first-option
                :placeholder="USING_MOCK ? '请选择 ACTIVE 骑手' : '可输入 rider_profile.id（如 1）'"
                style="width: 100%"
              >
                <el-option
                  v-for="r in activeRiders"
                  :key="r.id"
                  :label="`${r.nickName || r.username} (rider_id=${r.id})`"
                  :value="r.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="日期" prop="day">
              <el-date-picker
                v-model="shiftForm.day"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="选择日期"
                style="width: 100%"
              />
            </el-form-item>
            <el-form-item label="时段" required>
              <div class="dd-time-range">
                <el-time-select
                  v-model="shiftForm.start"
                  start="06:00"
                  step="00:30"
                  end="22:00"
                  placeholder="开始"
                />
                <span>–</span>
                <el-time-select
                  v-model="shiftForm.end"
                  start="06:30"
                  step="00:30"
                  end="23:30"
                  placeholder="结束"
                />
              </div>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="shiftSaving" @click="saveShift">保存排班</el-button>
            </el-form-item>
          </el-form>
          <div class="dd-sub">说明：<code>rider_id</code> 统一指 <code>rider_profile.id</code>；未审核骑手不可接单（2101）。</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 驳回弹窗 -->
    <el-dialog v-model="rejectVisible" title="驳回骑手申请" width="420px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="驳回原因（必填，将写入 reject_reason）" required>
          <el-input
            v-model="rejectReason"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            placeholder="请填写具体驳回原因"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="reviewLoading" @click="confirmReject">确认驳回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { USING_MOCK } from '@/api/config'
import { listRiderApplicationsApi, reviewRiderApi, createShiftApi } from '@/api/user'

const loading = ref(false)
const records = ref([])
const rejectVisible = ref(false)
const rejectTarget = ref(null)
const rejectReason = ref('')
const reviewLoading = ref(false)

const shiftFormRef = ref()
const shiftSaving = ref(false)
const today = new Date()
const defaultDay = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`
const shiftForm = reactive({
  riderId: null,
  day: defaultDay,
  start: '08:00',
  end: '20:00'
})
const shiftRules = {
  riderId: [{ required: true, message: '请选择骑手', trigger: 'change' }],
  day: [{ required: true, message: '请选择日期', trigger: 'change' }]
}

const pendingList = computed(() => records.value.filter((item) => item.status === 'PENDING'))
const activeRiders = computed(() => records.value.filter((item) => item.status === 'ACTIVE'))
const rejectedList = computed(() => records.value.filter((item) => item.status === 'REJECTED'))

function formatTime(val) {
  return val ? String(val).replace('T', ' ').slice(0, 19) : '—'
}

async function load() {
  loading.value = true
  try {
    records.value = await listRiderApplicationsApi()
    if (!shiftForm.riderId && activeRiders.value.length) {
      shiftForm.riderId = activeRiders.value[0].id
    }
  } catch (err) {
    ElMessage.error(err.message || '加载骑手管理数据失败')
  } finally {
    loading.value = false
  }
}

async function approve(row) {
  try {
    await ElMessageBox.confirm(
      `确认通过「${row.nickName || row.username}（学号 ${row.studentNo}）」的骑手申请吗？通过后其角色将变更为 RIDER。`,
      '通过确认',
      { type: 'success', confirmButtonText: '通过', cancelButtonText: '取消' }
    )
    await reviewRiderApi(row.id, { result: 'APPROVED' })
    ElMessage.success('已审核通过，角色已更新为 RIDER')
    await load()
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error(err.message || '审核失败')
    }
  }
}

function openReject(row) {
  rejectTarget.value = row
  rejectReason.value = ''
  rejectVisible.value = true
}

async function confirmReject() {
  if (!rejectReason.value.trim()) {
    ElMessage.warning('请填写驳回原因')
    return
  }
  reviewLoading.value = true
  try {
    await reviewRiderApi(rejectTarget.value.id, {
      result: 'REJECTED',
      reason: rejectReason.value.trim()
    })
    ElMessage.success('已驳回申请')
    rejectVisible.value = false
    await load()
  } catch (err) {
    ElMessage.error(err.message || '驳回失败')
  } finally {
    reviewLoading.value = false
  }
}

async function saveShift() {
  await shiftFormRef.value?.validate()
  if (!shiftForm.start || !shiftForm.end || shiftForm.start >= shiftForm.end) {
    ElMessage.warning('结束时间须晚于开始时间')
    return
  }
  shiftSaving.value = true
  try {
    await createShiftApi({ ...shiftForm })
    ElMessage.success('排班已保存')
    await load()
  } catch (err) {
    ElMessage.error(err.message || '保存排班失败')
  } finally {
    shiftSaving.value = false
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

.dd-sub {
  font-size: 12px;
  color: var(--dd-text-placeholder);
}

.dd-section-subtitle {
  font-size: 13px;
  font-weight: 600;
  color: var(--dd-text-secondary);
  margin-bottom: 8px;
}

.dd-shift-line {
  font-size: 12px;
  color: var(--dd-text-primary);
}

.dd-time-range {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
}
</style>
