# 企业简洁风 — 风格参考

> 克制的商务蓝、浅灰画布、零阴影、统一直角。

**Theme:** light

企业简洁风把极简扁平的「黑白反转」换成「浅色分层」：浅灰蓝画布托起白卡，卡片靠 2px 深色描边划边界，全站只有一个主蓝。零阴影、零渐变、统一直角的硬规则不变；交互从「hover 反转前景与背景」改为「hover 只提亮底色」，按下态才用企业蓝，避免深色块与深色表头、侧栏连成一片。文字层级用 slate 900 与石板灰两级，不再只有纯黑。

## Colors

| Name | Value | Token | Role |
|---|---|---|---|
| Slate 900 | `#0f172a` | `--color-black` | 文字、描边与少量深色区块（表头、主按钮、页脚、登录侧栏）。 |
| White | `#ffffff` | `--color-white` | 卡片、面板、弹层与前台导航的填充。 |
| Corporate Blue | `#1e40af` | `--color-signal-pink` | 主行动、按下态、选中指示器与链接。全站唯一主蓝。 |
| Confirm Green | `#10b981` | `--color-mint` | 数据、成功与价格。用于需要被读出来的数字，不做背景。 |
| Action Blue | `#3b82f6` | `--color-yellow` | 高亮标签与选中强调。不用于大面积填充。 |
| Danger Red | `#dc2626` | `--color-ochre` | 警示、danger / error、退出类链接。 |
| Slate Mist | `#f8fafc` | `--surface-canvas` | 页面画布与区块交替底色，让白卡浮起来。 |
| Slate | `#64748b` | — | 次级文字、占位符与说明。层级后退时用它，不缩小字号。 |
| Sidebar Grey | `#c7c2bf` | — | 后台侧栏底色。 |
| Hover Tint | `#f1f5f9` | — | 卡片、表格行与下拉项的悬停底色。 |
| Active Tint | `#e2e8f0` | — | 卡片按下、封面与头像的浅色块。 |
| Current Row | `#f5f4f2` | — | 表格选中行底色。 |

> 令牌名沿用旧版（`--color-black`、`--color-signal-pink` 等），只替换色值，避免全站引用重写；语义以本表为准。

## Typography

### Inter — 全站唯一字体。标题用 900 与紧字距制造版面张力，正文 400 保持中性。

- **Substitute:** Helvetica Neue, Arial, system-ui, sans-serif
- **Weights:** 400, 700, 900
- **Sizes:** 12, 14, 16, 24, 40, 64
- **Line height:** 1.05 (display), 1.15 (headings), 1.6 (body)
- **Letter spacing:** -0.03em on display, 0.12em on uppercase labels

### Type Scale

| Role | Family | Weight | Size | Line Height | Letter Spacing | Token |
|---|---|---|---|---|---|---|
| display | — | 900 | 64px | 1.05 | -0.03em | `--text-display` |
| heading-lg | — | 900 | 40px | 1.1 | -0.02em | `--text-heading-lg` |
| heading | — | 700 | 24px | 1.2 | -0.01em | `--text-heading` |
| body-lg | — | 400 | 18px | 1.6 | — | `--text-body-lg` |
| body | — | 400 | 16px | 1.6 | — | `--text-body` |
| label | — | 700 | 12px | 1.4 | 0.12em | `--text-label` |

## Spacing & Layout

**Base unit:** 8px
**Density:** airy

### Spacing Scale

| Name | Value | Token |
|---|---|---|
| 8 | 8px | `--spacing-8` |
| 16 | 16px | `--spacing-16` |
| 24 | 24px | `--spacing-24` |
| 32 | 32px | `--spacing-32` |
| 48 | 48px | `--spacing-48` |
| 64 | 64px | `--spacing-64` |
| 96 | 96px | `--spacing-96` |
| 128 | 128px | `--spacing-128` |
| 192 | 192px | `--spacing-192` |

### Border Radius

| Element | Value |
|---|---|
| cards | 0 |
| buttons | 0 |
| inputs | 0 |
| badges | 999px（仅 `.btn-pill` 显式使用） |

全站直角，圆角只出现在 pill 徽章上，混用会立刻散掉。

- **Page max-width:** 1280px
- **Section gap:** 128px
- **Card padding:** 32px
- **Element gap:** 16px

## Components

### Primary Button

**Role:** 主行动，例：保存 / 提交

Slate 900 填充、白字、2px 同色描边、直角、无阴影。字级 16px、字重 700、padding 16px 32px。hover 时填充与文字互换（白底深字、保留描边）；按下时填充换成企业蓝 `#1e40af`、文字白、描边同色。过渡只变颜色，200ms ease-out。

- **States:** hover: 白底深字; active: 企业蓝填充; focus: 2px ring with 2px offset

### Secondary / Ghost Button

白底、slate 900 文字、2px slate 900 描边、直角。hover 反转为深底白字；按下换成企业蓝，与主按钮同一套状态逻辑。按钮是唯一保留「反转」的组件。

### Feature Card（`.flat-card`）

白底、2px slate 900 描边、直角、无阴影、内边距 32px。hover 只把底色提亮为 `#f1f5f9`，文字保持 slate 900，不做整体反转。仅可点击卡加 `.flat-card--invert` 才启用提亮；表单容器卡不参与。

### Clickable Card（`.card-link`）

课程 / 讲师卡共享模式。白卡 + 2px 深描边；hover 底色 `#f1f5f9`、标题/正文/元信息保持深色、价格保持确认绿；按下底色 `#e2e8f0`、描边加深。封面（`.cover`）与头像（`.el-avatar`）是浅色块：`#e2e8f0` 底 + slate 900 字，hover 时不再反转，避免整卡闪烁。

### Form Input

白底、2px slate 900 环（Element Plus `inset` 环）、直角、16px 字级、padding 8px 12px。标签 14px/700 深色，帮助文字 12px 石板灰。聚焦时描边转企业蓝；不改变盒子尺寸。

- **States:** focus: 企业蓝环; disabled: 白底石板灰字

### Top Navigation

高 64px，白底、底部 2px 深描边、无阴影。字标 18px/700 深色；链接 14px/700 深色、间距 24px、hover 反转为深底白字（前台导航保留反转），active 企业蓝。次级入口（管理入口）用提示紫 `#c559f0` 区分。

### Backend Sidebar

256px、背景 `#c7c2bf`、深色文字、右侧 2px 深描边。品牌区深字 + 深色下描边。菜单项 hover 底色加深为 `#b9b3af`、文字保持深色；当前项（`is-active`）使用同一加深底色 `#b9b3af` + 深字，不再出现深色块；选中项再次 hover 保持该底色。下拉浮层为白底、hover `#f1f5f9`。

### Status Badge

直角、12px 字号、700 字重、padding 4px 8px。默认 slate 900 底白字；成功用确认绿底白字；高亮/警告用行动蓝底白字；危险用危险红底白字。永远靠文字与颜色同时传达状态。

### Table

外框 2px slate 900；表头 slate 900 底白字。行 hover 底色 `#f1f5f9`、选中行底色 `#f5f4f2`，行内文字、标签、链接、按钮、展开箭头全部保持自身颜色，不做颜色翻转。表头是页面里唯一的深色横条，数据区永远是浅色。

### Carousel

幻灯片 `#e2e8f0` 浅底 + slate 900 字，外框 2px 深描边。箭头白底、深字、2px 深边框，hover `#e2e8f0`、按下 `#cbd5e1`；指示器非选中 `#64748b` 40% 透明，选中为企业蓝。

## Do's and Don'ts

### Do

- 画布 `#f8fafc`、卡片白，靠 2px 深描边建立层级，不用阴影
- 全站只有一个主蓝（企业蓝），选中与强调用行动蓝小面积点缀
- hover 只提亮底色，不反转前景与背景（按钮与前台导航除外）
- active 用浅色加深或企业蓝，不在数据区铺大面积深色
- 表格选中行与深色表头保持明显区分
- 焦点态保留 2px offset 描边
- 动效不超过 200ms，用 ease-out

### Don't

- 不要让悬停/选中把整块背景变成深色，尤其紧挨深色表头或侧栏时
- 不要混用两种主蓝
- 不要用渐变、阴影或大于直角的圆角
- 不要用缩小字号代替石板灰表达层级
- 不要让按钮缺少 active 反馈

## Surfaces

| Level | Name | Value | Purpose |
|---|---|---|---|
| 0 | Slate Mist | `#f8fafc` | 页面画布 |
| 1 | White | `#ffffff` | 卡片、面板、弹层、前台导航 |
| 2 | Sidebar Grey | `#c7c2bf` | 后台侧栏 |
| 3 | Slate 900 Block | `#0f172a` | 表头、主按钮、页脚、登录侧栏（一页不超过两次） |

## Elevation

- **Rest:** none
- **Hover:** none（只换底色）
- **Focus ring:** `outline: 2px solid #0f172a; outline-offset: 2px`

## Imagery

封面与头像为单色浅块：`#e2e8f0` 底、slate 900 单字、直角裁切。允许灰度图标与线稿示意。不使用渐变、夸张插画或高饱和摄影。

## Layout

12 栏、上限 1280px，容器内边距 24px。区块间距 128px 到 192px，留白本身就是版面的主要材料。区块全部左对齐或贴边，标题不居中。允许整块反转为 slate 900 深色区块，但一页不超过两次（表头、页脚、登录侧栏计入）。

## Agent Prompt Guide

### Implementation Contract

- 以用户请求中的页面、用户任务和真实内容为依据，只实施指定范围；标明缺失的业务信息，不编造数据或能力。
- 先检查现有项目、技术栈与组件；沿用项目结构、路由和依赖，复用已有组件，不重建未要求的页面或功能。
- 沿用项目断点，调整窄屏与桌面的网格和留白；保留信息层级，避免意外横向溢出。
- 对本次涉及的交互，处理键盘焦点与减少动态效果；补齐适用的禁用、加载、空内容与错误状态。
- 完成后按项目现有脚本检查（`npm run type-check`、`npm run build`），仅报告实际运行的测试与视觉检查，并列出未验证项。

EXAMPLE COMPONENT PROMPT:

1. 做一个企业卡片：白底、2px `#0f172a` 描边、直角、无阴影、内边距 32px。上方 130px 高的浅灰封面块（`#e2e8f0` 底、`#0f172a` 单字），下面 16px/700 标题、14px `#0f172a` 正文与 12px 元信息。hover 时整卡底色变 `#f1f5f9`，文字与封面不变；按下底色 `#e2e8f0`，不做位移。

## Similar Brands

- **Stripe** — 同一套克制蓝、白卡加深色描边，动效短促
- **Linear** — 单一主色加浅灰分层，不用装饰性图形

## Quick Start

```css
:root {
  /* Colors */
  --color-black: #0f172a;
  --color-white: #ffffff;
  --color-signal-pink: #1e40af;
  --color-mint: #10b981;
  --color-yellow: #3b82f6;
  --color-ochre: #dc2626;

  /* Surfaces */
  --surface-white: #ffffff;
  --surface-canvas: #f8fafc;
  --surface-black-block: #0f172a;

  /* Typography — Font Families */
  --font-sans: 'Inter', ui-sans-serif, system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;

  /* Typography — Scale */
  --text-display: 64px;
  --leading-display: 1.05;
  --tracking-display: -0.03em;
  --text-heading-lg: 40px;
  --leading-heading-lg: 1.1;
  --tracking-heading-lg: -0.02em;
  --text-heading: 24px;
  --leading-heading: 1.2;
  --tracking-heading: -0.01em;
  --text-body-lg: 18px;
  --leading-body-lg: 1.6;
  --text-body: 16px;
  --leading-body: 1.6;
  --text-label: 12px;
  --leading-label: 1.4;
  --tracking-label: 0.12em;

  /* Typography — Weights */
  --font-weight-regular: 400;
  --font-weight-bold: 700;
  --font-weight-black: 900;

  /* Spacing */
  --spacing-unit: 8px;
  --spacing-8: 8px;
  --spacing-16: 16px;
  --spacing-24: 24px;
  --spacing-32: 32px;
  --spacing-48: 48px;
  --spacing-64: 64px;
  --spacing-96: 96px;
  --spacing-128: 128px;
  --spacing-192: 192px;

  /* Layout */
  --page-max-width: 1280px;
  --section-gap: 128px;
  --card-padding: 32px;
  --element-gap: 16px;

  /* Border Radius */
  --radius-cards: 0;
  --radius-buttons: 0;
  --radius-inputs: 0;
  --radius-buttons-pill: 999px;
}
```
