/// <reference types="vite/client" />

import type { Role } from './src/types'

// 本文件是模块：`declare module 'vue-router'` 必须是模块增强（module augmentation），
// 不能在全局脚本里声明同名模块，否则会遮蔽 vue-router 的真实导出。
export {}

declare module '*.vue' {
  import type { DefineComponent } from 'vue'
  const component: DefineComponent<{}, {}, any>
  export default component
}

declare module 'vue-router' {
  interface RouteMeta {
    /** 公开区（前台浏览页、/login）：守卫第一条放行 —— 无环根基。 */
    public?: boolean
    /** 角色区所需身份；与 session.role 不符时唯一重定向目标是 /login。 */
    role?: Role
  }
}