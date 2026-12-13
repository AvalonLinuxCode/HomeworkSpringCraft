import http from './client'
import type {
  AdminClassDTO,
  AdminClassVO,
  PageResult,
  StudentDTO,
  StudentQuery,
  StudentVO
} from '@/types'

/** 管理员学生名单（A5-A8）。 */
export const adminStudentApi = {
  page(query: StudentQuery) {
    return http.get<unknown, PageResult<StudentVO>>('/admin/students', { params: query })
  },

  getById(id: number) {
    return http.get<unknown, StudentVO>(`/admin/students/${id}`)
  },

  create(dto: StudentDTO) {
    return http.post<unknown, number>('/admin/students', dto)
  },

  update(id: number, dto: StudentDTO) {
    return http.put<unknown, void>(`/admin/students/${id}`, dto)
  },

  remove(id: number) {
    return http.delete<unknown, void>(`/admin/students/${id}`)
  }
}

/** 行政班级 CRUD（学生名单与教师排名的组织维度）。 */
export const adminClassApi = {
  list() {
    return http.get<unknown, AdminClassVO[]>('/admin/classes')
  },

  getById(id: number) {
    return http.get<unknown, AdminClassVO>(`/admin/classes/${id}`)
  },

  create(dto: AdminClassDTO) {
    return http.post<unknown, number>('/admin/classes', dto)
  },

  update(id: number, dto: AdminClassDTO) {
    return http.put<unknown, void>(`/admin/classes/${id}`, dto)
  },

  remove(id: number) {
    return http.delete<unknown, void>(`/admin/classes/${id}`)
  }
}