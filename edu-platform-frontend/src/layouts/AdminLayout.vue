<template>
  <RoleShell
    brand="教育平台 · 后台"
    title="在线教育平台 — 管理控制台"
    :menus="menus"
  />
</template>

<script setup lang="ts">
import type { Component } from 'vue'
import RoleShell from './RoleShell.vue'
import { User, UserFilled, School, Files, Reading, Picture, Lock } from '@element-plus/icons-vue'

const menus: Array<{ path: string; label: string; icon: Component }> = [
  { path: '/admin/instructors', label: '教师管理', icon: User },
  { path: '/admin/students', label: '学生管理', icon: UserFilled },
  { path: '/admin/classes', label: '班级管理', icon: School },
  { path: '/admin/categories', label: '分类管理', icon: Files },
  { path: '/admin/courses', label: '课程管理', icon: Reading },
  { path: '/admin/banners', label: '轮播管理', icon: Picture },
  { path: '/admin/account', label: '账号设置', icon: Lock }
]
</script>