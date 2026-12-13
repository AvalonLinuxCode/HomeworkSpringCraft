<template>
  <RoleShell
    brand="教育平台 · 教师"
    title="在线教育平台 — 教师工作台"
    :menus="menus"
  />
</template>

<script setup lang="ts">
import type { Component } from 'vue'
import RoleShell from './RoleShell.vue'
import { User, Reading, EditPen, Trophy, DataLine, TrendCharts, Lock } from '@element-plus/icons-vue'

const menus: Array<{ path: string; label: string; icon: Component }> = [
  { path: '/teacher/profile', label: '个人信息', icon: User },
  { path: '/teacher/courses', label: '我的课程', icon: Reading },
  { path: '/teacher/grade-entry', label: '成绩录入', icon: EditPen },
  { path: '/teacher/class-ranking', label: '班级排名', icon: Trophy },
  { path: '/teacher/course-grades', label: '课程成绩', icon: DataLine },
  { path: '/teacher/yearly-average', label: '学年汇总', icon: TrendCharts },
  { path: '/teacher/account', label: '账号设置', icon: Lock }
]
</script>