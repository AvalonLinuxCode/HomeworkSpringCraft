<template>
  <div class="page">
    <div class="page-head">
      <h2>账号设置</h2>
    </div>

    <el-empty v-if="studentId === null" description="请先在顶栏选择演示账号" />

    <div v-else class="account-grid">
      <div class="flat-card account-card">
        <span class="label-caps">当前演示身份</span>
        <p class="card-title">{{ session.name || '未选择' }}</p>
        <p class="card-desc">学生 · 学籍 ID {{ studentId }}</p>
      </div>

      <div class="flat-card account-card">
        <span class="label-caps">登录账号</span>
        <p class="card-title">
          {{ session.userId === null ? '无登录账号' : `用户 #${session.userId}` }}
        </p>
        <p class="card-desc">
          {{
            session.userId === null
              ? '该演示账号未关联 users 记录，改密不可用。'
              : '修改密码会真实写入数据库，请妥善保管新密码。'
          }}
        </p>
        <el-button type="primary" :disabled="session.userId === null" @click="passwordVisible = true">
          修改密码
        </el-button>
      </div>
    </div>

    <ChangePasswordDialog v-model="passwordVisible" />
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import ChangePasswordDialog from '@/components/ChangePasswordDialog.vue'
import { useSessionStore } from '@/stores/session'

const session = useSessionStore()
const studentId = computed(() => session.studentId)
const passwordVisible = ref(false)
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-16);
}
.account-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--spacing-16);
}
.account-card {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: var(--spacing-8);
}
.account-card .card-desc {
  margin-bottom: var(--spacing-8);
}
@media (max-width: 900px) {
  .account-grid {
    grid-template-columns: 1fr;
  }
}
</style>
