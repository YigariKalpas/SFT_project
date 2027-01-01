<template>
  <div class="dd-login-page">
    <div class="dd-login-shell">
      <!-- 左侧品牌区（UI-01，对齐 docs/09 §4.1） -->
      <section class="dd-brand-panel">
        <div class="dd-brand-badge">UI-01 · {{ portal.label }} · 校园驿站协同平台</div>
        <h1 class="dd-brand-title">递点 DiDian</h1>
        <p class="dd-brand-desc">
          学生 / 骑手 / 站长三端共用账号与接口契约，按角色独立入口运行，覆盖驿站仓配、代取派发与勤工助学计酬全流程。
        </p>

        <ul class="dd-rules-list">
          <li>只做 M 中件 / L 大件 / F 易损件；普通小件驿站自提</li>
          <li>固定五档价格 3 / 5 / 6 / 8 / 10 元，送达宿舍楼下</li>
          <li>每 15 分钟分批派发，60 秒确认，容量上限 6 分，无抢单</li>
          <li>日薪 100 元 / 有效工作日（≥20 kg 或 ≥10 件），月上限 15 天</li>
        </ul>
      </section>

      <!-- 右侧登录 / 注册卡片 -->
      <section class="dd-form-panel">
        <el-card shadow="never" class="dd-login-card">
          <el-tabs v-model="activeTab" stretch @tab-change="resetFeedback">
            <el-tab-pane label="登录" name="login" />
            <el-tab-pane label="注册（仅学生）" name="register" />
          </el-tabs>

          <el-alert
            v-if="activeTab === 'login' && lockSeconds > 0"
            type="error"
            :closable="false"
            show-icon
            :title="`登录失败次数过多，请 ${lockSeconds} 秒后重试（429 / 1003）`"
            style="margin-bottom: 14px"
          />

          <el-alert
            v-else-if="errorMsg"
            type="warning"
            :closable="true"
            show-icon
            :title="errorMsg"
            style="margin-bottom: 14px"
            @close="errorMsg = ''"
          />

          <el-form
            ref="formRef"
            :model="form"
            :rules="rules"
            label-position="top"
            @submit.prevent="handleSubmit"
          >
            <el-form-item label="用户名" prop="username">
              <el-input
                v-model="form.username"
                placeholder="3–32 位字符，如 student1"
                maxlength="32"
                clearable
                autocomplete="username"
              />
            </el-form-item>

            <el-form-item label="口令" prop="password">
              <el-input
                v-model="form.password"
                type="password"
                show-password
                placeholder="6–64 位字符"
                maxlength="64"
                autocomplete="current-password"
              />
            </el-form-item>

            <el-form-item v-if="activeTab === 'register'" label="注册角色">
              <el-tag type="primary">STUDENT（学生）</el-tag>
              <span class="dd-role-hint">骑手需登录后提交申请由站长单级审核</span>
            </el-form-item>

            <el-button
              type="primary"
              size="large"
              class="dd-submit-btn"
              :loading="loading"
              :disabled="isSubmitDisabled"
              native-type="submit"
            >
              {{ activeTab === 'login' ? '登录' : '注册学生账号' }}
            </el-button>
          </el-form>

          <!-- 演示账号快捷入口：Mock 模式直接走本地登录；真实模式走 /api/auth/login -->
          <div class="dd-demo-box">
            <div class="dd-demo-title">
              演示账号快速登录（{{ USING_MOCK ? 'Mock 模式 · 不请求后端' : '真实接口模式' }}）
            </div>
            <div class="dd-demo-btns">
              <el-button size="small" :disabled="loading" @click="loginWithDemo('student1')">学生 student1</el-button>
              <el-button size="small" :disabled="loading" @click="loginWithDemo('rider1')">骑手 rider1</el-button>
              <el-button size="small" :disabled="loading" @click="loginWithDemo('station1')">站长 station1</el-button>
            </div>
            <div class="dd-demo-note">
              <template v-if="USING_MOCK">
                种子账号口令统一为 <code>Dd#123456</code>。Mock 仅用于前端演示：注册账号只保存在当前页面内存中，刷新即重置，不写入后端数据库。
              </template>
              <template v-else>
                真实接口为 <code>POST /api/auth/login</code> / <code>/api/auth/register</code>。当前仓库 <code>main</code> 的 <code>AuthService</code> 仍是 <code>TODO(I-10)</code>，待 I-10 合入后才能完成真实登录。
              </template>
            </div>
          </div>
        </el-card>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { loginApi, registerApi, USING_MOCK } from '@/api/auth'
import { DEMO_PASSWORD } from '@/api/mock'
import { useAuth, ROLE_LABEL } from '@/stores/auth'
import { getActivePortal, PORTAL_META, switchPortalForRole } from '@/portals/context'

const route = useRoute()
const router = useRouter()
const { setSession, getHomeRoute } = useAuth()
const portal = PORTAL_META[getActivePortal()]

const activeTab = ref('login')
const formRef = ref(null)
const loading = ref(false)
const errorMsg = ref('')
const lockSeconds = ref(0)
let lockTimer = null

const form = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 32, message: '用户名长度须为 3–32 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入口令', trigger: 'blur' },
    { min: 6, max: 64, message: '口令长度须为 6–64 个字符', trigger: 'blur' }
  ]
}

const isSubmitDisabled = computed(() => {
  if (lockSeconds.value > 0 && activeTab.value === 'login') return true
  return form.username.trim().length < 3 || form.password.length < 6
})

function resetFeedback() {
  errorMsg.value = ''
}

function startLockCountdown(seconds = 600) {
  stopLockCountdown()
  lockSeconds.value = Math.max(1, Math.floor(seconds))
  lockTimer = window.setInterval(() => {
    lockSeconds.value -= 1
    if (lockSeconds.value <= 0) {
      stopLockCountdown()
    }
  }, 1000)
}

function stopLockCountdown() {
  if (lockTimer !== null) {
    window.clearInterval(lockTimer)
    lockTimer = null
  }
  lockSeconds.value = 0
}

onBeforeUnmount(() => {
  stopLockCountdown()
})

async function handleSubmit() {
  if (!formRef.value || loading.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  loading.value = true
  errorMsg.value = ''

  try {
    if (activeTab.value === 'register') {
      const userId = await registerApi({
        username: form.username.trim(),
        password: form.password
      })
      ElMessage.success(`注册成功（userId=${userId}），请登录`)
      activeTab.value = 'login'
      return
    }

    const res = await loginApi({
      username: form.username.trim(),
      password: form.password
    })
    const normalizedRole = String(res.role || '').toUpperCase()
    setSession({
      token: res.token,
      role: normalizedRole,
      username: form.username.trim(),
      expiresIn: res.expiresIn || 7200
    })
    if (!portal.roles.includes(normalizedRole)) {
      ElMessage.info(`已切换到${ROLE_LABEL[normalizedRole] || normalizedRole}入口`)
      switchPortalForRole(normalizedRole)
      return
    }
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    const safeRedirect = redirect.startsWith('/') && !redirect.startsWith('//') && redirect !== '/login'
      ? redirect
      : ''
    router.replace(safeRedirect || getHomeRoute(res.role))
  } catch (err) {
    if (err.code === 1003 || err.httpStatus === 429) {
      const retry = err.data?.retryAfterSeconds || 600
      startLockCountdown(retry)
    } else if (err.code === 5000 && String(err.message).includes('TODO(I-10)')) {
      errorMsg.value = '后端注册/登录接口尚未合入（TODO I-10）；可在 .env.local 保持 VITE_USE_MOCK=true 使用 Mock 演示。'
    } else {
      errorMsg.value = err.message || '操作失败，请稍后重试'
    }
  } finally {
    loading.value = false
  }
}

async function loginWithDemo(username) {
  if (loading.value) return
  activeTab.value = 'login'
  errorMsg.value = ''
  form.username = username
  form.password = DEMO_PASSWORD
  formRef.value?.clearValidate()
  await handleSubmit()
}
</script>

<style scoped>
.dd-login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px 16px;
  background: linear-gradient(135deg, #ecf5ff 0%, #f5f7fa 55%, #ffffff 100%);
}

.dd-login-shell {
  width: 100%;
  max-width: 960px;
  display: grid;
  grid-template-columns: 1.15fr 1fr;
  gap: 24px;
  align-items: stretch;
}

.dd-brand-panel {
  padding: 36px 32px;
  border-radius: var(--dd-radius-card);
  background: var(--dd-primary);
  color: #ffffff;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.dd-brand-badge {
  display: inline-block;
  align-self: flex-start;
  padding: 4px 10px;
  border-radius: var(--dd-radius-pill);
  background: rgba(255, 255, 255, 0.2);
  font-size: 12px;
  margin-bottom: 14px;
}

.dd-brand-title {
  margin: 0 0 10px;
  font-size: 30px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.dd-brand-desc {
  margin: 0 0 24px;
  font-size: 14px;
  line-height: 1.7;
  color: rgba(255, 255, 255, 0.92);
}

.dd-rules-list {
  margin: 0;
  padding-left: 18px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.95);
}

.dd-form-panel {
  display: flex;
  align-items: center;
}

.dd-login-card {
  width: 100%;
  border-radius: var(--dd-radius-card);
  border-color: var(--dd-divider);
}

.dd-role-hint {
  margin-left: 8px;
  font-size: 12px;
  color: var(--dd-text-placeholder);
}

.dd-submit-btn {
  width: 100%;
  margin-top: 6px;
}

.dd-demo-box {
  margin-top: 20px;
  padding-top: 14px;
  border-top: 1px dashed var(--dd-border);
}

.dd-demo-title {
  font-size: 12px;
  color: var(--dd-text-secondary);
  margin-bottom: 8px;
}

.dd-demo-btns {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 8px;
}

.dd-demo-note {
  font-size: 12px;
  color: var(--dd-text-placeholder);
  line-height: 1.5;
}

@media (max-width: 900px) {
  .dd-login-shell {
    grid-template-columns: 1fr;
  }
  .dd-brand-panel {
    padding: 24px 20px;
  }
}
</style>
