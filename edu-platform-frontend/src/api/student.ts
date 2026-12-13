import http from './client'
import type {
  CatalogCourseVO,
  EnrollmentDTO,
  EnrollmentStatus,
  EnrollmentVO,
  PageResult,
  StudentProfileVO,
  StudentScoreSheetVO
} from '@/types'

export interface EnrollmentPageParams {
  academicYear?: string
  status?: EnrollmentStatus
  pageNum: number
  pageSize: number
}

export interface CatalogParams {
  keyword?: string
  categoryId?: number
  pageNum: number
  pageSize: number
}

/** 学生自助域：每个方法都把 studentId 作为显式参数，不做隐式身份注入。 */
export const studentApi = {
  profile(studentId: number) {
    return http.get<unknown, StudentProfileVO>('/student/profile', { params: { studentId } })
  },

  enrollments(studentId: number, params: EnrollmentPageParams) {
    return http.get<unknown, PageResult<EnrollmentVO>>('/student/enrollments', {
      params: { studentId, ...params }
    })
  },

  courseCatalog(studentId: number, params: CatalogParams) {
    return http.get<unknown, PageResult<CatalogCourseVO>>('/student/course-catalog', {
      params: { studentId, ...params }
    })
  },

  enroll(dto: EnrollmentDTO) {
    return http.post<unknown, void>('/student/enrollments', dto)
  },

  unenroll(enrollmentId: number, studentId: number) {
    return http.delete<unknown, void>(`/student/enrollments/${enrollmentId}`, {
      params: { studentId }
    })
  },

  scores(studentId: number, academicYear?: string) {
    return http.get<unknown, StudentScoreSheetVO>('/student/scores', {
      params: { studentId, academicYear }
    })
  }
}