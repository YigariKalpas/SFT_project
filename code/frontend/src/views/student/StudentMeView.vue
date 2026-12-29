<template>
  <div class="dd-me-page">
    <div class="dd-me-header">
      <h1 class="dd-page-title">UI-07 我的 / 地址簿 / 骑手申请</h1>
      <el-tag v-if="USING_MOCK" type="warning" effect="light">Mock 演示模式 · 非生产认证</el-tag>
    </div>

    <el-row :gutter="16">
      <!-- 个人资料卡 -->
      <el-col :xs="24" :md="10">
        <el-card shadow="never" class="dd-card">
          <template #header>
            <div class="dd-card-header">
              <span>个人资料</span>
              <el-tag size="small" type="primary">接口 (3)</el-tag>
            </div>
          </template>

          <el-form
            ref="profileFormRef"
            :model="profileForm"
            :rules="profileRules"
            label-width="76px"
            v-loading="profileLoading"
          >
            <el-form-item label="账号">
              <span class="dd-readonly">{{ profileForm.username || state.username }}</span>
            </el-form-item>
            <el-form-item label="角色">
              <el-tag size="small" type="primary">{{ profileForm.role || state.role }}</el-tag>
            </el-form-item>
            <el-form-item label="昵称" prop="nickName">
              <el-input v-model="profileForm.nickName" maxlength="64" placeholder="请输入昵称" />
            </el-form-item>
            <el-form-item label="脱敏手机" prop="phoneMasked">
              <el-input
                v-model="profileForm.phoneMasked"
                maxlength="32"
                placeholder="11 位手机号或脱敏格式（如 138****6621）"
                clearable
              />
              <div class="dd-field-hint">当前脱敏展示：{{ profileForm.phoneMasked || '未填写' }}</div>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="profileSaving" @click="saveProfile">
                保存资料
              </el-button>
            </el-form-item>
          </el-form>
        </el-card>

        <!-- 勤工助学骑手申请 -->
        <el-card shadow="never" class="dd-card" style="margin-top: 16px">
          <template #header>
            <div class="dd-card-header">
              <span>勤工助学骑手申请</span>
              <el-tag size="small" type="success">接口 (23)</el-tag>
            </div>
          </template>

          <el-alert
            v-if="!USING_MOCK && !riderProfile"
            type="info"
            :closable="false"
            show-icon
            title="真实模式说明：28 组冻结接口不含本人申请状态查询；提交申请（接口 23）会直接写入后端"
            style="margin-bottom: 12px"
          />
          <el-alert
            v-else-if="riderProfile?.status === 'PENDING'"
            type="warning"
            :closable="false"
            show-icon
            title="申请已提交，等待站长单级审核"
            :description="`学号：${riderProfile.studentNo} · 可排班时段：${(riderProfile.slots || []).join('、')}`"
            style="margin-bottom: 12px"
          />
          <el-alert
            v-else-if="riderProfile?.status === 'ACTIVE'"
            type="success"
            :closable="false"
            show-icon
            title="已通过审核（ACTIVE）"
            description="请使用骑手角色重新登录后查看「派发清单 / 今日进度 / 我的排班」。"
            style="margin-bottom: 12px"
          />
          <el-alert
            v-else-if="riderProfile?.status === 'REJECTED'"
            type="error"
            :closable="false"
            show-icon
            title="上次申请已被驳回"
            :description="`驳回原因：${riderProfile.rejectReason || '未说明'}，可修改后重新提交`"
            style="margin-bottom: 12px"
          />

          <el-form
            ref="applyFormRef"
            :model="applyForm"
            :rules="applyRules"
            label-position="top"
          >
            <el-form-item label="学号" prop="studentNo">
              <el-input
                v-model="applyForm.studentNo"
                maxlength="32"
                placeholder="如 202300104"
                :disabled="isApplyLocked"
              />
            </el-form-item>
            <el-form-item label="可排班时段" prop="slots">
              <el-checkbox-group v-model="applyForm.slots" :disabled="isApplyLocked">
                <el-checkbox value="08:00-12:00">08:00-12:00</el-checkbox>
                <el-checkbox value="12:00-14:00">12:00-14:00</el-checkbox>
                <el-checkbox value="14:00-18:00">14:00-18:00</el-checkbox>
                <el-checkbox value="18:00-22:00">18:00-22:00</el-checkbox>
              </el-checkbox-group>
            </el-form-item>
            <el-form-item label="申请说明（可选）" prop="intent">
              <el-input
                v-model="applyForm.intent"
                type="textarea"
                :rows="2"
                maxlength="255"
                show-word-limit
                placeholder="简述课余时间、熟悉楼栋等"
                :disabled="isApplyLocked"
              />
            </el-form-item>
            <el-button
              type="primary"
              :loading="applySubmitting"
              :disabled="isApplyLocked"
              @click="submitRiderApply"
            >
              {{ riderProfile?.status === 'REJECTED' ? '重新提交申请' : '提交骑手申请' }}
            </el-button>
            <div class="dd-field-hint" style="margin-top: 8px">
              口径：站长单级审核，无复审；通过后角色变更为 <code>RIDER</code> 并可排班接单。
            </div>
          </el-form>
        </el-card>
      </el-col>

      <!-- 地址簿 -->
      <el-col :xs="24" :md="14">
        <el-card shadow="never" class="dd-card">
          <template #header>
            <div class="dd-card-header">
              <div>
                <span>宿舍地址簿</span>
                <el-tag size="small" type="primary" style="margin-left: 8px">接口 (4)</el-tag>
              </div>
              <el-button type="primary" size="small" @click="openAddressDialog()">新增地址</el-button>
            </div>
          </template>

          <el-alert
            type="info"
            :closable="false"
            show-icon
            title="默认地址唯一；代取件统一送达宿舍楼下（无楼层费）"
            style="margin-bottom: 12px"
          />

          <el-table :data="addresses" v-loading="addrLoading" border stripe empty-text="暂无地址，请点击右上角新增">
            <el-table-column prop="building" label="楼栋" min-width="120" />
            <el-table-column prop="room" label="房间" width="100" />
            <el-table-column prop="note" label="备注" min-width="140">
              <template #default="{ row }">{{ row.note || '—' }}</template>
            </el-table-column>
            <el-table-column label="默认" width="90" align="center">
              <template #default="{ row }">
                <el-tag v-if="row.isDefault" type="success" size="small">默认</el-tag>
                <span v-else class="dd-muted">—</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="210" align="center">
              <template #default="{ row }">
                <el-button
                  v-if="!row.isDefault"
                  link
                  type="success"
                  size="small"
                  @click="setDefaultAddress(row)"
                >
                  设为默认
                </el-button>
                <el-button link type="primary" size="small" @click="openAddressDialog(row)">编辑</el-button>
                <el-button link type="danger" size="small" @click="removeAddress(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <!-- 新增 / 编辑地址弹窗 -->
    <el-dialog
      v-model="addrDialogVisible"
      :title="addrEditingId ? '编辑地址' : '新增地址'"
      width="440px"
      destroy-on-close
    >
      <el-form ref="addrFormRef" :model="addrForm" :rules="addrRules" label-width="80px">
        <el-form-item label="楼栋" prop="building">
          <el-input v-model="addrForm.building" maxlength="32" placeholder="如 梅园 3 栋" />
        </el-form-item>
        <el-form-item label="房间" prop="room">
          <el-input v-model="addrForm.room" maxlength="16" placeholder="如 402" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="addrForm.note" maxlength="100" placeholder="可选，如宿管门口放货架" />
        </el-form-item>
        <el-form-item label="默认地址">
          <el-switch v-model="addrForm.isDefault" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addrDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="addrSaving" @click="saveAddress">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuth } from '@/stores/auth'
import { USING_MOCK } from '@/api/config'
import {
  getProfileApi,
  updateProfileApi,
  listAddressesApi,
  createAddressApi,
  updateAddressApi,
  deleteAddressApi,
  applyRiderApi,
  getMyRiderProfileApi
} from '@/api/user'

const { state } = useAuth()

// 个人资料
const profileFormRef = ref()
const profileLoading = ref(false)
const profileSaving = ref(false)
const profileForm = reactive({
  username: '',
  role: '',
  nickName: '',
  phoneMasked: ''
})
const profileRules = {
  nickName: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { max: 64, message: '昵称不能超过 64 个字符', trigger: 'blur' }
  ],
  phoneMasked: [
    {
      pattern: /^(|1\d{10}|1\d{2}\*{4}\d{4})$/,
      message: '请输入 11 位手机号或脱敏格式（如 138****6621）',
      trigger: 'blur'
    }
  ]
}

// 地址簿
const addresses = ref([])
const addrLoading = ref(false)
const addrDialogVisible = ref(false)
const addrSaving = ref(false)
const addrEditingId = ref(null)
const addrFormRef = ref()
const addrForm = reactive({ building: '', room: '', note: '', isDefault: false })
const addrRules = {
  building: [{ required: true, message: '请输入楼栋', trigger: 'blur' }],
  room: [{ required: true, message: '请输入房间号', trigger: 'blur' }]
}

// 骑手申请
const riderProfile = ref(null)
const applyFormRef = ref()
const applySubmitting = ref(false)
const applyForm = reactive({ studentNo: '', slots: [], intent: '' })
const applyRules = {
  studentNo: [{ required: true, message: '请输入学号', trigger: 'blur' }],
  slots: [{ type: 'array', required: true, message: '请至少选择一个可排班时段', trigger: 'change' }]
}
const isApplyLocked = computed(() => {
  const s = riderProfile.value?.status
  return s === 'PENDING' || s === 'ACTIVE'
})

async function loadAll() {
  profileLoading.value = true
  addrLoading.value = true
  try {
    const [profile, list, rider] = await Promise.all([
      getProfileApi(state.userId),
      listAddressesApi(state.userId),
      getMyRiderProfileApi(state.userId)
    ])
    if (profile) {
      profileForm.username = profile.username || state.username
      profileForm.role = profile.role || state.role
      profileForm.nickName = profile.nickName || ''
      profileForm.phoneMasked = profile.phoneMasked || ''
    }
    addresses.value = Array.isArray(list) ? list : []
    riderProfile.value = rider
    if (rider) {
      applyForm.studentNo = rider.studentNo || ''
      applyForm.slots = Array.isArray(rider.slots) ? [...rider.slots] : []
      applyForm.intent = rider.intent || ''
    }
  } catch (err) {
    ElMessage.error(err.message || '加载用户信息失败')
  } finally {
    profileLoading.value = false
    addrLoading.value = false
  }
}

async function saveProfile() {
  await profileFormRef.value?.validate()
  profileSaving.value = true
  try {
    await updateProfileApi(state.userId, {
      nickName: profileForm.nickName,
      phoneMasked: profileForm.phoneMasked
    })
    ElMessage.success('资料已保存')
    const refreshed = await getProfileApi(state.userId)
    if (refreshed) {
      profileForm.nickName = refreshed.nickName || ''
      profileForm.phoneMasked = refreshed.phoneMasked || ''
    }
  } catch (err) {
    ElMessage.error(err.message || '保存失败')
  } finally {
    profileSaving.value = false
  }
}

function openAddressDialog(row = null) {
  if (row) {
    addrEditingId.value = row.id
    addrForm.building = row.building
    addrForm.room = row.room
    addrForm.note = row.note || ''
    addrForm.isDefault = Boolean(row.isDefault)
  } else {
    addrEditingId.value = null
    addrForm.building = ''
    addrForm.room = ''
    addrForm.note = ''
    addrForm.isDefault = addresses.value.length === 0
  }
  addrDialogVisible.value = true
}

async function saveAddress() {
  await addrFormRef.value?.validate()
  addrSaving.value = true
  try {
    if (addrEditingId.value) {
      await updateAddressApi(state.userId, addrEditingId.value, { ...addrForm })
      ElMessage.success('地址已更新')
    } else {
      await createAddressApi(state.userId, { ...addrForm })
      ElMessage.success('地址已新增')
    }
    addrDialogVisible.value = false
    addresses.value = await listAddressesApi(state.userId)
  } catch (err) {
    ElMessage.error(err.message || '保存地址失败')
  } finally {
    addrSaving.value = false
  }
}

async function setDefaultAddress(row) {
  try {
    await updateAddressApi(state.userId, row.id, { ...row, isDefault: true })
    ElMessage.success('已设为默认地址')
    addresses.value = await listAddressesApi(state.userId)
  } catch (err) {
    ElMessage.error(err.message || '设置失败')
  }
}

async function removeAddress(row) {
  try {
    await ElMessageBox.confirm(`确认删除地址「${row.building} ${row.room}」吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
    await deleteAddressApi(state.userId, row.id)
    ElMessage.success('已删除地址')
    addresses.value = await listAddressesApi(state.userId)
  } catch (err) {
    if (err !== 'cancel') {
      ElMessage.error(err.message || '删除失败')
    }
  }
}

async function submitRiderApply() {
  await applyFormRef.value?.validate()
  applySubmitting.value = true
  try {
    const res = await applyRiderApi(state.userId, {
      studentNo: applyForm.studentNo,
      slots: applyForm.slots,
      intent: applyForm.intent
    })
    ElMessage.success(`申请已提交（状态：${res?.status || 'PENDING'}）`)
    riderProfile.value = (await getMyRiderProfileApi(state.userId)) || {
      id: res?.applicationId,
      studentNo: applyForm.studentNo,
      slots: [...applyForm.slots],
      intent: applyForm.intent,
      status: res?.status || 'PENDING'
    }
  } catch (err) {
    ElMessage.error(err.message || '提交申请失败')
  } finally {
    applySubmitting.value = false
  }
}

onMounted(loadAll)
</script>

<style scoped>
.dd-me-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.dd-me-header .dd-page-title {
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

.dd-readonly {
  color: var(--dd-text-primary);
  font-weight: 500;
}

.dd-field-hint {
  font-size: 12px;
  color: var(--dd-text-placeholder);
  margin-top: 4px;
}

.dd-muted {
  color: var(--dd-text-placeholder);
}
</style>
