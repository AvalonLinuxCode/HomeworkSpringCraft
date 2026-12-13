---
title: 本地环境安装与部署指南
project: Spring Boot 在线教育平台
backend: edu-platform/
frontend: edu-platform-frontend/
validated_on: Windows + PostgreSQL 18.7 (v0.4.0)
last_updated: 2026-12-13
audience: AI agent / 开发者
shell_note: 所有命令默认在 Windows cmd.exe 执行；Git Bash 下 mvn 会死循环，见 FAQ #1
---

# 本地环境安装与部署指南

本指南描述从零把项目跑起来的完整流程。**流程顺序不可调换**：环境 → 数据库 → 后端 → 前端（后端必须先于前端启动）。

## 变量约定

执行下文命令前，先确定占位符的真实值，替换所有出现的占位符：

| 占位符 | 含义 | 示例 | 如何确定 |
|---|---|---|---|
| `<PROJECT_ROOT>` | 仓库克隆根目录 | `E:\AllProject\TEST\HomeworkSpringCraft` | `start.bat` 会自动取脚本所在目录，无需手改；手动操作时用你的克隆路径 |
| `<PG_BIN>` | `psql.exe` 所在目录 | `C:\Program Files\PostgreSQL\18\bin` | PostgreSQL 安装目录下的 `bin` |
| `<BACKUP_FILE>` | 升级前 `pg_dump` 的备份文件路径 | `edu_platform_20261213.dump` | 自选可写路径；建议带日期，避免覆盖旧备份 |

> 文档中出现的具体盘符均为示例，不代表执行机器的实际路径。`start.bat` 使用 `%~dp0` 自适应，跨机器免配置。

## 前置环境要求

| 组件 | 版本 | 说明 |
|------|------|------|
| JDK | **21（必须）** | `pom.xml` 的 `<java.version>21</java.version>`；17 起不来，`JAVA_HOME` 需配置 |
| Maven | 3.8+ | 构建后端 |
| Node.js | 18+ | 构建前端，自带 npm |
| PostgreSQL | 18.x | 数据库，端口 5433 |

---

## v0.4.0 升级说明（从 v0.3.x 起）

> 适用版本：v0.4.0（2026-12-13）。本轮实现 README TODO 的 27 条功能（管理员 13 / 教师 9 / 学生 5），新增三角色分层（admin / teacher / student）与登录页三身份卡（演示态，不鉴权）。

### 升级前必读：schema.sql 是重置型 DDL

`docs/Design_Description/schema.sql` 开头是 `DROP TABLE ... CASCADE` + `DROP TYPE`，**是全量重置脚本，不是增量迁移**。在已有数据的库上直接执行会清空既有表。

执行前必须先备份（命令中的路径均为占位符，按实际环境替换）：

```cmd
set PGPASSWORD=edu_password
pg_dump -h 127.0.0.1 -p 5433 -U edu_user -Fc -f <BACKUP_FILE> edu_platform
```

确认备份文件存在且非空后，再按「任务 2」重放 `schema.sql`。生产库禁止直接执行该脚本；如需保留数据，应先评估迁移方案或在新库上验证。

### 本轮 DDL 变更

- **新增 3 张表**
  - `admin_class`：行政班级。`name` 唯一，`head_teacher_id` → `instructor.id`（`ON DELETE SET NULL`）。
  - `student`：学生学籍。`user_id` 唯一且 `ON DELETE CASCADE`；`class_id` → `admin_class.id`（`ON DELETE SET NULL`）。`total_credits` 是派生列，只由同事务全量重算（`StudentMapper.recomputeTotalCredits`）维护，不做增量累加。
  - `course_enrollment`：选课 + 成绩一表。业务键 `uk_enrollment(student_id, course_id, academic_year, term)`；`status` 取 `enrolled / completed / dropped`；退选写状态位不删行；`score >= 60` 才计学分。
- **新增 1 个枚举**：`enrollment_status`。`user_role` 直接重建为 `('admin', 'teacher', 'student')`（`CREATE TYPE`，不是 `ALTER TYPE ... ADD VALUE`）。
- **既有表扩列**
  - `course`：`credit`（0~20）、`academic_year`（`YYYY-YYYY`）、`term`（1|2）、`schedule`。
  - `instructor`：`user_id`（唯一，`ON DELETE SET NULL`），把教师档案与登录账号 1:1 关联。
- 当前 DDL 共 **9 张表 / 4 个枚举**（`user_role`、`course_status`、`order_status`、`enrollment_status`）。

### 演示账号与口令

- 统一演示口令：**123456**（种子里的 BCrypt 摘要已实测 `matches("123456") == true`）。
- 演示账号：`admin` / `teacher01` / `teacher02` / `student01` / `student02`（均在 `users` 表）。
- 教师名单即 `instructor` 表；学生名单即 `student` 表，没有第二套教师/学生表。
- 登录页 `/login` 的三身份卡是**演示态**：服务端不做身份鉴权，teacher / student 端点只做课程归属校验（越权返回 403），`instructorId` / `studentId` 由客户端显式携带。

### 依赖与运行约束

- `pom.xml` 新增 `org.springframework.security:spring-security-crypto`，**仅作 BCrypt 工具类**；没有引入 `spring-boot-starter-security`，不装配过滤器链、不做鉴权。
- JDK **必须 21**（`<java.version>21</java.version>`）。
- 数据库默认端口 **5433**；换端口用 `DB_URL` / `TEST_DB_URL` 覆盖，无需改代码。
- `mvn` 必须在 **cmd.exe / PowerShell** 执行；Git Bash（msys2）下会死循环（见 FAQ #1）。

### 测试基线（v0.4.0 实跑）

- Ring A 单元：135；Ring B 集成：76；合计 **211 全绿**。
- Ring B 共 8 个 `*IT`：UserMapperIT 5、AdminClassMapperIT 5、StudentMapperIT 9、CourseEnrollmentMapperIT 21、CourseMapperIT 12、InstructorMapperIT 7、CategoryMapperIT 10、BannerMapperIT 7。
- 前端门禁：`npm run type-check`、`npm run build` 均 exit 0。

---

## 任务 1：安装环境

### 1.1 JDK

```cmd
:: 安装 Eclipse Temurin / Zulu JDK 21（https://adoptium.net/）
:: 设置环境变量：
set JAVA_HOME=<JDK安装目录>
set PATH=%PATH%;%JAVA_HOME%\bin
```

验证（成功判据：打印版本号）：

```cmd
java -version
```

### 1.2 Maven

```cmd
:: 解压 apache-maven-3.9.x-bin.zip（https://maven.apache.org/download.cgi）
:: PATH 追加 maven 目录的 bin
```

- 可选：在 `%USERPROFILE%\.m2\settings.xml` 配置阿里云镜像加速依赖下载。
- 验证（**必须用 cmd.exe**，见 FAQ #1；成功判据：打印版本号）：

```cmd
mvn -version
```

### 1.3 Node.js

安装 [Node.js 18+ LTS](https://nodejs.org/)。验证（成功判据：各打印版本号）：

```cmd
node -v
npm -v
```

### 1.4 PostgreSQL 18

- 安装时选择端口 **5433**。
- 验证（成功判据：可登录 psql）：

```cmd
psql -h 127.0.0.1 -p 5433 -U postgres
```

---

## 任务 2：数据库准备（一次性）

### 2.1 建业务账号与两个库

```cmd
psql -h 127.0.0.1 -p 5433 -U postgres -d postgres -c "CREATE ROLE edu_user LOGIN PASSWORD 'edu_password';"
psql -h 127.0.0.1 -p 5433 -U postgres -d postgres -c "CREATE DATABASE edu_platform OWNER edu_user;"
psql -h 127.0.0.1 -p 5433 -U postgres -d postgres -c "CREATE DATABASE edu_platform_test OWNER edu_user;"
```

产出：账号 `edu_user`；开发库 `edu_platform`；集成测试库 `edu_platform_test`。

### 2.2 导入 DDL

唯一事实来源：`../Design_Description/schema.sql`。

前置约束（违反会导致构建或权限失败）：

- 必须以 **edu_user** 身份执行。若用 postgres 执行，表属主是 postgres，应用会报「对表 xxx 的权限不足」（见 FAQ #3）。
- `pom.xml` 构建期会把 `../Design_Description/schema.sql` 拷进测试类路径，因此 **`docs/` 目录必须与 `edu-platform/` 保持同级**（默认克隆布局即满足）。若单独移动 `edu-platform/` 子目录，构建会因找不到 `schema.sql` 失败。

```cmd
cd <PG_BIN>
set PGPASSWORD=edu_password
psql -h 127.0.0.1 -p 5433 -U edu_user -d edu_platform -f <PROJECT_ROOT>\docs\Design_Description\schema.sql
```

DDL 自带 DROP + 建表 + 演示种子数据（`admin` / `teacher01` / `teacher02` / `student01` / `student02` 等，详见 `schema.sql` 末尾种子段），可重复执行（幂等）。

> ⚠️ 这是**重置型**脚本：会先 `DROP TABLE ... CASCADE`。在已有数据的库上执行前必须先 `pg_dump` 备份，见上文「v0.4.0 升级说明」。

---

## 任务 3：后端

### 3.1 构建

```cmd
cd <PROJECT_ROOT>\edu-platform
mvn clean package -DskipTests
```

产出：`target\edu-platform-1.0.0-SNAPSHOT.jar`。

### 3.2 启动（开发模式）

```cmd
mvn spring-boot:run
```

- 或 IDEA：打开 `pom.xml` → 运行主类 `com.eduplatform.EduPlatformApplication`。
- 成功判据：日志出现 `Started EduPlatformApplication`，监听 `http://localhost:8080`。

### 3.3 启动（部署模式 / 用打包产物）

```cmd
java -jar target\edu-platform-1.0.0-SNAPSHOT.jar
```

### 3.4 配置项

文件：`src/main/resources/application.yml`。默认零配置即可连接本机数据库；换环境用环境变量覆盖：

| 环境变量 | 默认值 |
|---|---|
| `DB_URL` | `jdbc:postgresql://127.0.0.1:5433/edu_platform` |
| `DB_USER` | `edu_user` |
| `DB_PASSWORD` | `edu_password` |

> PostgreSQL 不在 **5433** 端口时（PG 默认 5432），设置 `DB_URL` / `TEST_DB_URL` 即可，无需改代码。`start.bat` 只负责启动，不写端口，同样无需改。

### 3.5 停止

- 前台运行：`Ctrl+C`
- 残留进程：`taskkill /F /PID <pid>`（pid 用 `netstat -ano | findstr 8080` 查，见 FAQ #4）

### 3.6 运行测试

```cmd
mvn test        :: Ring A 单元测试（135 个，不依赖数据库）
mvn verify      :: Ring A + Ring B 集成测试（135 + 76 = 211 个，连本机 edu_platform_test 库）
```

---

## 任务 4：前端

### 4.1 安装依赖（首次）

```cmd
cd <PROJECT_ROOT>\edu-platform-frontend
npm install
```

### 4.2 启动（开发模式）

前置：**后端必须已启动**（Vite 把 `/api` 代理到 8080，后端未起则数据为空，见 FAQ #5）。

```cmd
npm run dev
```

成功判据：监听 `http://localhost:5173`。

### 4.3 构建（生产产物）

```cmd
npm run build
```

产出：`dist/`，可交给任意静态服务器 / Nginx 托管；同域部署时 `/api` 路径由后端承接。

### 4.4 停止

`Ctrl+C`；残留进程用任务管理器结束 node 进程。

---

## 任务 5：一键启动（start.bat）

`start.bat` 位于仓库根目录，双击或在 **cmd.exe** 中运行：

```cmd
cd <PROJECT_ROOT>
start.bat
```

脚本流程（顺序固定）：

1. **预检**：后端 `pom.xml` / 前端 `package.json` 是否存在；`mvn` / `node` / `npm` 是否在 PATH；端口 8080 / 5173 是否被占用（占用仅警告，不阻断）。
2. **启动后端**：新开窗口执行 `mvn spring-boot:run`（窗口标题 `EduPlatform Backend [8080]`）。
3. **等待就绪**：轮询 8080 端口直至 LISTENING（最长 `WAIT_MAX_SEC=120` 秒，超时也会继续）。
4. **启动前端**：新开窗口执行 `npm run dev`（窗口标题 `EduPlatform Frontend [5173]`），完成后打印各访问地址。

前置条件：数据库已按任务 2 准备完毕，且前端已首次执行过 `npm install`（任务 4.1）。

可配置项：项目路径、端口、等待时长集中在脚本顶部「配置区」。项目路径用 `%~dp0` 自动取脚本所在目录，跨机器免改；如需覆盖可在该处手动 `set`。

停止服务：在两个子窗口按 `Ctrl+C`，或直接关闭窗口。

---

## 访问入口

| 入口 | 地址 |
|---|---|
| 登录页（三身份卡：管理员 / 教师 / 学生） | http://localhost:5173/login |
| 前台首页 | http://localhost:5173/ |
| 课程列表 / 详情 | http://localhost:5173/courses · /courses/2 |
| 讲师列表 / 详情 | http://localhost:5173/instructors · /instructors/2 |
| 后台管理 | http://localhost:5173/admin/instructors（讲师 / 学生 / 班级 / 课程 / 分类 / 轮播） |
| 教师端 | http://localhost:5173/teacher/profile（档案 / 开课 / 成绩录入 / 排名 / 学年均分） |
| 学生端 | http://localhost:5173/student/profile（档案 / 选课 / 我的课程 / 成绩册） |
| 后端 API 文档 | http://localhost:8080/swagger-ui/index.html |
| 后端健康自检 | http://localhost:8080/api/front/courses |

---

## 常见问题（FAQ）

| # | 现象 | 原因 | 解决 |
|---|------|------|------|
| 1 | Git Bash 里 `mvn` 命令无输出、CPU 100% | Maven 脚本在 msys 下 `find_maven_basedir` 死循环 | 用 **cmd.exe** 执行，或先 `export MAVEN_BASEDIR='<PROJECT_ROOT>\edu-platform'` |
| 2 | 应用启动成功但接口全部 500 | 数据库连接失败 | 核对 PG 是否运行、`edu_user` 密码、`DB_URL` 端口；`application.yml` 默认密码 `edu_password`，可用 `DB_PASSWORD` 覆盖 |
| 3 | 报错「对表 instructor 的权限不足」 | DDL 以 postgres 身份执行过，表属主是 postgres | 用 edu_user 重新执行 `schema.sql` |
| 4 | 端口被占用（8080/5173） | 端口冲突 | `netstat -ano \| findstr 8080` 查 PID → `taskkill /F /PID <pid>` |
| 5 | 前端页面打开但数据为空 | 后端未启动，Vite 代理 5173→8080 失败 | 先起后端 |
| 6 | 中文搜索命中不全 | 全文检索用 `simple` 分词器，中文整句视为一个 token | 换完整词或英文关键词搜索 |
| 7 | 集成测试连不上数据库 | `edu_platform_test` 库不存在 | 单独跑 Ring B 前确认该库存在；连接参数见 `../../edu-platform/src/test/resources/application-it.yml`（`TEST_DB_URL` 等可覆盖） |

---

*基于 v0.4.0 实测（`mvn verify` 135 单元 + 76 集成 = 211 全绿；`npm run type-check`、`npm run build` 均 exit 0）。2026-12-13 增补三角色升级说明；流程与命令未变。*
