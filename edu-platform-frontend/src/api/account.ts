import http from './client'
import type { ChangePasswordDTO } from '@/types'

export const accountApi = {
  /** 三身份共用的改密入口（演示态不鉴权，但改密真实写库）。 */
  changePassword(dto: ChangePasswordDTO) {
    return http.put<unknown, void>('/account/password', dto)
  }
}