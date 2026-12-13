<template>
  <el-container class="role-shell">
    <el-aside width="256px" class="role-aside">
      <div class="role-brand">{{ brand }}</div>
      <el-menu :default-active="activeMenu" router class="role-menu">
        <el-menu-item v-for="menu in menus" :key="menu.path" :index="menu.path">
          <el-icon><component :is="menu.icon" /></el-icon>
          <span>{{ menu.label }}</span>
        </el-menu-item>
      </el-menu>
      <div class="role-aside-foot">
        <el-link href="/" target="_blank">前往前台浏览 →</el-link>
      </div>
    </el-aside>

    <el-container>
      <el-header class="role-header" height="80px">
        <span class="role-title">{{ title }}</span>
        <div class="role-tools">
          <el-select
            :model-value="session.accountId ?? undefined"
            :disabled="session.accounts.length === 0"
            :loading="session.loading"
            placeholder="演示账号"
            style="width: 200px"
            @change="onAccountChange"
          >
            <el-option
              v-for="account in session.accounts"
              :key="account.id"
              :label="account.name"
              :value="account.id"
            />
          </el-select>
          <el-button @click="openPassword">修改密码</el-button>
          <el-button @click="switchIdentity">切换身份</el-button>
        </div>
      </el-header>

      <el-main class="role-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>

  <ChangePasswordDialog v-model="passwordVisible" />
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import type { Component } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useSessionStore } from '@/stores/session'
import ChangePasswordDialog from '@/components/ChangePasswordDialog.vue'

// 三套角色布局只留配置，外壳与样式统一在本组件 / design-system.css。
defineProps<{
  brand: string
  title: string
  menus: Array<{ path: string; label: string; icon: Component }>
}>()

const route = useRoute()
const activeMenu = computed(() => route.path)
const session = useSessionStore()
const passwordVisible = ref(false)

function onAccountChange(value: unknown) {
  if (typeof value !== 'number') return
  // 理论上账号列表已在，ensureAccounts 是刷新兜底（空列表时会补拉）。
  if (session.role) void session.ensureAccounts(session.role)
  session.switchAccount(value)
}

function openPassword() {
  if (session.userId === null) {
    ElMessage.warning('该演示账号无登录账号，改密不可用')
    return
  }
  passwordVisible.value = true
}

function switchIdentity() {
  session.logout()
}

onMounted(() => {
  if (session.role) void session.ensureAccounts(session.role)
})
</script>