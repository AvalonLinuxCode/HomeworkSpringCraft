# 模型图目录

> 存放在线教育平台 UML 模型图，使用 [draw.io](https://app.diagrams.net/) 绘制（开源免费）。

---

## 模型清单

| # | 模型名称 | 可编辑源文件（v2，含轮播切片） | 导出图（v1.0，历史） | 用途 | 状态 |
|---|----------|-------------------------------|----------------------|------|------|
| 1 | 用例图 | `use_case_overall_v3.drawio.svg` | `use_case_overall_v1.0.svg` | 需求分析：三角色工作区与用例 | ✅ v3 已绘制（三角色） |
| 2 | 体系结构图 | `architecture_overall_v2.drawio.svg` | `architecture_overall_v1.0.svg` | 架构设计：分层与模块 | ✅ 已绘制 |
| 3 | E-R 图 | `er_diagram_v3.drawio.svg` | `er_diagram_core_v1.0.svg` | 数据库设计：9 表与关系 | ✅ v3 已绘制（9 表 4 枚举） |
| 4 | 类图 | `class_diagram_service_v2.drawio.svg` | `class_diagram_service_v1.0.svg` | 详细设计：四条纵向切片 | ✅ 已绘制 |
| 5 | 时序图 | `sequence_diagram_v2.drawio.svg`（3 页：讲师 / 轮播后台 / 轮播前台） | `sequence_diagram_instructor_v1.0.svg` | 交互细节 | ✅ 已绘制 |
| 6 | 活动图 | `activity_diagram_v2.drawio.svg` | — | 业务流程：课程上架/下架/删除 | ✅ 已绘制 |

> v2 均为 `.drawio.svg`（draw.io 可编辑，含嵌入 XML），已补入 **v0.3.0 轮播（Banner）切片**；v1.0 为旧版扁平导出，保留作历史对照。
>
> **v0.4.0 更新**：用例图升级为 `use_case_overall_v3.drawio.svg`（管理员 / 教师 / 学生三个工作区）；E-R 图升级为 `er_diagram_v3.drawio.svg`（新增 admin_class / student / course_enrollment 三表，instructor.user_id，course 增 credit / academic_year / term / schedule，枚举补 teacher 与 enrollment_status）。体系结构图 / 类图 / 时序图 / 活动图的 v2 仍描述既有四切片，新增切片的分层与调用链以 `CodeLog/07` 为准。

---

## 绘制指南

### 用例图

- **参与者**：管理员、学员（无认证，AuthService 明确排除，故无登录/注册用例）
- **用例**：
  - 后台：讲师管理、课程管理、分类管理、轮播管理
  - 前台：浏览课程、课程详情、浏览讲师、课程搜索、首页轮播浏览

### E-R 图

- **实体**（`schema.sql` 共 6 表）：users、instructor、category、course、orders、banner
- **关系**：
  - instructor 1:N course
  - category 1:N course
  - category 1:N category（自引用 `parent_id`）
  - users 1:N orders、course 1:N orders
  - banner 独立表（无外键关联）
- 注：users / orders 仅存在于 DDL，未实现 Service 切片；当前实现覆盖 instructor / course / category / banner 四条纵向切片。

### 类图

- 四条纵向切片：Instructor / Course / Category / **Banner**
- 每片结构：Controller（admin + front）→ Service（接口 + Impl）→ Mapper（BaseMapper + XML）→ Entity；DTO / VO 为 `record`
- Banner 切片：`BannerAdminController`(/api/admin/banners)、`BannerFrontController`(/api/front/banners)、`BannerService`(listAll / listEnabled / create / update / delete)、`BannerMapper`、`Banner` 实体

### 时序图

`sequence_diagram_v2.drawio.svg` 含 3 页：

- **讲师管理**：创建（POST /api/admin/instructors）与删除（DELETE /api/admin/instructors/{id}），管理员 → Controller → Service → Mapper → PostgreSQL。
- **轮播·后台管理**：`BannerAdminController` 创建轮播，`BannerService` 先校验 `linkUrl` 为站内相对路径，再落库。
- **轮播·前台浏览**：`BannerFrontController` → `BannerService.listEnabled()` → 仅返回 `enabled=true` 且按 `sort_order` 排序的 `List<BannerVO>`。

### 活动图

`activity_diagram_v2.drawio.svg` 按真实 Service 逻辑建模课程后台操作：

- **上架 `publish(id)`**：SQL 守卫 `status <> 'published'`，命中则置 `published`，否则抛 `BusinessException「课程已上架，无需重复上架」`。
- **下架 `unpublish(id)`**：守卫 `status = 'published'`，命中则置回 `draft`，否则抛 `BusinessException「课程未上架，无法下架」`。
- **删除 `delete(id)`**：存在关联订单则抛 `BusinessException`，否则 `deleteById`。
- **前置 `requireCourse(id)`**：课程不存在 → `NotFoundException(404)`。
- 状态机：`draft ⇄ published`；`archived` 枚举已定义但无 Service 写入路径；课程购买流程未实现（无订单 Service），故不绘制。

---

## 文件命名规范

```
{模型类型}_{模块}_{版本}.drawio

示例：
- use_case_overall_v1.0.drawio
- er_diagram_core_v1.0.drawio
- class_diagram_service_v1.0.drawio
```

---

## draw.io 使用提示

1. **在线版**：https://app.diagrams.net/ （无需登录，直接使用）
2. **桌面版**：下载 [draw.io Desktop](https://github.com/jgraph/drawio-desktop/releases)
3. **VS Code 插件**：安装 "Draw.io Integration" 插件，可在 IDE 内编辑
4. **UML 模板**：新建图表时选择 "Create New Diagrams" → "Software Design" → "UML"
5. **导出格式**：保存为 `.drawio` 格式（XML），可导出 PNG/SVG 用于文档

---

## UML 形状库

在 draw.io 中启用以下形状库：

- **UML**：用例、类、活动、时序、组件图元素
- **General**：矩形、椭圆、箭头、文本
- **Flowchart**：流程图符号（活动图用）

---

*生成时间：2026-11-19*
