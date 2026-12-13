import http from './client'
import type { DemoAccountVO, Role } from '@/types'

export const demoApi = {
  /** 三身份卡点进来后的候选演示账号。 */
  accounts(role: Role) {
    return http.get<unknown, DemoAccountVO[]>('/demo/accounts', { params: { role } })
  },

  /** 学年下拉：全仓第一条 DISTINCT，按学年倒序。 */
  academicYears() {
    return http.get<unknown, string[]>('/demo/academic-years')
  }
}