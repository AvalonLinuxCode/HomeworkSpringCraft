import { createRouter, createWebHistory } from 'vue-router'
import { useSessionStore } from '@/stores/session'
import type { Role } from '@/types'

// 路由分区：公开前台 / 登录 / admin / teacher / student。
const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/Login.vue'),
      meta: { public: true }
    },
    {
      path: '/',
      component: () => import('@/layouts/FrontLayout.vue'),
      meta: { public: true },
      children: [
        { path: '', name: 'home', component: () => import('@/views/front/Home.vue') },
        { path: 'courses', name: 'front-courses', component: () => import('@/views/front/CourseList.vue') },
        { path: 'courses/:id', name: 'front-course-detail', component: () => import('@/views/front/CourseDetail.vue') },
        { path: 'instructors', name: 'front-instructors', component: () => import('@/views/front/InstructorList.vue') },
        { path: 'instructors/:id', name: 'front-instructor-detail', component: () => import('@/views/front/InstructorDetail.vue') }
      ]
    },
    {
      path: '/admin',
      component: () => import('@/layouts/AdminLayout.vue'),
      meta: { role: 'admin' },
      children: [
        { path: '', redirect: '/admin/instructors' },
        { path: 'instructors', name: 'admin-instructors', component: () => import('@/views/admin/InstructorManage.vue') },
        { path: 'students', name: 'admin-students', component: () => import('@/views/admin/StudentManage.vue') },
        { path: 'classes', name: 'admin-classes', component: () => import('@/views/admin/ClassManage.vue') },
        { path: 'categories', name: 'admin-categories', component: () => import('@/views/admin/CategoryManage.vue') },
        { path: 'courses', name: 'admin-courses', component: () => import('@/views/admin/CourseManage.vue') },
        { path: 'banners', name: 'admin-banners', component: () => import('@/views/admin/BannerManage.vue') },
        { path: 'account', name: 'admin-account', component: () => import('@/views/admin/AccountSetting.vue') }
      ]
    },
    {
      path: '/teacher',
      component: () => import('@/layouts/TeacherLayout.vue'),
      meta: { role: 'teacher' },
      children: [
        { path: '', redirect: '/teacher/profile' },
        { path: 'profile', name: 'teacher-profile', component: () => import('@/views/teacher/TeacherProfile.vue') },
        { path: 'courses', name: 'teacher-courses', component: () => import('@/views/teacher/MyCourses.vue') },
        { path: 'grade-entry', name: 'teacher-grade-entry', component: () => import('@/views/teacher/GradeEntry.vue') },
        { path: 'class-ranking', name: 'teacher-class-ranking', component: () => import('@/views/teacher/ClassRanking.vue') },
        { path: 'course-grades', name: 'teacher-course-grades', component: () => import('@/views/teacher/CourseGrades.vue') },
        { path: 'yearly-average', name: 'teacher-yearly-average', component: () => import('@/views/teacher/YearlyAverage.vue') },
        { path: 'account', name: 'teacher-account', component: () => import('@/views/teacher/TeacherAccount.vue') }
      ]
    },
    {
      path: '/student',
      component: () => import('@/layouts/StudentLayout.vue'),
      meta: { role: 'student' },
      children: [
        { path: '', redirect: '/student/profile' },
        { path: 'profile', name: 'student-profile', component: () => import('@/views/student/StudentProfile.vue') },
        { path: 'courses', name: 'student-courses', component: () => import('@/views/student/MyCourses.vue') },
        // 兼容别名：选课列表与「我的选课」是同一页
        { path: 'enrollments', name: 'student-enrollments', redirect: '/student/courses' },
        { path: 'select', name: 'student-select', component: () => import('@/views/student/CourseSelect.vue') },
        { path: 'scores', name: 'student-scores', component: () => import('@/views/student/ScoreSheet.vue') },
        { path: 'account', name: 'student-account', component: () => import('@/views/student/StudentAccount.vue') }
      ]
    }
  ]
})

// 软守卫：演示身份只存浏览器本地，后端不校验、客户端可伪造 —— 这是「防误入」，不是鉴权。
// 🔴 useSessionStore() 只能在守卫函数体内调用：router/index.ts 被 main.ts 先 import，
//    时机早于 app.use(createPinia())，模块顶层取 store 会抛「no active Pinia」。
// 无环论证：唯一产生的跳转目标是 /login，而 /login 带 meta.public 命中规则 1，
//   重定向链长度 ≤ 1，图上为「非 public → /login → ∅」，无回边。
//   守卫只读 store、不写 store、不发请求；也明确不写「已登录访问 /login 就弹走」分支
//   —— 那是 login ⇄ 首页互踢的经典来源，且「停在登录页切换身份」是合法用法。
router.beforeEach((to) => {
  if (to.meta.public === true) return true
  const required = to.meta.role as Role | undefined
  if (!required) return true
  const session = useSessionStore()
  if (session.role !== required) return { path: '/login' }
  return true
})

export default router