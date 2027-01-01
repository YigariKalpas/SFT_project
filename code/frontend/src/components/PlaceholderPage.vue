<template>
  <div>
    <h1 class="dd-page-title">
      <el-tag size="small" type="info" style="margin-right: 8px">{{ meta.uiCode }}</el-tag>
      {{ meta.title }}
    </h1>

    <el-card shadow="never" class="dd-stub-card">
      <el-alert
        type="info"
        :closable="false"
        show-icon
        :title="`页面工程壳已就绪 · 计划归属：${meta.issue || '后续迭代'}`"
        :description="meta.desc || '按 docs/09-界面设计规约.md 与 docs/08-接口约束规约.md 后续迭代补全业务交互。'"
      />

      <div class="dd-stub-meta">
        <div class="dd-stub-row">
          <span class="dd-stub-label">当前路由：</span>
          <code>#{{ route.path }}</code>
        </div>
        <div class="dd-stub-row" v-if="meta.apis?.length">
          <span class="dd-stub-label">对接接口：</span>
          <el-tag
            v-for="api in meta.apis"
            :key="api"
            size="small"
            effect="plain"
            style="margin-right: 6px; margin-bottom: 4px"
          >
            {{ api }}
          </el-tag>
        </div>
      </div>

      <div v-if="route.path === '/s-home'" class="dd-stub-actions">
        <el-button type="primary" @click="router.push('/s-publish')">进入发布代取 (UI-03)</el-button>
      </div>
      <div v-if="route.path === '/st-stats'" class="dd-stub-actions">
        <el-button type="primary" @click="router.push('/st-workdays')">查看有效日 (UI-21)</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
const meta = computed(() => route.meta || {})
</script>

<style scoped>
.dd-stub-card {
  border-radius: var(--dd-radius-card);
  border-color: var(--dd-divider);
}

.dd-stub-meta {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.dd-stub-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
}

.dd-stub-label {
  color: var(--dd-text-secondary);
  font-size: 13px;
}

.dd-stub-actions {
  margin-top: 16px;
}
</style>
