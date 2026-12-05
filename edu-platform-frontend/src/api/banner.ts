import http from './client'
import type { BannerDTO, BannerVO } from '@/types'

export const bannerApi = {
  /** 后台：全量（含停用） */
  adminList() {
    return http.get<unknown, BannerVO[]>('/admin/banners')
  },

  /** 前台：仅启用，按 sortOrder 排序 */
  frontList() {
    return http.get<unknown, BannerVO[]>('/front/banners')
  },

  create(dto: BannerDTO) {
    return http.post<unknown, number>('/admin/banners', dto)
  },

  update(id: number, dto: BannerDTO) {
    return http.put<unknown, void>(`/admin/banners/${id}`, dto)
  },

  remove(id: number) {
    return http.delete<unknown, void>(`/admin/banners/${id}`)
  }
}
