# Repository Guidelines

> Spring Boot 在线教育平台 — 软件工程课程实验项目

---

## Project Overview

**目的**：完成在线教育平台从需求分析到开发上线的全流程软件工程实践。

**当前状态**：🟢 v0.4.0-SNAPSHOT（2026-12-13）— 在 v0.3.0 四服务基础上，README TODO 的 27 条功能**全量落地**（管理员 13 / 教师 9 / 学生 5），新增 admin / teacher / student 三角色分层（Admin/Teacher/Student 三套布局共用 `RoleShell`；controller 按 admin/teacher/student/front 四前缀分区）与登录页三身份卡（演示态，不鉴权）；后端共 7 条纵向切片、9 张表 / 4 个枚举；后端测试 Ring A 135 / Ring B 76（合计 **211**）全绿，前端 `npm run type-check`、`npm run build` 均 exit 0。

**核心功能**：
- 管理员（13 项）：讲师、课程、分类、轮播、学生学籍、行政班级管理 + 账号设置等
- 教师（9 项）：个人资料、我的课程（开班 / 取消）、班级名单、成绩录入、课程成绩、班级排名、学年均分、账号设置等
- 学生（5 项）：个人资料、我的选课、选课目录、成绩册、账号设置等
- 前台：课程浏览 / 详情、讲师浏览 / 详情、课程搜索、首页轮播（文案 / 跳转 / 启停后台可配）

**技术栈**：Spring Boot 3.5.16 + MyBatis-Plus 3.5.12 + PostgreSQL 18.7（本地实例，127.0.0.1:5433） + Vue 3 + Element Plus + Vite 5 + Pinia + TypeScript

**范围**：实现 7 条纵向切片：Instructor、Course、Category、Banner、Student、AdminClass、Enrollment+Grade（另含 Account / Demo 支撑）。服务端不做身份鉴权；teacher 端点额外做课程归属校验（越权 403）。

---

## Architecture & Data Flow

### 架构风格

**分层架构** + **前后端分离**。后端三层：Controller（REST）→ Service（业务）→ Mapper（MyBatis-Plus 持久层）；持久层契约是 `src/main/resources/mapper/*.xml`，**不是 JPA**。

```
Vue 3 客户端 (axios baseURL=/api, Pinia session)
    ↓ REST (/api/admin/*, /api/teacher/*, /api/student/*, /api/front/*, /api/demo/*, /api/account/*)
Controller (@RestController, 构造器注入 Service, 返回 Result<...>)
    ↓
Service 接口 + Impl (@Transactional)
    ↓
Mapper (MyBatis-Plus BaseMapper + XML)
    ↓
PostgreSQL (127.0.0.1:5433)
```

### 前后端联调

- 开发期：Vite dev server (5173) 把 `/api` 代理到 `127.0.0.1:8080`（见 `vite.config.ts`），同源无跨域。
- 生产：前端 `client.ts` 用相对路径 `baseURL:'/api'`，由后端或反代同域承接。

### 角色分区与七条纵向切片的数据流

```
admin 前缀   /api/admin/*     Instructor / Course / Category / Banner / Student / AdminClass
teacher 前缀 /api/teacher/*   TeacherSelfController（profile、courses、classes、yearly-averages）
                              TeacherGradeController（class-rankings、courses/{id}/grades、roster、grades）
student 前缀 /api/student/*   StudentSelfController（profile、enrollments、course-catalog、scores）
front 前缀   /api/front/*     Course / Instructor / Banner（只读 enabled）
根目录 public /api/demo/*（候选账号、学年下拉）、/api/account/password（改密）
```

- **多 Controller 共用同一 Service**：例如 CourseAdminController / CourseFrontController / TeacherSelfController 共用 CourseService，StudentAdminController / StudentSelfController 共用 StudentService；front 仅返回 `enabled` 行。
- **服务端强制收窄**：角色前缀只是接口归属，**不做身份鉴权**（无 Security 过滤器链）。teacher / student 端点的 `instructorId` / `studentId` 由客户端显式携带，可伪造；服务端只做**归属校验**——teacher 取消 / 录入非本人课程返回 **403**。
- 课程搜索走 PostgreSQL 全文检索：`title` 用 `to_tsvector('simple', ...) @@ plainto_tsquery(...)`，`description` 用 `ILIKE '%kw%'` + `pg_trgm` GIN 索引（见 `CourseMapper.xml`）。

---

## Key Directories

```
edu-platform/                     # 后端（Maven）
├── src/main/java/com/eduplatform/
│   ├── EduPlatformApplication.java   # 启动类，@MapperScan("com.eduplatform.mapper")
│   ├── common/                       # Result, PageResult(record), 异常体系 + GlobalExceptionHandler
│   ├── config/                       # WebConfig(CORS), OpenApiConfig
│   ├── controller/
│   │   ├── admin/                    # Course/Instructor/Category/Banner/Student/AdminClass AdminController（/api/admin/*）
│   │   ├── teacher/                  # TeacherSelfController, TeacherGradeController（/api/teacher/*）
│   │   ├── student/                  # StudentSelfController（/api/student/*）
│   │   ├── front/                    # Course/Instructor/Banner FrontController（/api/front/*）
│   │   ├── DemoController.java       # /api/demo/*（候选账号、学年）
│   │   └── AccountController.java    # /api/account/password
│   ├── service/ + service/impl/      # 接口 + 实现（@Transactional）
│   ├── mapper/ + mapper/handler/     # MyBatis-Plus Mapper + StringArrayTypeHandler(JSONB/数组)
│   ├── entity/                       # User, Instructor, Course, Category, Banner, Student, AdminClass, CourseEnrollment
│   ├── dto/                          # Course/Instructor/Category/Banner/Student/AdminClass/Enrollment/Grade... 的 DTO 与 Query
│   └── vo/                           # CourseVO/CourseDetailVO/InstructorVO/.../StudentVO/AdminClassVO/...
├── src/main/resources/
│   ├── application.yml               # 数据源用 DB_URL/DB_USER/DB_PASSWORD 环境变量占位
│   └── mapper/*.xml                  # 持久层契约（MyBatis XML）
├── src/test/java/com/eduplatform/    # Ring A 单元测试(*Test) + Ring B 集成测试(*IT)
├── src/test/resources/               # application-it.yml + schema.sql（构建期由 antrun 复制）
└── pom.xml

edu-platform-frontend/             # 前端（Vite + Vue 3 + TS + Element Plus + Pinia）
└── src/
    ├── api/                          # client.ts + course/instructor/category/banner/student/teacher/account/adminExtra/demo.ts
    ├── styles/design-system.css      # 🔴 全局设计令牌 + Element Plus 变量覆盖层（规范见根目录 design.md，须在 EP css 之后导入）
    ├── views/
    │   ├── Login.vue                 # 登录页三身份卡（主入口）
    │   ├── admin/                    # Course/Instructor/Category/Banner/Student/Class Manage + AccountSetting
    │   ├── teacher/                  # TeacherProfile, MyCourses, GradeEntry, ClassRanking, CourseGrades, YearlyAverage, TeacherAccount
    │   ├── student/                  # StudentProfile, MyCourses, CourseSelect, ScoreSheet, StudentAccount
    │   └── front/                    # Home, CourseList, CourseDetail, InstructorList, InstructorDetail
    ├── layouts/                      # AdminLayout, TeacherLayout, StudentLayout, RoleShell（共用壳）, FrontLayout
    ├── stores/session.ts             # Pinia + localStorage（key 'edu.session.v1'）
    ├── components/ChangePasswordDialog.vue
    ├── router/index.ts               # 路由 + 守卫（未登录访问角色区→/login）
    └── types/index.ts                # ApiResult 等类型

docs/                              # 设计文档（唯一 DDL 在 Design_Description/schema.sql）
├── Document_Analysis.md              # 工程分析表
├── 客户需求.md / 交付清单.md / 实验报告.md
├── Design_Description/               # schema.sql + architecture_design.md + component_design.md
├── Guidelines/                       # guide.md（部署指南）+ Linux-guide.md（未应用的提案）
└── model_diagram/                    # use_case / architecture / class / sequence / ER 的 .svg

design.md                          # 「企业简洁风」设计系统规范（前端样式唯一事实来源）
CodeLog/                           # 本地审计日志（gitignore，不入库）
```

**数据库 DDL 只有一份**：`docs/Design_Description/schema.sql`（现 **9 张表 / 4 个枚举**）。`pom.xml` 的 `maven-antrun-plugin` 在 `initialize` 阶段把它复制到测试类路径 `src/test/resources/schema.sql`，**不要在模块内另建 schema.sql**。`docs/` 必须与 `edu-platform/` 同级（antrun 按相对路径 `../docs/...` 复制）。

---

## Development Commands

### 后端（Spring Boot, JDK 21）

```bash
cd edu-platform
mvn clean package -DskipTests      # 打包（产物 target/edu-platform-1.0.0-SNAPSHOT.jar）
mvn spring-boot:run                # 本地启动（默认 8080）
mvn test                           # Ring A：单元测试，无数据库依赖
mvn verify                         # Ring A + Ring B：集成测试，连本地 PG 的 edu_platform_test
mvn test -Dtest=CourseServiceImplTest      # 跑单个单元测试
```

### 前端（Vue 3, Node 18+）

```bash
cd edu-platform-frontend
npm install
npm run dev                        # 开发服务器 5173，/api 代理到 8080
npm run build                      # 类型检查(vue-tsc) + 生产构建 → dist/
npm run type-check                 # 仅 vue-tsc --noEmit
npm run lint
```

### 一键启动（Windows）

根目录 `start.bat`：自动定位 `%~dp0`，检查 `mvn/node/npm` 与端口占用，起后端(8080)与前端(5173)。

### 数据库（PostgreSQL 18，本机 5433）

```bash
# 首次准备（guide.md 有完整版；本机实例装在 5433 而非 5432）
psql -h 127.0.0.1 -p 5433 -U postgres -c "CREATE ROLE edu_user LOGIN PASSWORD 'edu_password';"
psql -h 127.0.0.1 -p 5433 -U postgres -c "CREATE DATABASE edu_platform OWNER edu_user;"
psql -h 127.0.0.1 -p 5433 -U postgres -c "CREATE DATABASE edu_platform_test OWNER edu_user;"

# 执行唯一 DDL
psql -h 127.0.0.1 -p 5433 -U edu_user -d edu_platform -f docs/Design_Description/schema.sql
```

> **端口 / 连接覆盖**：默认 5433；可用 `DB_URL`（应用库）、`TEST_DB_URL`（集成测试库）以及 `DB_USER` / `DB_PASSWORD` 覆盖，不必改 `application.yml`。

> **存量库升级**：`schema.sql` 是**全量 DROP + CREATE 重置型**，会清空数据。升级既有库前**必须先 `pg_dump` 备份**（步骤见 `guide.md`）。

> **Windows / msys2 注意**：Git Bash（msys2）下 `mvn` 会死循环、`psql.exe` 无法用 `/d/...` 路径启动。请在 **cmd.exe / PowerShell** 里执行，或先 `cd` 到 `edu-platform` 目录再调用（必要时把 `MAVEN_BASEDIR` 指向仓库内的 `edu-platform`）。psql 用 Windows 路径或先 `cd` 进 PostgreSQL 的 `bin` 目录调 `./psql.exe`。

---

## Code Conventions & Common Patterns

### 命名规范

| 类型 | 规范 | 示例 |
|---|---|---|
| 类名 | PascalCase | `CourseServiceImpl` |
| 方法名 | camelCase | `listCourses()` |
| 常量 | UPPER_SNAKE_CASE | `PASS_SCORE_THRESHOLD` |
| 包名 | 全小写 | `com.eduplatform.service` |
| 测试 | `*Test`(单元) / `*IT`(集成) | `CourseServiceImplTest` / `CourseEnrollmentMapperIT` |

### 分层模式（无 Lombok，Java 21）

```java
// Controller：@RestController + 构造器注入 + Swagger @Tag/@Operation + 返回 Result<...>
@RestController
@RequestMapping("/api/admin/courses")
public class CourseAdminController {
    private final CourseService courseService;
    public CourseAdminController(CourseService courseService) { this.courseService = courseService; }

    @GetMapping
    public Result<PageResult<CourseVO>> list(CourseQuery query) {
        return Result.success(courseService.list(query));
    }
    @PostMapping("/{id}/publish")
    public Result<Void> publish(@PathVariable Long id) {
        courseService.publish(id); return Result.success(null);
    }
}

// Service 接口 + 实现；写操作加 @Transactional(rollbackFor = Exception.class)
@Service
public class CourseServiceImpl implements CourseService {
    private final CourseMapper courseMapper;
    // 构造器注入；删除时 deleteById 返回 0 视为“不存在”，手动抛 NotFoundException
}

// Mapper：继承 MyBatis-Plus BaseMapper，复杂 SQL 写在 resources/mapper/*.xml
public interface CourseMapper extends BaseMapper<Course> { ... }
```

### 统一响应与异常

- **`Result<T>`** 包装所有响应：`{code, message, data}`，成功 `code=200`。
- **`PageResult<T>`** 是 **record**：`record(long total, List<T> records)`，JSON 为 `data.total` / `data.records`。**不是** `{list, pageNum, pageSize}`——旧文档口径已纠正。
- **异常体系**（`common/`）：`ApplicationException` 为基，派生 `BusinessException`(400)、`ValidationException`(400)、`NotFoundException`(404)；`GlobalExceptionHandler`(`@RestControllerAdvice`) 统一转成 `Result` 与 HTTP 状态码，未映射路径 → 404（`NoResourceFoundException`）。
- 前端 `client.ts` 拦截器自动解包 `Result`：`code!==200` 时 `ElMessage.error` 并 reject，成功直接返回 `data`。

### 持久层约定（MyBatis-Plus，易踩坑）

- **`FieldStrategy.ALWAYS`**：更新时把 null 也写入 DB（否则 MP 默认忽略 null 字段，无法清空列）。
- **`deleteById` 返回 0** 表示未删到行（不是抛异常），Service 层要判断返回值。
- **分页参数**用包装类型（`Integer`），原始 `int` 会绕过归一化，导致 pageNum/pageSize 缺省值失效。
- **JSONB / 数组列**用 `StringArrayTypeHandler`；**非法 JSONB 载荷必须在 Service 层先校验**，否则 DB `CAST` 报错。
- **新枚举读写**：`user_role`、`course_status`、`order_status`、`enrollment_status` 是 PostgreSQL 原生枚举。写入用 `CAST(? AS enrollment_status)` 或字符串绑定，读取映射到 Java 枚举 / String，**不要当普通 VARCHAR 处理**。
- **守卫式 UPDATE**：teacher 越权 / 状态非法时用带条件的 UPDATE，按**影响行数**细分——0 行时若资源存在则 **403**（归属不符），否则 **400/404**（非法状态 / 不存在）；避免先 SELECT 再 UPDATE 的 TOCTOU。
- **`total_credits` 派生列**：只由 `StudentMapper.recomputeTotalCredits` 在**同一事务**内**全量重算**，绝不做 `+=` 增量累加。及格线常量 **60**（`EnrollmentServiceImpl.PASS_SCORE_THRESHOLD` / `GradeServiceImpl.PASS_SCORE`），仅 `completed` 且 `score >= 60` 计入。
- **班级排名 `RANK()`**：同分同名次并**跳号**（`1,1,3`），外层再分页；不要用 `DENSE_RANK`（会变成 `1,1,2`）。
- **`@Sql` 不可用**：`AbstractMapperIT` 用**一次** `statement.execute(整段 DDL)` 重放 `schema.sql`，**不能按分号拆分**（会打断 `DO $$ ... $$` 函数体）；全仓从未使用 `@Sql`。

---

## Important Files

| 文件 | 用途 | 优先级 |
|---|---|---|
| `docs/Design_Description/schema.sql` | 唯一 DDL，9 表 / 4 枚举（含 pg_trgm DO 块） | 🔴 高 |
| `edu-platform/src/main/resources/application.yml` | 数据源(env 占位)、sql.init.mode=never、mapper-locations | 🔴 高 |
| `edu-platform/src/main/resources/mapper/*.xml` | 持久层 SQL 契约（含排名 / 学分重算） | 🔴 高 |
| `edu-platform/pom.xml` | 构建 / 插件（antrun schema 拷贝、failsafe IT、spring-security-crypto） | 🔴 高 |
| `design.md` + `edu-platform-frontend/src/styles/design-system.css` | 前端样式规范与其实现层 | 🔴 高 |
| `edu-platform-frontend/src/stores/session.ts` | 登录态（Pinia + localStorage） | 🔴 高 |
| `docs/Document_Analysis.md` | 工程分析表 | 🟡 中 |
| `edu-platform-frontend/src/api/client.ts` | axios 实例，baseURL=/api，Result 解包 | 🟡 中 |
| `start.bat` / `docs/Guidelines/guide.md` | Windows 一键启动 / 本地部署指南 | 🟡 中 |

---

## Runtime/Tooling Preferences

| 工具 | 版本 | 说明 |
|---|---|---|
| JDK | **21**（必须） | 后端；本机实测 JDK 25 亦可构建，但文档口径为 21 |
| Maven | 3.8+ | 构建 |
| Spring Boot | 3.5.16 | 应用框架 |
| MyBatis-Plus | 3.5.12 | ORM |
| PostgreSQL | 18.x（已在 18.7 验证） | 本机端口 **5433** |
| Node.js | 18+ | 前端 |
| Vite | 5.x | 前端构建 |
| Element Plus | 2.x | UI 组件 |
| Pinia | 2.x | 状态管理 |
| spring-security-crypto | 由 Spring Boot 管理 | **仅作 BCrypt 工具类**；未引 `spring-boot-starter-security`，不装配过滤器链、不做鉴权 |

**环境变量覆盖**（不改 application.yml 即可切环境）：`DB_URL`、`DB_USER`、`DB_PASSWORD`；集成测试另有 `TEST_DB_URL`、`TEST_DB_USER`、`TEST_DB_PASSWORD`。`sql.init.mode=never`，启动**绝不自动建表**，DDL 只能手工 / 测试执行。

---

## Testing & QA

### 两环测试策略

| 环 | 范围 | 命令 | 依赖 |
|---|---|---|---|
| **Ring A** 单元 | Service 业务规则、Controller 绑定语义、异常分支 | `mvn test` | 无 DB，Mockito / standalone MockMvc |
| **Ring B** 集成 | Mapper + DDL，真实 SQL | `mvn verify` | 本地 PG 18 的 `edu_platform_test`，重放 schema.sql |

- **Ring A**（`*Test.java`，Surefire）：**15 个 `*Test` 类 / 135 用例全绿**。覆盖各 Service（Instructor / Course / Category / Banner / Student / AdminClass / Enrollment / Grade / Account / Demo）与 `AdminQueryBindingTest`、`AdminStudentBindingTest`、`StudentQueryBindingTest`、`TeacherQueryBindingTest`（standalone MockMvc：分页默认值、非法参数→400、超限 pageSize、404/500 映射）、`GlobalExceptionHandlerTest`。
- **Ring B**（`*IT.java`，Failsafe 在 `verify` 阶段跑）：**8 个 IT / 76 用例全绿**，连 `jdbc:postgresql://127.0.0.1:5433/edu_platform_test`，每用例重放 `schema.sql`。分项：`UserMapperIT` 5、`AdminClassMapperIT` 5、`StudentMapperIT` 9、`CourseEnrollmentMapperIT` 21、`CourseMapperIT` 12、`InstructorMapperIT` 7、`CategoryMapperIT` 10、`BannerMapperIT` 7。运行前先重建 jar（`mvn clean package -DskipTests`）再做运行时探针。
- **前端门禁**：`npm run type-check` exit 0、`npm run build` exit 0；**无 vitest / 前端测试框架**。
- 无 jacoco 插件（当前未配覆盖率门禁）。

### 用例设计要点

- 契约测试优先覆盖**消费者可见**的行为（分页默认、错误码、状态映射），不做 tautology / 裸不抛异常测试。
- **排名 / 聚合断言只落 Ring B**：`RANK()` 跳号、班级均分、学分重算等依赖真实 SQL 的行为，必须在集成测试里断言，不要用 Mockito 假装。
- **`InstructorMapperIT.schemaCreatesAllTablesAndEnumTypes` 同时断言表清单与枚举清单**（现为 9 表 / 4 枚举），另有 `pg_enum` 用例钉住 `user_role` 取值 `admin/teacher/student`。**新增表或枚举后必须同步这些断言**，否则 Ring B 必红。
- **严禁往 `instructor` / `banner` / `category` / `course` 加种子行**：这些表被其他 IT 的全局计数断言依赖，擅自加行会连坐。
- 集成用例确定性、隔离、可全量跑（依赖独立 `edu_platform_test` 库，不污染开发库）。

---

## 已知债务 / 注意事项

- **服务端不做身份鉴权**（演示态设计）：teacher / student 端点的 `instructorId` / `studentId` 由客户端显式携带，可伪造；服务端仅做归属校验（越权 403）。这是用户确认的演示态取舍。
- **T3 收窄**：原需求「body 传他人 instructorId → 400」因演示态无独立“当前身份”无法实现；现实现为校验 `instructorId` 非空 + 讲师存在，并以该 `instructorId` 作为唯一归属落库 `status='draft'`。处置见 `CodeLog/07`。
- **存量库升级**：`schema.sql` 为全量 DROP+CREATE 重置型，升级前必须 `pg_dump`（写入 `guide.md`，不写入 `schema.sql`）。
- **仓库未跟踪杂物**：`er_tmp.drawio`、`er_payload.json`、`pnpm-lock.yaml`、`pnpm-workspace.yaml` 本轮不处理，记入 `CodeLog/07` 待办。
- `pg_trgm` 对 1-2 字符关键词效果差（ILIKE 三元组下限）。
- `updateCourse` 存在 lost-update 窗口（无乐观锁）。
- `/api/front/categories/tree` 未实现。
- Swagger 注解不全（部分 Controller 缺 `@Operation`）。
- `docs/Guidelines/Linux-guide.md` 是**未应用的部署提案**：其提议的 `SPAConfig.java` 目前磁盘上不存在，`WebConfig.java` 只配了 CORS；采纳前先核对。
- `CodeLog/` 为本地审计记录，已 gitignore，不入库。

---

*基于四路并行代码勘察综合整理（core src / tests / configs-build / docs-scripts），对照当前磁盘实况校订；v0.4.0 增补三角色分层、学生 / 班级 / 选课成绩切片与演示态登录。*
