<template>
  <div class="login-shell">
    <div class="login-aside">
      <p class="label-caps">EDUPLATFORM · DEMO</p>
      <h1>选择一个身份<br />进入系统</h1>
      <p class="login-note">
        演示模式 · 无需密码。点击身份卡即进入对应工作区，可在顶栏切换演示账号。
      </p>
      <span class="accent-label accent-label--highlight">3 ROLES · 27 FEATURES · v0.4.0</span>
    </div>

    <div class="login-main">
      <div class="login-cards">
        <button
          v-for="card in cards"
          :key="card.role"
          type="button"
          class="flat-card flat-card--invert identity-card"
          @click="enter(card.role)"
        >
          <span class="accent-label" :class="card.accent">{{ card.tag }}</span>
          <h3>{{ card.name }}</h3>
          <p class="card-desc">{{ card.desc }}</p>
          <p class="label-caps">{{ accountLabel(card.role) }}</p>
          <span class="identity-card__go">进入 →</span>
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { demoApi } from '@/api/demo'
import { useSessionStore } from '@/stores/session'
import type { Role } from '@/types'

const session = useSessionStore()
const router = useRouter()

const cards: Array<{ role: Role; tag: string; name: string; desc: string; accent: string }> = [
  {
    role: 'admin',
    tag: 'ADMIN',
    name: '管理员',
    desc: '教师、学生、班级、课程、分类与轮播的全量管理，以及演示账号的密码维护。',
    accent: ''
  },
  {
    role: 'teacher',
    tag: 'TEACHER',
    name: '教师',
    desc: '维护个人资料，按课程表开课与取消，录入成绩并查看班级排名、课程成绩与学年汇总。',
    accent: 'accent-label--highlight'
  },
  {
    role: 'student',
    tag: 'STUDENT',
    name: '学生',
    desc: '浏览课程目录、选课退选，查看已修学分与各学年成绩单。',
    accent: 'accent-label--data'
  }
]

const counts = reactive<Record<Role, number | null>>({
  admin: null,
  teacher: null,
  student: null
})

function accountLabel(role: Role): string {
  const count = counts[role]
  return count === null ? '进入即选' : `${count} 个演示账号`
}

async function enter(role: Role) {
  await session.pickRole(role)
  await router.push(session.homePath)
}

onMounted(async () => {
  await Promise.all(
    cards.map(async (card) => {
      try {
        const accounts = await demoApi.accounts(card.role)
        counts[card.role] = accounts.length
      } catch {
        // 预取失败只影响「N 个演示账号」文案，卡片仍可点进（进入后再拉一次）。
        counts[card.role] = null
      }
    })
  )
})
</script>