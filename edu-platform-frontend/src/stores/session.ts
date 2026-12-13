import { defineStore } from 'pinia'
import { demoApi } from '@/api/demo'
import type { DemoAccount, Role } from '@/types'

// 演示身份的唯一事实来源：Pinia + localStorage。
// KEY 带版本号，旧结构脏数据一律视为未登录，不把应用卡死。
const KEY = 'edu.session.v1'

/** 各角色登录后的默认工作区。 */
const HOME: Record<Role, string> = {
  admin: '/admin/instructors',
  teacher: '/teacher/profile',
  student: '/student/profile'
}

interface PersistedSession {
  role: Role | null
  accounts: DemoAccount[]
  accountId: number | null
  userId: number | null
  name: string
}

function hydrate(): PersistedSession {
  const base: PersistedSession = {
    role: null,
    accounts: [],
    accountId: null,
    userId: null,
    name: ''
  }
  try {
    const raw = localStorage.getItem(KEY)
    if (!raw) return base
    const parsed = JSON.parse(raw) as Partial<PersistedSession>
    if (parsed.role === 'admin' || parsed.role === 'teacher' || parsed.role === 'student') {
      base.role = parsed.role
      if (Array.isArray(parsed.accounts)) base.accounts = parsed.accounts
      if (typeof parsed.accountId === 'number') base.accountId = parsed.accountId
      if (typeof parsed.userId === 'number') base.userId = parsed.userId
      if (typeof parsed.name === 'string') base.name = parsed.name
    }
  } catch {
    // 存储被禁用 / JSON 损坏 → 视为未登录，永不抛出、不弹提示。
  }
  return base
}

export const useSessionStore = defineStore('session', {
  state: () => ({
    ...hydrate(),
    loading: false
  }),

  getters: {
    isLoggedIn: (state) => state.role !== null,
    /** 教师工作区的显式身份参数（studentId 同理）。 */
    instructorId: (state): number | null =>
      state.role === 'teacher' ? state.accountId : null,
    studentId: (state): number | null => (state.role === 'student' ? state.accountId : null),
    homePath: (state): string => (state.role ? HOME[state.role] : '/login')
  },

  actions: {
    /**
     * 角色卡点击：先落 role 让守卫立刻认账，再拉取候选账号并自动取第一条。
     * 接口失败仍保留 role（守卫放行、页面显示空态），绝不把人锁在登录页。
     */
    async pickRole(role: Role) {
      this.role = role
      // 先清空旧角色的账号，避免接口失败时把上一个角色的 id 误当成本角色身份。
      this.accounts = []
      this.accountId = null
      this.userId = null
      this.name = ''
      this.persist()
      this.loading = true
      try {
        const accounts = await demoApi.accounts(role)
        // 连点两张身份卡时，丢弃已过期的响应，避免把别的角色账号当成本角色身份。
        if (this.role !== role) return
        this.accounts = accounts
        if (accounts.length > 0) {
          const first = accounts[0]
          this.accountId = first.id
          this.userId = first.userId
          this.name = first.name
        }
      } catch {
        // 拦截器已提示；保留 role 让用户能进入工作区（页面自行渲染空态）。
      } finally {
        this.loading = false
        this.persist()
      }
    },

    /** 顶栏切换演示账号。 */
    switchAccount(id: number) {
      const account = this.accounts.find((item) => item.id === id)
      if (!account) return
      this.accountId = account.id
      this.userId = account.userId
      this.name = account.name
      this.persist()
    },

    /** 刷新后 accounts 为空时补拉（布局 onMounted 调用）。 */
    async ensureAccounts(role: Role) {
      if (this.accounts.length > 0) return
      this.loading = true
      try {
        const accounts = await demoApi.accounts(role)
        if (this.role !== role) return
        this.accounts = accounts
        if (this.accountId === null && accounts.length > 0) {
          const first = accounts[0]
          this.accountId = first.id
          this.userId = first.userId
          this.name = first.name
        }
      } catch {
        // 同 pickRole：取不到账号不阻塞工作区，页面渲染空态。
      } finally {
        this.loading = false
        this.persist()
      }
    },

    /** 清空演示身份并回到登录页。 */
    logout() {
      this.role = null
      this.accounts = []
      this.accountId = null
      this.userId = null
      this.name = ''
      this.loading = false
      try {
        localStorage.removeItem(KEY)
      } catch {
        // 存储禁用 → 内存态已清空即可。
      }
      // 动态 import 避免 router → store → router 的静态循环依赖。
      void import('@/router').then(({ default: router }) => router.push('/login'))
    },

    /** 只在 action 里显式调用（不用 watch：首次 hydrate 写回会带脏值）。绝不存密码/摘要。 */
    persist() {
      try {
        const data: PersistedSession = {
          role: this.role,
          accounts: this.accounts,
          accountId: this.accountId,
          userId: this.userId,
          name: this.name
        }
        localStorage.setItem(KEY, JSON.stringify(data))
      } catch {
        // 存储禁用 / 配额已满 → 忽略，本次会话仍以内存态运行。
      }
    }
  }
})