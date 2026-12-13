<template>
  <div class="page">
    <div class="page-head">
      <h2>账号设置</h2>
    </div>

    <el-empty v-if="session.instructorId === null" description="请先在顶栏选择演示账号" />

    <template v-else>
      <div v-loading="loading" class="flat-card account-card">
        <template v-if="profile">
          <p class="label-caps">教师账号</p>
          <h3 class="account-name">{{ profile.name }}</h3>

          <div class="account-grid">
            <div class="account-item">
              <p class="label-caps">登录账号</p>
              <p class="account-value">{{ profile.username || '—' }}</p>
            </div>
            <div class="account-item">
              <p class="label-caps">邮箱</p>
              <p class="account-value">{{ profile.email || '—' }}</p>
            </div>
            <div class="account-item">
              <p class="label-caps">职称</p>
              <p class="account-value">{{ profile.title || '—' }}</p>
            </div>
            <div class="account-item">
              <p class="label-caps">登录状态</p>
              <p class="account-value">
                {{ session.userId === null ? '无登录账号' : '可修改密码' }}
              </p>
            </div>
          </div>
        </template>

        <el-empty v-else-if="!loading" description="暂无账号信息" />

        <div class="account-actions">
          <el-button type="primary" @click="openPassword">修改密码</el-button>
        </div>
      </div>
    </template>

    <ChangePasswordDialog v-model="passwordVisible" />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { teacherApi } from '@/api/teacher'
import { useSessionStore } from '@/stores/session'
import ChangePasswordDialog from '@/components/ChangePasswordDialog.vue'
import type { TeacherProfileVO } from '@/types'

const session = useSessionStore()

const profile = ref<TeacherProfileVO | null>(null)
const loading = ref(false)
const passwordVisible = ref(false)

async function bootstrap() {
  const instructorId = session.instructorId
  // 身份变化时先清空旧资料，避免接口失败后仍展示上一个演示账号的信息。
  profile.value = null
  if (instructorId === null) {
    loading.value = false
    return
  }
  loading.value = true
  try {
    profile.value = await teacherApi.profile(instructorId)
  } catch {
    // client.ts 拦截器已提示，这里不重复弹。
  } finally {
    loading.value = false
  }
}

function openPassword() {
  if (session.userId === null) {
    ElMessage.warning('该演示账号无登录账号，改密不可用')
    return
  }
  passwordVisible.value = true
}

onMounted(bootstrap)
watch(() => session.instructorId, () => void bootstrap())
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-16);
}
.account-card {
  max-width: 720px;
}
.account-name {
  margin-top: var(--spacing-unit);
}
.account-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--spacing-24);
  margin: var(--spacing-24) 0;
}
.account-value {
  margin-top: var(--spacing-unit);
  font-weight: var(--font-weight-bold);
}
.account-actions {
  margin-top: var(--spacing-24);
}
</style>
