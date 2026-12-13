<template>
  <div class="page">
    <div class="page-head">
      <h2>个人信息</h2>
    </div>

    <el-empty v-if="session.instructorId === null" description="请先在顶栏选择演示账号" />

    <div v-else v-loading="loading">
      <template v-if="profile">
        <div class="flat-card profile-card">
          <div class="avatar">{{ initial }}</div>
          <div class="identity">
            <span class="accent-label accent-label--highlight">教师</span>
            <h3 class="card-title">{{ profile.name }}</h3>
            <p class="card-desc">{{ profile.title || '暂无职称' }}</p>
            <p class="card-desc">{{ profile.description || '暂无简介' }}</p>
          </div>
        </div>

        <div class="flat-card info-card">
          <div class="info-item">
            <span class="label-caps">登录账号</span>
            <span class="info-value">{{ profile.username || '未绑定' }}</span>
          </div>
          <div class="info-item">
            <span class="label-caps">邮箱</span>
            <span class="info-value">{{ profile.email || '未填写' }}</span>
          </div>
          <div class="info-item">
            <span class="label-caps">课程数</span>
            <span class="data-value">{{ profile.courseCount }}</span>
          </div>
          <div class="info-item">
            <span class="label-caps">学生数</span>
            <span class="data-value">{{ profile.studentCount }}</span>
          </div>
          <div class="info-item">
            <span class="label-caps">入职时间</span>
            <span class="info-value">{{ formatDate(profile.createdAt) }}</span>
          </div>
        </div>

        <p v-if="profile.userId === null" class="account-warning">
          <span class="accent-label accent-label--highlight">提示</span>
          该教师暂无登录账号，改密不可用。
        </p>
      </template>

      <el-empty v-else-if="!loading" description="讲师信息不存在" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { teacherApi } from '@/api/teacher'
import { useSessionStore } from '@/stores/session'
import type { TeacherProfileVO } from '@/types'

const session = useSessionStore()

const profile = ref<TeacherProfileVO | null>(null)
const loading = ref(false)

const initial = computed(() => (profile.value?.name ? profile.value.name.slice(0, 1) : '师'))

function formatDate(value: string): string {
  return value ? value.slice(0, 10) : '—'
}

async function load() {
  const instructorId = session.instructorId
  if (instructorId === null) {
    profile.value = null
    return
  }
  loading.value = true
  try {
    profile.value = await teacherApi.profile(instructorId)
  } catch {
    // client.ts 拦截器已按后端 message 提示，这里只落空态。
    profile.value = null
  } finally {
    loading.value = false
  }
}

onMounted(load)
watch(() => session.accountId, () => void load())
</script>

<style scoped>
.page-head {
  margin-bottom: 16px;
}

.profile-card {
  display: flex;
  align-items: flex-start;
  gap: 24px;
  margin-bottom: 16px;
}

.avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 auto;
  width: 88px;
  height: 88px;
  border: 2px solid var(--color-black);
  font-size: 36px;
  font-weight: var(--font-weight-bold);
}

.identity {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
}

.identity .card-title {
  margin: 4px 0 0;
}

.info-card {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 24px;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.info-value {
  font-weight: var(--font-weight-bold);
}

.account-warning {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 16px;
  font-weight: var(--font-weight-bold);
}
</style>
