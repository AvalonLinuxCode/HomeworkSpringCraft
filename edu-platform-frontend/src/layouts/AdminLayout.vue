<template>
  <el-container class="admin-shell">
    <el-aside width="256px" class="admin-aside">
      <div class="brand">教育平台 · 后台</div>
      <el-menu :default-active="activeMenu" router class="admin-menu">
        <el-menu-item index="/admin/instructors">
          <el-icon><User /></el-icon>
          <span>讲师管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/categories">
          <el-icon><Files /></el-icon>
          <span>分类管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/courses">
          <el-icon><Reading /></el-icon>
          <span>课程管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/banners">
          <el-icon><Picture /></el-icon>
          <span>轮播管理</span>
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="admin-header" height="80px">
        <span class="title">在线教育平台 — 管理控制台</span>
        <el-link href="/" target="_blank">前往前台 ↗</el-link>
      </el-header>
      <el-main class="admin-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { User, Files, Reading, Picture } from '@element-plus/icons-vue'

const route = useRoute()
const activeMenu = computed(() => route.path)
</script>

<style scoped>
.admin-shell {
  height: 100vh;
  background: #ffffff;
}
/* 侧栏 = 本页唯一的黑反转区块（design.md Surfaces） */
.admin-aside {
  background: #000000;
  color: #ffffff;
  border-right: 2px solid #000000;
}
.brand {
  height: 80px;
  display: flex;
  align-items: center;
  padding: 0 24px;
  font-size: 24px;
  line-height: 1.2;
  font-weight: 900;
  letter-spacing: -0.01em;
  color: #ffffff;
  border-bottom: 2px solid #ffffff;
}
.admin-menu {
  border: none;
}
.admin-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 32px;
  background: #ffffff;
  border-bottom: 2px solid #000000;
}
.title {
  font-size: 18px;
  font-weight: 700;
  color: #000000;
}
.admin-main {
  background: #ffffff;
  padding: 32px;
}
</style>
