# 在线教育平台（EduPlatform）

> 软件工程课程实验项目 — Spring Boot 3 + Vue 3 前后端分离的在线教育平台，
> 覆盖需求分析 → 设计建模 → 开发 → 测试 → 部署全流程实践。
>
> 当前版本 **v0.4.0**（2026-12-13）：三身份工作区（管理员 / 教师 / 学生）与 27 项功能全量落地。

> [!IMPORTANT]
> **克隆后请先读这段——文档里的路径和端口是原作者本机的，不是通用值。**
>
> - **路径**：部分文档（尤其 `docs/Guidelines/guide.md` 的示例、历史开发日志）出现 `E:\AllProject\...`、`D:\myDB\...` 等绝对路径，这些是**原作者开发机的真实路径，直接照搬会失败**。请把它们当作「占位示例」，替换成你自己的克隆目录与 PostgreSQL 安装目录。`start.bat` 已用 `%~dp0` 自动定位脚本所在目录，**跨机器免配置**。
> - **端口**：PostgreSQL 默认是 **5432**，本项目用的是 **5433**。若你的 PG 在 5432（或其它端口），无需改代码，设置环境变量 `DB_URL` / `TEST_DB_URL` 即可。
> - **前置布局**：`docs/` 目录必须与 `edu-platform/` 保持同级（默认克隆即满足），否则 `pom.xml` 构建期按相对路径拷贝 `schema.sql` 会失败。
>
> 完整说明见 **[guide.md](docs/Guidelines/guide.md)**「变量约定」与「常见问题」。
>
> 也可已将[AGENTS.md](AGENTS.md)和  **[guide.md](docs/Guidelines/guide.md)** 丢给你的Agent，叫他帮你部署

## ✨ 功能概览

| 模块 | 功能 |
|------|------|
| 三身份工作区 | 管理员 / 教师 / 学生，登录页点身份卡即进（演示态软身份，不鉴权） |
| 后台管理 | 讲师管理、学生名单与班级管理、课程管理（含上下架）、分类管理、轮播管理 |
| 教师工作区 | 个人信息、任课信息、开课 / 取消开课、班级均绩排名、课程成绩录入、学年平均分 |
| 学生工作区 | 个人信息、我的课程、选课与退选、成绩 / 学分 / 排名、学年成绩 |
| 前台展示 | 首页（轮播文案/跳转/启停均由后台自定义）、课程浏览 / 详情、讲师浏览 / 详情、课程搜索 |

已落地垂直切片：**InstructorService、CourseService、CategoryService、BannerService**，以及 v0.4.0 新增的 **AccountService、AdminClassService、StudentService、EnrollmentService、GradeService、DemoService**。**不引入鉴权过滤器链**；角色为**演示态软身份**（登录页选身份、服务端不做身份校验），仅「修改登录密码」真实写库（BCrypt）。

界面遵循「企业简洁风」设计系统（规范见 [design.md](design.md)，色板参考见 [color-design.md](color-design.md)）：浅灰蓝画布 + 单一企业蓝 + 白卡深描边、零阴影零渐变、hover 只提亮不反转（按钮与前台导航除外）、统一直角，通过全局令牌层（`src/styles/design-system.css`）覆盖 Element Plus 主题实现。

## 🧱 技术栈

| 层 | 技术 |
|----|------|
| 前端 | Vue 3 · Vite · Element Plus · Pinia · TypeScript |
| 设计系统 | 企业简洁风（design.md）：CSS 自定义属性令牌 + Element Plus `--el-*` 变量覆盖 |
| Web/业务 | Spring Boot 3.5 · 统一 `Result` 封装 · springdoc-openapi（Swagger UI） |
| 持久层 | MyBatis-Plus 3.5 · PostgreSQL 18（全文检索） |
| 安全工具 | Spring Security Crypto（`spring-security-crypto`，**仅作 BCrypt 工具类**；未引入 starter、不装配过滤器链） |
| 测试 | JUnit 5 + Mockito（Ring A 单元）· Spring Boot Test + 真实 PostgreSQL（Ring B 集成） |

## 📁 目录结构

```
.
├── edu-platform/              # 后端（Maven，Java 21）
│   ├── src/main/java/com/eduplatform/
│   │   ├── controller/        # admin/ 后台 · teacher/ 教师 · student/ 学生 · front/ 前台 · Account/Demo 公共
│   │   ├── service/impl/      # 业务实现（Account/AdminClass/Student/Enrollment/Grade 等）
│   │   ├── mapper/            # MyBatis-Plus Mapper（User/Student/AdminClass/CourseEnrollment 等）
│   │   ├── entity/ dto/ vo/   # 实体（User/Student/AdminClass/CourseEnrollment…）/ 入参 / 出参
│   │   └── common/ config/    # 通用封装 / 配置
│   └── src/test/              # Ring A 单元 + Ring B 集成测试
├── edu-platform-frontend/     # 前端（Vite + Vue 3）
│   └── src/
│       ├── api/               # client + course/instructor/category/banner + account/demo/teacher/student/adminExtra
│       ├── stores/session.ts  # 演示身份（Pinia + localStorage，key 'edu.session.v1'）
│       ├── components/        # ChangePasswordDialog 等
│       ├── layouts/           # AdminLayout / TeacherLayout / StudentLayout（共用 RoleShell）+ FrontLayout
│       └── views/             # Login · admin/ · teacher/ · student/ · front/
├── docs/                      # 需求 / 设计 / UML 模型图 / 实验报告 / 交付清单 / 部署指南
├── design.md                  # 企业简洁风设计系统规范（前端样式的唯一事实来源）
└── start.bat                  # Windows 一键启动前后端
```

## 界面快速预览

![img_edu_001.png](public/resource/Image/img_edu_001.png)
![img_edu_002.png](public/resource/Image/img_edu_002.png)
![img_edu_003.png](public/resource/Image/img_edu_003.png)
![img_edu_005.png](public/resource/Image/img_edu_005.png)
![img_edu_004.png](public/resource/Image/img_edu_004.png)
![img_edu_006.png](public/resource/Image/img_edu_006.png)
![img_edu_007.png](public/resource/Image/img_edu_007.png)


## 🚀 快速开始

环境要求：**JDK 21（`pom.xml` 的 `<java.version>` 目标即 21，必须用 21）· Maven 3.8+ · Node.js 18+ · PostgreSQL 18**。
> PostgreSQL 本项目用 **5433** 端口（非默认 5432）；若你的实例端口不同，设环境变量 `DB_URL` / `TEST_DB_URL` 即可，无需改代码。

```cmd
:: 1) 一次性准备数据库（建 edu_user / edu_platform / edu_platform_test + 导入 DDL）
::    详见 guide.md「任务 2：数据库准备」——注意 docs/ 必须与 edu-platform/ 同级

:: 2) 前端安装依赖（首次）
cd edu-platform-frontend && npm install

:: 3) 一键启动（双击运行，或在 cmd.exe 中执行）
start.bat
```

脚本会自动预检环境与端口，先后端（8080）后前端（5173）分窗口启动。手动启动与排错见 **[guide.md](docs/Guidelines/guide.md)**。

## IDEA启动

### 首先，进入编辑配置
<img alt="img.png" height="500" src="public/resource/Image/img_001.png" width="500"/>

### 接着添加前端npm和后端Spring Boot

<img alt="img.png" height="500" src="public/resource/Image/img_002.png" width="500"/>

如下为启动配置项：

<img alt="img_1.png" height="500" src="public/resource/Image/img_003.png" width="500"/>

<img alt="img_2.png" height="500" src="public/resource/Image/img_004.png" width="500"/>



| 入口 | 地址 |
|------|------|
| **登录（主入口）** | http://localhost:5173/login —— 三身份卡，点卡即进 |
| 前台 | http://localhost:5173/ |
| 管理员工作区 | http://localhost:5173/admin/instructors —— 需先在 `/login` 选管理员 |
| 教师工作区 | http://localhost:5173/teacher/profile |
| 学生工作区 | http://localhost:5173/student/profile |
| API 文档 | http://localhost:8080/swagger-ui/index.html |

> 未登录直接访问角色区会被路由守卫重定向到 `/login`（守卫链长 ≤ 1，无死循环）；演示态不校验密码。

> ⚠️ Windows 下请在 **cmd.exe** 中执行 `mvn` / `start.bat`（Git Bash 中 Maven 脚本会死循环，见 guide.md FAQ #1）。

## 👤 演示账号

登录页 **`/login`** 有三张身份卡（管理员 / 教师 / 学生），**点卡即进、不校验密码**。账号来自 `docs/Design_Description/schema.sql` 种子数据，口令统一 **123456**（BCrypt 摘要已实测 `matches("123456") == true`）：

| 角色 | 演示账号 |
|------|----------|
| 管理员 | `admin` |
| 教师 | `teacher01`、`teacher02` |
| 学生 | `student01`、`student02` |

- 教师名单即 `instructor` 表（无第二张教师表）；学生名单即 `student` 表；`instructor.user_id` / `student.user_id` 关联 `users`。
- 除「修改登录密码」外，服务端不校验身份——teacher / student 端点的 `instructorId` / `studentId` 由客户端显式携带（演示态软身份）。

## 🔌 API 一览

```
# 公共 / 演示
GET   /api/demo/accounts?role=admin|teacher|student   # 登录页身份卡展示演示账号
GET   /api/demo/academic-years                        # 学年下拉
PUT   /api/account/password                           # 修改登录密码（BCrypt 真实写库）

# 后台（管理员）
GET/POST/PUT/DELETE  /api/admin/instructors[/{id}]    # 扩展 username/email/initialPassword
GET/POST/PUT/DELETE  /api/admin/students[/{id}]       # 学生名单
GET/POST/PUT/DELETE  /api/admin/classes[/{id}]        # 行政班级
GET/POST/PUT/DELETE  /api/admin/courses[/{id}]
POST                 /api/admin/courses/{id}/publish · /unpublish
GET/POST/PUT/DELETE  /api/admin/categories[/{id}]
GET                  /api/admin/categories/tree
GET/POST/PUT/DELETE  /api/admin/banners[/{id}]

# 教师（教师工作区）
GET   /api/teacher/profile
GET   /api/teacher/courses
POST  /api/teacher/courses
POST  /api/teacher/courses/{id}/cancel
GET   /api/teacher/classes
GET   /api/teacher/class-rankings
GET   /api/teacher/courses/{id}/grades
GET   /api/teacher/courses/{id}/roster
GET   /api/teacher/yearly-averages
PUT   /api/teacher/courses/{id}/grades               # 录入成绩（写库）

# 学生（学生工作区）
GET    /api/student/profile
GET    /api/student/enrollments
POST   /api/student/enrollments
DELETE /api/student/enrollments/{id}
GET    /api/student/course-catalog
GET    /api/student/scores

# 前台
GET  /api/front/courses?keyword=&pageNum=&pageSize= · /api/front/courses/{id}
GET  /api/front/instructors · /api/front/instructors/{id}
GET  /api/front/banners          # 仅启用项，按 sortOrder 排序
```

> **路径分区只是角色归属，服务端不做身份校验**（演示态）：`teacher` / `student` 端点的 `instructorId` / `studentId` 由客户端显式携带、可伪造；但 teacher 端点会做**课程归属校验**，越权操作返回 **403**。

## 🧪 测试

```cmd
cd edu-platform
mvn test      :: Ring A 单元测试（135 个，不依赖数据库）
mvn verify    :: Ring A 135 + Ring B 76，合计 211 个（Ring B 连 edu_platform_test 库，每例重放 schema.sql）
```

- **Ring B 共 8 个 IT**：UserMapperIT 5 / AdminClassMapperIT 5 / StudentMapperIT 9 / CourseEnrollmentMapperIT 21 / CourseMapperIT 12 / InstructorMapperIT 7 / CategoryMapperIT 10 / BannerMapperIT 7。
- **前端门禁**：`npm run type-check`（vue-tsc）与 `npm run build` 均需 exit 0；当前无 vitest 等前端测试框架。
- ⚠️ `mvn` 必须在 **cmd.exe 或 PowerShell** 中执行；Git Bash（msys2）下 Maven 启动脚本会死循环。

---
## TODO

27 项功能已**全量实现**（管理员 13 / 教师 9 / 学生 5），下表逐条标注状态与落点（端点 · 页面 · 表）。

### 管理员（13）

| # | 功能 | 状态 | 落点（端点 · 页面 · 表） |
|---|------|------|--------------------------|
| 1 | 查询教师名单 | ✅ | `GET /api/admin/instructors` · InstructorManage.vue · instructor / users |
| 2 | 添加教师信息 | ✅ | `POST /api/admin/instructors`（可带 username/email/initialPassword）· InstructorManage.vue · instructor + users |
| 3 | 修改教师信息 | ✅ | `PUT /api/admin/instructors/{id}` · InstructorManage.vue · instructor（同步 users.email） |
| 4 | 删除教师信息 | ✅ | `DELETE /api/admin/instructors/{id}` · InstructorManage.vue · instructor |
| 5 | 查询学生名单 | ✅ | `GET /api/admin/students` · StudentManage.vue · student / users |
| 6 | 添加学生信息 | ✅ | `POST /api/admin/students` · StudentManage.vue · student + users |
| 7 | 修改学生信息 | ✅ | `PUT /api/admin/students/{id}` · StudentManage.vue · student |
| 8 | 删除学生信息 | ✅ | `DELETE /api/admin/students/{id}` · StudentManage.vue · student |
| 9 | 查询课程信息 | ✅ | `GET /api/admin/courses` · CourseManage.vue · course |
| 10 | 添加课程信息 | ✅ | `POST /api/admin/courses` · CourseManage.vue · course |
| 11 | 修改课程信息 | ✅ | `PUT /api/admin/courses/{id}` · CourseManage.vue · course |
| 12 | 删除课程信息 | ✅ | `DELETE /api/admin/courses/{id}` · CourseManage.vue · course |
| 13 | 修改登录密码 | ✅ | `PUT /api/account/password` · AccountSetting.vue（ChangePasswordDialog）· users |

### 教师（9）

| # | 功能 | 状态 | 落点（端点 · 页面 · 表） |
|---|------|------|--------------------------|
| 1 | 查看个人信息 | ✅ | `GET /api/teacher/profile` · TeacherProfile.vue · instructor / users |
| 2 | 查看任课信息 | ✅ | `GET /api/teacher/courses` · MyCourses.vue · course / instructor |
| 3 | 按照课程表信息开设课程 | ✅（解释性实现，见 `CodeLog/07`） | `POST /api/teacher/courses` · MyCourses.vue · course（`status='draft'`） |
| 4 | 取消个人已开课的课程 | ✅ | `POST /api/teacher/courses/{id}/cancel` · MyCourses.vue · course |
| 5 | 按行政班级查看学生均绩及排名 | ✅ | `GET /api/teacher/class-rankings` · ClassRanking.vue · admin_class / student / course_enrollment |
| 6 | 按任课课程查询学生单门成绩及排名 | ✅ | `GET /api/teacher/courses/{id}/grades` · CourseGrades.vue · course_enrollment / student |
| 7 | 按学年查询个人教授课程的平均成绩 | ✅ | `GET /api/teacher/yearly-averages` · YearlyAverage.vue · course_enrollment / course |
| 8 | 录入学生成绩，自动更新已修总学分 | ✅ | `PUT /api/teacher/courses/{id}/grades`（配合 `GET .../roster`）· GradeEntry.vue · course_enrollment + student.total_credits（同事务重算） |
| 9 | 修改登录密码 | ✅ | `PUT /api/account/password` · TeacherAccount.vue（ChangePasswordDialog）· users |

### 学生（5）

| # | 功能 | 状态 | 落点（端点 · 页面 · 表） |
|---|------|------|--------------------------|
| 1 | 查看个人信息 | ✅ | `GET /api/student/profile` · StudentProfile.vue · student / users |
| 2 | 查看本人课程 | ✅ | `GET /api/student/enrollments` · MyCourses.vue · course_enrollment / course |
| 3 | 选课与退选 | ✅ | `POST /api/student/enrollments` / `DELETE /api/student/enrollments/{id}` · CourseSelect.vue · course_enrollment（退选写 `status='dropped'`，不删行） |
| 4 | 按学年查询考试成绩 | ✅ | `GET /api/student/scores` · ScoreSheet.vue · course_enrollment |
| 5 | 修改登录密码 | ✅ | `PUT /api/account/password` · StudentAccount.vue（ChangePasswordDialog）· users |

> 成绩与学分：`course_enrollment` 一表承载选课 + 成绩（`uk_enrollment(student_id, course_id, academic_year, term)`，`status` 为 enrolled / completed / dropped）；`score >= 60` 计学分。`student.total_credits` 是**派生列**，只由同事务全量重算（`StudentMapper.recomputeTotalCredits`）维护，不做 `+=` 累加。

### 显式收窄解释项

1. **开设课程（教师 T3）**：演示态没有独立的「当前身份」，无法实现「body 传他人 `instructorId` → 400」。现实现为校验 `instructorId` 非空 + 讲师存在，并以该 `instructorId` 作为唯一归属落库 `status='draft'`；校验面已收窄，详见 `CodeLog/07`。
2. **服务端不做身份鉴权**：teacher / student 端点的 `instructorId` / `studentId` 由客户端显式携带、可伪造，仅做课程归属校验（越权 403）。这是用户确认的演示态设计。
3. **前端无测试框架**：无 vitest 等，靠 `vue-tsc`（type-check）+ `vite build` 把关。
4. **仓库未跟踪杂物**：`er_tmp.drawio` / `er_payload.json` / `pnpm-lock.yaml` / `pnpm-workspace.yaml` 本轮明确「不管」，记入 `CodeLog/07` 待办，未删除、未改动。
5. **存量库升级**：`schema.sql` 是全量 `DROP + CREATE` 重置型，升级前必须 `pg_dump`（详见 `guide.md`，不写进 `schema.sql`）。

---

## 📚 文档索引

| 文档 | 说明 |
|------|------|
| [docs/客户需求.md](docs/客户需求.md) | 原始需求 |
| [docs/Document_Analysis.md](docs/Document_Analysis.md) | 工程分析表 |
| [docs/Design_Description/](docs/Design_Description/) | 体系结构 / 构件设计 / `schema.sql`（DDL 唯一事实来源） |
| [design.md](design.md) | 企业简洁风设计系统规范（前端样式唯一事实来源） |
| [docs/model_diagram/](docs/model_diagram/) | 用例图 / 架构图 / E-R 图 / 时序图 / 类图（SVG） |
| [docs/实验报告.md](docs/实验报告.md) · [docs/交付清单.md](docs/交付清单.md) | 实验报告与交付物清单 |
| [guide.md](docs/Guidelines/guide.md) | 环境安装、数据库准备、启动/停止、常见问题 |

## 📄 License

[MIT](LICENSE)
