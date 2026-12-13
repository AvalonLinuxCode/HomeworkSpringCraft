<template>
  <div class="page">
    <div class="page-head">
      <h2>个人信息</h2>
    </div>

    <el-empty v-if="studentId === null" description="请先在顶栏选择演示账号" />

    <div v-else v-loading="loading">
      <template v-if="profile">
        <div class="stat-grid">
          <div class="flat-card stat-item">
            <span class="label-caps">已修总学分</span>
            <span class="data-value stat-value">{{ profile.totalCredits }}</span>
          </div>
          <div class="flat-card stat-item">
            <span class="label-caps">在选数</span>
            <span class="data-value stat-value">{{ profile.enrolledCount }}</span>
          </div>
          <div class="flat-card stat-item">
            <span class="label-caps">已修数</span>
            <span class="data-value stat-value">{{ profile.completedCount }}</span>
          </div>
          <div class="flat-card stat-item">
            <span class="label-caps">平均分</span>
            <span class="data-value stat-value">{{ fmt(profile.avgScore) }}</span>
          </div>
        </div>

        <div class="flat-card info-card">
          <div class="info-row">
            <span class="label-caps">学号</span>
            <span class="info-value">{{ profile.studentNo }}</span>
          </div>
          <div class="info-row">
            <span class="label-caps">姓名</span>
            <span class="info-value">{{ profile.name }}</span>
          </div>
          <div class="info-row">
            <span class="label-caps">性别</span>
            <span class="info-value">{{ profile.gender ?? '—' }}</span>
          </div>
          <div class="info-row">
            <span class="label-caps">班级</span>
            <span class="info-value">{{ profile.className ?? '未分班' }}</span>
          </div>
          <div class="info-row">
            <span class="label-caps">入学年</span>
            <span class="info-value">{{ profile.enrollmentYear ?? '—' }}</span>
          </div>
          <div class="info-row">
            <span class="label-caps">手机</span>
            <span class="info-value">{{ profile.phone ?? '—' }}</span>
          </div>
          <div class="info-row">
            <span class="label-caps">邮箱</span>
            <span class="info-value">{{ profile.email ?? '—' }}</span>
          </div>
          <div class="info-row">
            <span class="label-caps">登录账号</span>
            <span class="info-value">{{ profile.username ?? '无登录账号' }}</span>
          </div>
        </div>
      </template>

      <el-empty v-else-if="!loading" description="暂无个人信息" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { studentApi } from '@/api/student'
import { useSessionStore } from '@/stores/session'
import type { StudentProfileVO } from '@/types'

const session = useSessionStore()
const studentId = computed(() => session.studentId)

const profile = ref<StudentProfileVO | null>(null)
const loading = ref(false)

async function load() {
  const id = studentId.value
  if (id === null) {
    profile.value = null
    return
  }
  loading.value = true
  try {
    profile.value = await studentApi.profile(id)
  } catch {
    // client.ts 拦截器已提示
    profile.value = null
  } finally {
    loading.value = false
  }
}

function fmt(value: number | null): string {
  return value === null ? '—' : String(value)
}

watch(
  studentId,
  (id) => {
    if (id === null) {
      profile.value = null
      return
    }
    load()
  },
  { immediate: true }
)
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-16);
}
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--spacing-16);
  margin-bottom: var(--spacing-24);
}
.stat-item {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-8);
}
.stat-value {
  font-size: var(--text-heading-lg);
  line-height: 1;
}
.info-card {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--spacing-16) var(--spacing-32);
}
.info-row {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-8);
}
.info-value {
  font-size: var(--text-body);
  font-weight: var(--font-weight-bold);
}
@media (max-width: 900px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .info-card {
    grid-template-columns: 1fr;
  }
}
</style>
