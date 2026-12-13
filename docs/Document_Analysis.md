# Document_Analysis — 工程分析表

> 基于 `docs/客户需求.md` 深度梳理，覆盖需求、架构、设计、开发、分析全生命周期。

---

## 一、项目概览

| 维度 | 内容 |
|------|------|
| **项目名称** | Spring Boot 在线教育平台 |
| **项目类型** | 课程实验 / 软件工程全流程实践 |
| **技术栈** | Spring Boot 3.x + Vue 3 + Element Plus + PostgreSQL + IDEA + draw.io |
| **交付形态** | 需求文档 + UML 模型 + 可运行服务 + 实验报告 |
| **核心目标** | 从需求分析到开发上线的端到端软件工程实践 |

---

## 二、需求分析

### 2.1 功能模块分解

| 模块域 | 子模块 | 功能描述 | 优先级 |
|--------|--------|----------|--------|
| **后台** | 后台登录 | 管理员身份认证与权限入口 | P0 |
| | 讲师管理 | 讲师信息的增删改查（CRUD） | P0 |
| | 课程分类管理 | 课程分类体系的创建、编辑、层级维护 | P0 |
| | 课程管理 | 课程信息维护（标题、描述、价格、关联讲师/分类） | P0 |
| **前台** | 首页展示 | 推荐课程、热门讲师、分类导航 | P1 |
| | 前台登录/注册 | 学员用户注册与登录 | P0 |
| | 讲师列表 / 详情 | 讲师浏览、讲师主页（所授课程等） | P1 |
| | 课程列表 / 详情 | 课程浏览、课程详情页（章节、评价等） | P0 |
| | 课程支付 | 下单、支付流程（可对接模拟支付） | P1 |

### 2.2 非功能需求（隐含）

| 维度 | 要求 | 依据 |
|------|------|------|
| 可维护性 | 分层架构、清晰模块边界 | 软件工程课程目标 |
| 可扩展性 | 课程分类支持层级、讲师/课程可独立管理 | 业务增长预期 |
| 可用性 | 前后端分离，前台/后台独立访问 | 在线教育场景 |
| 安全性 | 登录认证、权限隔离（后台 vs 前台） | 需求文档明确 |

### 2.3 需求交付物清单

| # | 交付物 | 工具 | 对应阶段 |
|---|--------|------|----------|
| 1 | 需求规格说明书 / 用例说明文档 | 文本编辑器 | 需求分析 |
| 2 | 用例图（Use Case Diagram） | draw.io | 需求分析 |

### 2.4 v0.4.0 三角色功能模块增量

> v0.4.0 将 README TODO 的 27 条功能全量落地（管理员 13 / 教师 9 / 学生 5），按 **管理员 / 教师 / 学生** 三角色分层。登录页 `/login` 提供三身份卡，但服务端**不做身份鉴权**，属演示态；teacher / student 端点仅做课程归属校验。

| 角色 | 模块 | 功能描述 | 优先级 |
|------|------|----------|--------|
| **公共** | 登录入口 | `/login` 三身份卡（管理员 / 教师 / 学生），演示态直接进入 | P0 |
| | 演示数据 | 演示账号列表、可选学年（`GET /api/demo/accounts`、`GET /api/demo/academic-years`） | P1 |
| | 账号安全 | 修改登录密码，BCrypt 摘要写库 | P1 |
| **管理员** | 学生名单 | 学生学籍的增删改查、按行政班级筛选 | P0 |
| | 行政班级 | 行政班级的增删改查 | P0 |
| | 既有管理 | 讲师（含账号字段）、课程、分类、轮播管理 | P0 |
| **教师** | 个人档案 | 查看教师本人档案 | P1 |
| | 开课 / 取消开课 | 创建课程（草稿）与取消开课；校验课程归属，越权返回 403 | P0 |
| | 授课班级 | 查看本人所授课程涉及的班级 | P1 |
| | 成绩录入 | 按课程录入百分制成绩 | P0 |
| | 课程成绩 / 花名册 | 查看课程成绩册与选课名单 | P0 |
| | 班级排名 | 按班级统计成绩排名 | P1 |
| | 学年均分 | 按学年统计加权均分 | P1 |
| **学生** | 个人档案 | 查看学籍、行政班级与已修总学分 | P1 |
| | 选课 / 退选 | 浏览课程目录、选课、退选（退选写状态位，不删行） | P0 |
| | 我的课程 | 在选 / 已修 / 已退课程 | P0 |
| | 成绩册 | 查看成绩、学分与加权 / 简单均分 | P0 |

### 2.5 新增用例分析（v0.4.0）

| 用例编号 | 用例名称 | 参与者 | 前置条件 | 主流程 | 异常 / 约束 |
|----------|----------|--------|----------|--------|-------------|
| UC-01 | 学生名单与行政班级管理 | 管理员 | 已进入 `/admin` | 新增 / 编辑学生 → 指定行政班级 → 保存学籍 | 学生 `user_id` 唯一；班级被删除时学生的 `class_id` 置空 |
| UC-02 | 选课 | 学生 | 已登录演示身份 | 浏览课程目录 → 选择学年 / 学期 → 提交选课 | 同一学生 + 课程 + 学年 + 学期重复选课返回 400 |
| UC-03 | 退选 | 学生 | 存在在选记录 | 选择在选课程 → 退选 | 只把 `status` 置 `dropped`，保留历史行 |
| UC-04 | 成绩录入 | 教师 | 课程归属本人 | 选择课程 → 录入 0~100 成绩 → 提交 | 越权课程返回 403；重复录分受 `uk_enrollment` 约束 |
| UC-05 | 成绩册与学分统计 | 学生 / 教师 | 已有成绩 | 按课程或学生查看成绩 → 汇总学分 | 仅 `completed` 且 `score >= 60` 计学分 |
| UC-06 | 班级排名 | 教师 | 班级内有已录成绩 | 选择班级 → 按成绩排序 | 排名统计基于已录成绩（`score IS NOT NULL`） |
| UC-07 | 学年均分 | 教师 | 学年内有已录成绩 | 选择学年 → 计算加权均分与简单均分 | 加权均分按课程学分加权 |
| UC-08 | 登录与改密 | 管理员 / 教师 / 学生 | 持有演示账号 | 选择身份卡进入 → 修改密码 | 演示态不校验登录；改密后旧密码校验失败（400） |

---

## 三、体系结构设计

### 3.1 架构分层

```
┌─────────────────────────────────────────────┐
│                  客户端层                      │
│    浏览器 (前台)  │  浏览器 (后台管理)          │
├─────────────────────────────────────────────┤
│                Web 层 (Controller)            │
│    Spring MVC / REST API                     │
├─────────────────────────────────────────────┤
│                业务逻辑层 (Service)            │
│    讲师服务 · 课程服务 · 分类服务 · 支付服务    │
├─────────────────────────────────────────────┤
│                数据访问层 (DAO / Mapper)       │
│    MyBatis / Spring Data JPA                 │
├─────────────────────────────────────────────┤
│                数据存储层                      │
│    MySQL / Redis                             │
└─────────────────────────────────────────────┘
```

### 3.2 架构交付物

| # | 交付物 | 工具 |
|---|--------|------|
| 3 | 体系结构图 | draw.io |

---

## 四、详细设计

### 4.1 数据库设计分析

#### 核心实体识别（基于功能模块反推）

| 实体 | 关键字段 | 关联实体 | 说明 |
|------|----------|----------|------|
| `user` | id, username, password, email, role, created_at | — | 前台学员 + 后台管理员（role 区分） |
| `instructor` | id, name, avatar, title, description, created_at | courses | 讲师信息 |
| `category` | id, name, parent_id, sort_order, level | courses | 课程分类（支持树形层级） |
| `course` | id, title, description, price, instructor_id, category_id, status, created_at | instructor, category, orders | 课程主表 |
| `order` | id, user_id, course_id, amount, status, pay_time, created_at | user, course | 订单/支付记录 |

#### PostgreSQL 特性利用（可选增强）

| 特性 | 应用场景 | 示例 |
|------|----------|------|
| JSONB | 课程详情（动态字段：章节、评价、标签） | `course.details` 存 JSON |
| 数组 | 课程标签 | `course.tags TEXT[]` |
| 枚举 | 状态字段（status） | `course_status` ENUM |
| 全文搜索 | 课程搜索（标题 + 描述） | `tsvector` 索引 |
| 树形查询 | 分类层级（递归） | `WITH RECURSIVE` |

> 注：基础版本用标准字段即可，上述特性可作为扩展加分项。

#### 表关系

```
user          1:N  order
  │
  └── role: 'admin' / 'student'

instructor    1:N  course

category      1:N  category (自引用 parent_id)
    │
    └── 1:N  course

course        1:N  order
```

#### v0.4.0 数据模型增量（9 表 / 4 枚举）

在三角色分层与选课 / 成绩业务落地后，DDL 由 6 表扩展为 **9 表 / 4 枚举**。新增实体如下：

| 表 | 关键字段 | 关联 | 说明 |
|----|----------|------|------|
| `admin_class` | id, name(UNIQUE), grade_year, major, head_teacher_id | `head_teacher_id` → `instructor.id`；1:N `student` | 行政班级（学生归属的教学管理单位） |
| `student` | id, user_id(UNIQUE), student_no(UNIQUE), name, gender, class_id, enrollment_year, total_credits | `user_id` → `users.id`（1:1）；`class_id` → `admin_class.id`（N:1）；1:N `course_enrollment` | 学生学籍；账号字段留在 `users`，本表只存学籍维度 |
| `course_enrollment` | id, student_id, course_id, academic_year, term, score, status, graded_by | `student_id` → `student.id`；`course_id` → `course.id`；`graded_by` → `instructor.id` | 选课 + 成绩一表；`uk_enrollment(student_id, course_id, academic_year, term)`；退选写状态不删行 |

既有表扩列：

| 表 | 新增 / 变更字段 | 说明 |
|----|------------------|------|
| `users` | `role` 枚举扩展为 `admin / teacher / student` | 三角色账号统一在 `users`，教师 / 学生档案另表 1:1 关联 |
| `instructor` | `user_id`（UNIQUE，`ON DELETE SET NULL`） | 教师档案 ↔ 登录账号 1:1；账号删除后档案保留 |
| `course` | `credit`（0~20）、`academic_year`（`YYYY-YYYY`）、`term`（1 / 2）、`schedule` | 学分、开课学年 / 学期、课表摘要；学分为学生已修总学分的唯一数据源 |

**实体关系（v0.4.0 增量）**：

```
instructor     1:1  users             (instructor.user_id UNIQUE, ON DELETE SET NULL)
student        1:1  users             (student.user_id UNIQUE, ON DELETE CASCADE)
student        N:1  admin_class       (student.class_id, ON DELETE SET NULL)
student        1:N  course_enrollment (course_enrollment.student_id)
course         1:N  course_enrollment (course_enrollment.course_id)
instructor     1:N  course            (course.instructor_id)
instructor     1:N  admin_class       (admin_class.head_teacher_id, ON DELETE SET NULL)
```

**枚举类型（4 个）**：

| 枚举 | 取值 | 使用位置 |
|------|------|----------|
| `user_role` | `admin` / `teacher` / `student` | `users.role` |
| `course_status` | `draft` / `published` / `archived` | `course.status`（教师取消开课置 `archived`） |
| `order_status` | `pending` / `paid` / `cancelled` / `refunded` | `orders.status` |
| `enrollment_status` | `enrolled` / `completed` / `dropped` | `course_enrollment.status` |

**数据一致性约束**：

- `student.total_credits` 是**派生列**，只由同事务全量重算（`StudentMapper.recomputeTotalCredits`）维护，绝不做 `+=` 增量累加；改判不及格、退选、重复录入都能自动收敛。
- 选课记录以 `(student_id, course_id, academic_year, term)` 唯一，重复选课与重复录分由数据库天然拒绝。
- 退选只把 `status` 置 `dropped`，不删除行，保留按学年查询的成绩历史；`score >= 60` 才把该课程学分支计入已修总学分。

### 4.2 构件级设计（服务拆分）

| 服务 | 职责 | 接口示例 |
|------|------|----------|
| `InstructorService` | 讲师 CRUD | `list`, `getById`, `create`, `update`, `delete` |
| `CourseService` | 课程 CRUD + 上下架 | `list`, `getById`, `search`, `publish`, `unpublish` |
| `CategoryService` | 分类管理（含树形） | `listTree`, `add`, `update`, `delete` |
| `OrderService` | 订单创建与支付 | `create`, `pay`, `queryStatus` |
| `AuthService` | 登录注册（**不选**） | — |

> **开发范围约束**：需求明确要求"挑选登录以外的 1~2 个业务服务功能"，因此 `AuthService` 不纳入开发，优先选 `InstructorService` + `CourseService`。

### 4.3 UML 模型交付物

| # | 交付物 | 工具 | 类型 |
|---|--------|------|------|
| 4 | 类图（Class Diagram） | IDEA 插件自动生成 | 静态结构 |
| 5 | E-R 图 | draw.io | 数据模型 |
| 6 | 活动图（Activity Diagram） | draw.io | 业务流程 |

---

## 五、开发计划

### 5.1 服务开发范围

| 服务 | 是否开发 | 理由 |
|------|----------|------|
| 登录 / 注册 | ❌ 不开发 | 需求明确排除 |
| 讲师管理 | ✅ 开发 | 核心业务，CRUD 完整，易验证 |
| 课程管理 | ✅ 开发 | 核心业务，与讲师/分类关联，展示面广 |
| 课程分类管理 | ⚠️ 可选 | 依赖课程管理，可合并到课程服务 |
| 课程支付 | ⚠️ 可选 | 涉及第三方对接，可用模拟实现 |

### 5.2 开发任务分解

| 阶段 | 任务 | 产出 |
|------|------|------|
| 环境搭建 | Spring Boot 项目初始化、依赖配置 | 可运行空项目 |
| 数据层 | 建表 SQL、MyBatis Mapper / JPA Repository | 数据库连通 |
| 业务层 | InstructorService + CourseService 实现 | 服务接口可用 |
| 接口层 | REST Controller（前台 + 后台） | API 可调用 |
| 部署 | 打包、部署、验证 | 上线服务 |

### 5.3 技术选型（已确定）

#### 后端

| 技术 | 选型 | 理由 |
|------|------|------|
| 框架 | Spring Boot 3.x | 需求指定 |
| 数据库 | PostgreSQL 18.x | 开源纯粹(BSD/MIT)、ACID严格、JSONB支持、Spring Boot原生 |
| ORM | MyBatis-Plus | 简化 CRUD，适合教学 |
| 构建 | Maven | 标准 Java 项目构建 |
| API 文档 | Swagger / OpenAPI | 接口可视化 |

#### 前端（Vue 3 技术栈）

| 技术 | 选型 | 理由 |
|------|------|------|
| 框架 | Vue 3（Composition API） | 中文生态成熟，学习成本低 |
| 构建工具 | Vite | 秒级热更新，开发体验好 |
| UI 组件库 | Element Plus | 表格 / 表单 / 弹窗开箱即用，后台 CRUD 提效显著 |
| 路由 | Vue Router 4 | 官方标准路由方案 |
| 状态管理 | Pinia | 替代 Vuex，更简洁的响应式状态 |
| HTTP 请求 | Axios | 封装拦截器、统一错误处理 |
| 语言 | JavaScript（可选 TS） | 作业场景用 JS 即可，降低上手成本 |

**选型结论：** 后台管理与前台展示复用同一套 Vue 3 + Element Plus 技术栈，前后端通过 REST API 分离，前端构建产物由 Nginx 托管或直接放入 Spring Boot `static` 目录。

---

## 六、结果分析框架

### 6.1 分析维度

| 维度 | 分析内容 |
|------|----------|
| 需求覆盖度 | 各模块是否被完整建模与实现 |
| 架构合理性 | 分层是否清晰、耦合度是否可控 |
| 模型一致性 | 用例图→类图→E-R 图→代码 是否逐层对齐 |
| 设计完整性 | 是否遗漏关键实体、关系、边界场景 |
| 开发可验证性 | 所选服务是否可独立测试、部署、演示 |

### 6.2 实验报告素材索引

| 报告章节 | 对应交付物 |
|----------|------------|
| 需求分析 | 需求规格说明书 + 用例图 |
| 体系结构设计 | 体系结构图 |
| 详细设计 | 类图 + E-R 图 + 活动图 |
| 数据库设计 | E-R 图 + 建表 SQL |
| 服务开发 | 代码 + API 文档 + 部署记录 |
| 结果分析 | 本文档 + 各模型对比分析 |

---

## 七、风险与注意事项

| 风险 | 影响 | 应对 |
|------|------|------|
| 需求范围膨胀 | 无法按时完成开发 | 严格锁定 1~2 个服务，登录排除 |
| UML 工具不熟 | 图质量不达标 | 提前熟悉 draw.io 模板与形状 |
| 数据库设计返工 | 前后端联调阻塞 | 先定 E-R 图再写代码 |
| 类图自动生成失败 | 设计文档缺失 | 确保 IDEA 插件安装正确，代码先编译通过 |

---

## 八、交付物总览

### 8.1 目录结构

```
docs/
├── Document_Analysis.md          # 工程分析表（本文档）
├── Design_Description/           # 设计文档目录
│   ├── schema.sql                # 数据库 DDL
│   ├── component_design.md       # 构件级设计文档
│   └── architecture_design.md    # 体系结构设计文档
└── model_diagram/                # 模型图目录
    └── README.md                 # 模型图清单与绘制指南
```

### 8.2 交付物清单

| # | 交付物 | 路径 | 状态 |
|---|--------|------|------|
| 1 | 需求规格说明书 | `需求规格说明书.md` | ⬜ 待编写 |
| 2 | 用例图 | `model_diagram/use_case.drawio` | ⬜ 待绘制 |
| 3 | 体系结构图 | `model_diagram/architecture.drawio` | ⬜ 待绘制 |
| 4 | 类图 | `model_diagram/class_diagram.drawio` | ⬜ 待生成 |
| 5 | E-R 图 | `model_diagram/er_diagram.drawio` | ⬜ 待绘制 |
| 6 | 活动图 | `model_diagram/activity_diagram.drawio` | ⬜ 待绘制 |
| 7 | 数据库 DDL | `Design_Description/schema.sql` | ✅ 已完成 |
| 8 | 构件级设计 | `Design_Description/component_design.md` | ✅ 已完成 |
| 9 | 体系结构设计 | `Design_Description/architecture_design.md` | ✅ 已完成 |
| 10 | 服务代码 | `src/` | ⬜ 待开发 |
| 11 | 实验报告 | `实验报告.md` | ⬜ 待编写 |
| 12 | **工程分析表** | `Document_Analysis.md` | ✅ 已完成 |


*生成时间：2026-11-19 | 基于 `docs/客户需求.md` 深度分析 | 数据库已确认为 PostgreSQL | 设计文档已创建*

