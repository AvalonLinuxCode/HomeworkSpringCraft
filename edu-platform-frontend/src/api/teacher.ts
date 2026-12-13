import http from './client'
import type {
  AdminClassVO,
  ClassRankVO,
  CourseAverageVO,
  CourseGradeVO,
  GradeEntryDTO,
  GradeEntryResultVO,
  GradeEntryRowVO,
  PageResult,
  TeacherCourseDTO,
  TeacherProfileVO,
  TeachingCourseVO
} from '@/types'

export interface TeacherCourseQuery {
  status?: string
  pageNum: number
  pageSize: number
}

export interface ClassRankQuery {
  classId?: number
  /** true = 查「未分班」组（与 classId 互斥，由页面二选一）。 */
  unassigned?: boolean
  academicYear?: string
  pageNum: number
  pageSize: number
}

export interface CourseGradeQuery {
  academicYear?: string
  includeUngraded?: boolean
  pageNum: number
  pageSize: number
}

/** 教师自助域：每个方法都把 instructorId 作为显式参数。 */
export const teacherApi = {
  profile(instructorId: number) {
    return http.get<unknown, TeacherProfileVO>('/teacher/profile', { params: { instructorId } })
  },

  courses(instructorId: number, params: TeacherCourseQuery) {
    return http.get<unknown, PageResult<TeachingCourseVO>>('/teacher/courses', {
      params: { instructorId, ...params }
    })
  },

  createCourse(dto: TeacherCourseDTO) {
    return http.post<unknown, number>('/teacher/courses', dto)
  },

  cancelCourse(courseId: number, instructorId: number) {
    return http.post<unknown, void>(`/teacher/courses/${courseId}/cancel`, undefined, {
      params: { instructorId }
    })
  },

  classes(instructorId: number) {
    return http.get<unknown, AdminClassVO[]>('/teacher/classes', { params: { instructorId } })
  },

  classRankings(instructorId: number, params: ClassRankQuery) {
    return http.get<unknown, PageResult<ClassRankVO>>('/teacher/class-rankings', {
      params: { instructorId, ...params }
    })
  },

  courseGrades(courseId: number, instructorId: number, params: CourseGradeQuery) {
    return http.get<unknown, PageResult<CourseGradeVO>>(`/teacher/courses/${courseId}/grades`, {
      params: { instructorId, ...params }
    })
  },

  /** 录入页花名册（含未录分学生）。 */
  roster(courseId: number, instructorId: number, academicYear?: string) {
    return http.get<unknown, GradeEntryRowVO[]>(`/teacher/courses/${courseId}/roster`, {
      params: { instructorId, academicYear }
    })
  },

  saveGrades(courseId: number, instructorId: number, dto: GradeEntryDTO) {
    return http.put<unknown, GradeEntryResultVO>(`/teacher/courses/${courseId}/grades`, dto, {
      params: { instructorId }
    })
  },

  yearlyAverages(instructorId: number, academicYear: string) {
    return http.get<unknown, CourseAverageVO[]>('/teacher/yearly-averages', {
      params: { instructorId, academicYear }
    })
  }
}