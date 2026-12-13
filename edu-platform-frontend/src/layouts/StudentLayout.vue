<template>
  <RoleShell
    brand="教育平台 · 学生"
    title="在线教育平台 — 学生中心"
    :menus="menus"
  />
</template>

<script setup lang="ts">
import type { Component } from 'vue'
import RoleShell from './RoleShell.vue'
import { User, Reading, Collection, DataLine, Lock } from '@element-plus/icons-vue'

const menus: Array<{ path: string; label: string; icon: Component }> = [
  { path: '/student/profile', label: '个人信息', icon: User },
  { path: '/student/courses', label: '我的选课', icon: Reading },
  { path: '/student/select', label: '选课目录', icon: Collection },
  { path: '/student/scores', label: '成绩单', icon: DataLine },
  { path: '/student/account', label: '账号设置', icon: Lock }
]
</script>