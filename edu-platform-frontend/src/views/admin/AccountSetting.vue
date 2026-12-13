<template>
  <div class="page">
    <div class="page-head">
      <h2>账号设置</h2>
    </div>

    <el-empty v-if="session.userId === null" description="请先在顶栏选择演示账号" />

    <div v-else class="flat-card account-card">
      <p class="label-caps">ACCOUNT</p>
      <h3 class="card-title">{{ session.name || '当前演示账号' }}</h3>
      <p class="account-line">角色：{{ roleText }}</p>
      <p class="account-line">
        用户 ID：<span class="data-value">{{ session.userId }}</span>
      </p>
      <p class="account-line">
        修改密码会真实写入数据库；演示模式不校验登录，但改密接口仍要求原密码正确。
      </p>
      <el-button type="primary" @click="dialogVisible = true">修改密码</el-button>
    </div>

    <ChangePasswordDialog v-model="dialogVisible" />
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import ChangePasswordDialog from '@/components/ChangePasswordDialog.vue'
import { useSessionStore } from '@/stores/session'

const session = useSessionStore()
const dialogVisible = ref(false)

const roleText = computed(() => {
  switch (session.role) {
    case 'admin':
      return '管理员'
    case 'teacher':
      return '教师'
    case 'student':
      return '学生'
    default:
      return '未选择'
  }
})
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}
.account-card {
  max-width: 560px;
}
.account-line {
  margin: 0 0 8px;
  font-size: 14px;
  line-height: 1.6;
}
</style>
