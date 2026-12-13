// 与后端 Result<T> / PageResult<T> / VO 一一对应的类型定义。

export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  total: number
  records: T[]
}

/** 演示身份（软守卫只做防误入，不是鉴权）。 */
export type Role = 'admin' | 'teacher' | 'student'

/** 选课/成绩状态，与后端 enrollment_status 枚举一致。 */
export type EnrollmentStatus = 'enrolled' | 'completed' | 'dropped'

/** 课程状态，与后端 course_status 枚举一致。 */
export type CourseStatus = 'draft' | 'published' | 'archived'

export interface InstructorVO {
  id: number
  userId: number | null
  name: string
  avatar: string | null
  title: string | null
  description: string | null
  createdAt: string
  updatedAt: string
}

export interface InstructorDTO {
  name: string
  avatar?: string | null
  title?: string | null
  description?: string | null
  /** 可选登录账号：非空时后端同事务建 users(role='teacher') 并回填 user_id。 */
  username?: string | null
  email?: string | null
  initialPassword?: string | null
}

export interface CourseVO {
  id: number
  title: string
  description: string | null
  price: number
  credit: number
  academicYear: string | null
  term: number | null
  schedule: string | null
  instructorId: number
  instructorName: string | null
  categoryId: number | null
  categoryName: string | null
  status: CourseStatus
  coverImage: string | null
  tags: string[]
  createdAt: string
  updatedAt: string
}

export interface CourseDetailVO extends CourseVO {
  details: string | null
}

export interface CourseDTO {
  title: string
  description?: string | null
  price: number
  /** 后端必填；旧表单尚未采集，先保持可选以免破坏既有页面编译。 */
  credit?: number | null
  academicYear?: string | null
  term?: number | null
  schedule?: string | null
  instructorId: number
  categoryId?: number | null
  coverImage?: string | null
  tags?: string[]
  details?: string | null
}

export interface CourseQuery {
  keyword?: string
  pageNum: number
  pageSize: number
  instructorId?: number
  categoryId?: number
  status?: string
  academicYear?: string
}

export interface CategoryVO {
  id: number
  name: string
  parentId: number | null
  sortOrder: number | null
  level: number | null
  children: CategoryVO[]
}

export interface CategoryDTO {
  name: string
  parentId?: number | null
  sortOrder?: number | null
}

export interface BannerVO {
  id: number
  title: string
  subtitle: string | null
  linkUrl: string | null
  sortOrder: number | null
  enabled: boolean
}

export interface BannerDTO {
  title: string
  subtitle?: string | null
  linkUrl?: string | null
  sortOrder?: number | null
  enabled?: boolean
}

// ---------------------------------------------------------------------------
// v0.4.0 三角色：演示、账号、管理员扩展
// ---------------------------------------------------------------------------

export interface DemoAccountVO {
  id: number
  userId: number
  name: string
  subtitle: string
}

/** session store 使用的别名（同一后端 VO）。 */
export type DemoAccount = DemoAccountVO

export interface ChangePasswordDTO {
  userId: number
  oldPassword: string
  newPassword: string
}

export interface AdminClassVO {
  id: number
  name: string
  gradeYear: number | null
  major: string | null
  headTeacherId: number | null
  headTeacherName: string | null
  studentCount: number
}

export interface AdminClassDTO {
  name: string
  gradeYear?: number | null
  major?: string | null
  headTeacherId?: number | null
}

export interface StudentVO {
  id: number
  studentNo: string
  name: string
  gender: string | null
  classId: number | null
  className: string | null
  enrollmentYear: number | null
  phone: string | null
  username: string | null
  email: string | null
  userId: number | null
  totalCredits: number
  createdAt: string
}

export interface StudentDTO {
  studentNo: string
  name: string
  gender?: string | null
  classId?: number | null
  enrollmentYear?: number | null
  phone?: string | null
  username?: string | null
  email?: string | null
  initialPassword?: string | null
}

export interface StudentQuery {
  keyword?: string
  classId?: number
  enrollmentYear?: number
  pageNum: number
  pageSize: number
}

export interface StudentProfileVO {
  studentId: number
  studentNo: string
  name: string
  gender: string | null
  className: string | null
  enrollmentYear: number | null
  phone: string | null
  username: string | null
  email: string | null
  userId: number | null
  totalCredits: number
  enrolledCount: number
  completedCount: number
  avgScore: number | null
}

// ---------------------------------------------------------------------------
// 教师域
// ---------------------------------------------------------------------------

export interface TeacherProfileVO {
  instructorId: number
  name: string
  title: string | null
  avatar: string | null
  description: string | null
  username: string | null
  email: string | null
  userId: number | null
  courseCount: number
  studentCount: number
  createdAt: string
}

export interface TeachingCourseVO {
  id: number
  title: string
  credit: number
  status: CourseStatus
  academicYear: string | null
  term: number | null
  schedule: string | null
  categoryName: string | null
  enrolledCount: number
  gradedCount: number
  avgScore: number | null
  createdAt: string
}

export interface TeacherCourseDTO {
  instructorId: number
  title: string
  description?: string | null
  price: number
  credit: number
  academicYear: string
  term: number
  schedule?: string | null
  categoryId?: number | null
  coverImage?: string | null
  tags?: string[]
  details?: string | null
}

export interface ClassRankVO {
  ranking: number | null
  studentId: number
  studentNo: string
  name: string
  className: string | null
  avgScore: number | null
  courseCount: number
  totalCredits: number
}

export interface CourseGradeVO {
  ranking: number | null
  studentId: number
  studentNo: string
  name: string
  className: string | null
  score: number | null
  credit: number
  status: EnrollmentStatus
  gradedAt: string | null
}

export interface CourseAverageVO {
  courseId: number
  title: string
  credit: number
  enrolledCount: number
  gradedCount: number
  avgScore: number | null
  maxScore: number | null
  minScore: number | null
  /** 0-100 的百分数，无数据为 null（区分「无数据」与「零分」）。 */
  passRate: number | null
}

export interface GradeEntryRowVO {
  studentId: number
  studentNo: string
  name: string
  className: string | null
  enrollmentId: number | null
  currentScore: number | null
  currentStatus: EnrollmentStatus
  credit: number
}

export interface GradeEntryItem {
  studentId: number
  score: number
}

export interface GradeEntryDTO {
  academicYear: string
  term: number
  items: GradeEntryItem[]
}

/** 录分回显的单个学生学分变化。 */
export interface CreditsVO {
  studentId: number
  name: string
  totalCreditsBefore: number
  totalCreditsAfter: number
}

export interface GradeEntryResultVO {
  updated: number
  skipped: number
  affectedStudents: number
  creditsAfter: CreditsVO[]
}

// ---------------------------------------------------------------------------
// 学生域
// ---------------------------------------------------------------------------

export interface EnrollmentVO {
  id: number
  courseId: number
  courseTitle: string
  credit: number
  status: EnrollmentStatus
  academicYear: string
  term: number
  schedule: string | null
  instructorName: string | null
  score: number | null
  gradedAt: string | null
  createdAt: string
}

export interface EnrollmentDTO {
  studentId: number
  courseId: number
}

export interface CatalogCourseVO {
  courseId: number
  title: string
  instructorName: string | null
  categoryName: string | null
  credit: number
  price: number
  academicYear: string | null
  term: number | null
  schedule: string | null
  enrolled: boolean
  enrollmentId: number | null
}

export interface StudentScoreVO {
  courseId: number
  courseTitle: string
  credit: number
  score: number
  gradeLevel: string
  term: number
  academicYear: string
  instructorName: string | null
  gradedAt: string | null
}

export interface StudentScoreSheetVO {
  academicYear: string | null
  weightedAverage: number | null
  simpleAverage: number | null
  totalCredits: number
  courseCount: number
  passCount: number
  records: StudentScoreVO[]
}