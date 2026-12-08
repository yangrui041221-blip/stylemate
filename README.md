# AI Closet Web

一个以 Web 为主的智能衣橱 MVP。

当前版本已经打通这几条主链路：

- 衣橱录入与管理
- AI 搭配推荐
- 视频助手检索与问答
- 衣物处理预览
- 虚拟试穿预览 / 本地 OOTDiffusion 优先接入
- 天气驱动的每日推荐
- 用户偏好、点赞/保存/不喜欢反馈重排

项目目录：`D:\作业\衣柜\ai-closet-web`

外部试穿仓库：`D:\作业\衣柜\OOTDiffusion-main`

## 运行方式

```bash
npm install
npm run dev
```

打开：

```text
http://localhost:3000
```

如果终端提示“Another next dev server is already running”，说明同一个项目目录已经有一个开发服务器在跑。直接打开提示里的端口，或者先结束旧进程再重启。

```bash
taskkill /PID <PID> /F
npm run dev
```

校验：

```bash
npm run lint
npm run build
```

## 环境变量

参考 [`.env.example`](./.env.example)：

- `OPENAI_API_KEY`
  作用：视频当前帧分析时启用 OpenAI Vision
- `OPENAI_VISION_MODEL`
  作用：覆盖默认视觉模型，默认是 `gpt-4o-mini`
- `OOTD_REPO_ROOT`
  作用：指定本地 `OOTDiffusion-main` 目录

## 当前数据存储

当前不是正式数据库，仍然使用本地 JSON 持久化：

- [`data/closet.json`](./data/closet.json)
  作用：用户资料、衣物、预置搭配、互动记录都存这里

核心读写层在：

- [`src/lib/store.ts`](./src/lib/store.ts)

## 快速找代码

如果你只想快速定位功能，先看这一段：

- 改全局布局 / 导航 / 主题 / 语言
  看 [`src/app/layout.tsx`](./src/app/layout.tsx)、[`src/components/shell/app-shell.tsx`](./src/components/shell/app-shell.tsx)、[`src/components/providers/preferences-provider.tsx`](./src/components/providers/preferences-provider.tsx)
- 改首页推荐卡片
  看 [`src/app/page.tsx`](./src/app/page.tsx)、[`src/components/home/home-dashboard.tsx`](./src/components/home/home-dashboard.tsx)
- 改衣橱页、上传、筛选、排序
  看 [`src/app/wardrobe/page.tsx`](./src/app/wardrobe/page.tsx)、[`src/components/wardrobe/wardrobe-page.tsx`](./src/components/wardrobe/wardrobe-page.tsx)、[`src/components/wardrobe/upload-panel.tsx`](./src/components/wardrobe/upload-panel.tsx)
- 改衣物详情页
  看 [`src/app/wardrobe/[id]/page.tsx`](./src/app/wardrobe/[id]/page.tsx)、[`src/components/wardrobe/garment-detail-page.tsx`](./src/components/wardrobe/garment-detail-page.tsx)
- 改搭配列表页
  看 [`src/app/outfits/page.tsx`](./src/app/outfits/page.tsx)、[`src/components/outfits/outfits-page.tsx`](./src/components/outfits/outfits-page.tsx)
- 改视频助手
  看 [`src/app/assistant/page.tsx`](./src/app/assistant/page.tsx)、[`src/components/assistant/video-stylist.tsx`](./src/components/assistant/video-stylist.tsx)
- 改 AI Studio
  看 [`src/app/studio/page.tsx`](./src/app/studio/page.tsx)、[`src/components/studio/ai-studio.tsx`](./src/components/studio/ai-studio.tsx)
- 改个人资料、城市、风格关键词
  看 [`src/app/profile/page.tsx`](./src/app/profile/page.tsx)、[`src/components/profile/profile-page.tsx`](./src/components/profile/profile-page.tsx)、[`src/app/api/profile/route.ts`](./src/app/api/profile/route.ts)
- 改推荐算法 / 个性化重排
  看 [`src/lib/recommendations.ts`](./src/lib/recommendations.ts)、[`src/lib/queries.ts`](./src/lib/queries.ts)
- 改视频分析 / OpenAI Vision
  看 [`src/lib/frame-analysis.ts`](./src/lib/frame-analysis.ts)、[`src/app/api/assistant/search/route.ts`](./src/app/api/assistant/search/route.ts)
- 改天气逻辑
  看 [`src/lib/weather.ts`](./src/lib/weather.ts)、[`src/app/api/ai/daily-engine/route.ts`](./src/app/api/ai/daily-engine/route.ts)
- 改虚拟试穿 / OOTDiffusion 适配
  看 [`src/lib/ootd-adapter.ts`](./src/lib/ootd-adapter.ts)、[`src/app/api/ai/virtual-tryon/route.ts`](./src/app/api/ai/virtual-tryon/route.ts)

## 主要功能数据流

### 1. 衣橱上传链路

`UploadPanel` -> `/api/garments` -> `createGarments()` -> `writeStore()` -> `data/closet.json`

对应文件：

- [`src/components/wardrobe/upload-panel.tsx`](./src/components/wardrobe/upload-panel.tsx)
- [`src/app/api/garments/route.ts`](./src/app/api/garments/route.ts)
- [`src/lib/queries.ts`](./src/lib/queries.ts)
- [`src/lib/store.ts`](./src/lib/store.ts)

### 2. 视频助手链路

`VideoStylist` -> `/api/assistant/search` -> `assistantSearch()` -> `analyzeLiveFrame()` -> `buildOutfitRecommendations()`

对应文件：

- [`src/components/assistant/video-stylist.tsx`](./src/components/assistant/video-stylist.tsx)
- [`src/app/api/assistant/search/route.ts`](./src/app/api/assistant/search/route.ts)
- [`src/lib/queries.ts`](./src/lib/queries.ts)
- [`src/lib/frame-analysis.ts`](./src/lib/frame-analysis.ts)
- [`src/lib/recommendations.ts`](./src/lib/recommendations.ts)

### 3. AI Studio 试穿链路

`AIStudio` -> `/api/ai/virtual-tryon` -> `buildTryOnWithOotd()` / `buildTryOnFallback()`

对应文件：

- [`src/components/studio/ai-studio.tsx`](./src/components/studio/ai-studio.tsx)
- [`src/app/api/ai/virtual-tryon/route.ts`](./src/app/api/ai/virtual-tryon/route.ts)
- [`src/lib/ootd-adapter.ts`](./src/lib/ootd-adapter.ts)
- [`src/lib/ai-engine.ts`](./src/lib/ai-engine.ts)

### 4. 每日推荐链路

`AIStudio` -> `/api/ai/daily-engine` -> `resolveDailyWeather()` -> `buildDailyEngine()` -> `getRecommendations()`

对应文件：

- [`src/components/studio/ai-studio.tsx`](./src/components/studio/ai-studio.tsx)
- [`src/app/api/ai/daily-engine/route.ts`](./src/app/api/ai/daily-engine/route.ts)
- [`src/lib/weather.ts`](./src/lib/weather.ts)
- [`src/lib/ai-engine.ts`](./src/lib/ai-engine.ts)
- [`src/lib/queries.ts`](./src/lib/queries.ts)

### 5. 互动反馈链路

页面按钮 -> `/api/interactions` -> `recordInteraction()` -> `buildInteractionState()` -> 推荐重排

对应文件：

- [`src/hooks/use-interactions.ts`](./src/hooks/use-interactions.ts)
- [`src/app/api/interactions/route.ts`](./src/app/api/interactions/route.ts)
- [`src/lib/queries.ts`](./src/lib/queries.ts)
- [`src/lib/store.ts`](./src/lib/store.ts)
- [`src/lib/recommendations.ts`](./src/lib/recommendations.ts)

## 目录结构说明

```text
src/
  app/                Next.js App Router 页面和 API
  components/         页面组件、布局组件、基础 UI
  hooks/              前端交互状态 Hook
  lib/                数据层、推荐层、AI 适配层、文案和类型
data/
  closet.json         本地持久化数据
public/
  *.svg               静态图标资源
```

## 文件到功能的详细映射

### 根目录文件

- [`package.json`](./package.json)
  作用：项目依赖和脚本入口
- [`package-lock.json`](./package-lock.json)
  作用：锁定依赖版本
- [`next.config.ts`](./next.config.ts)
  作用：Next.js 配置
- [`tsconfig.json`](./tsconfig.json)
  作用：TypeScript 编译配置
- [`eslint.config.mjs`](./eslint.config.mjs)
  作用：ESLint 规则配置
- [`.env.example`](./.env.example)
  作用：可选环境变量模板
- [`postcss.config.mjs`](./postcss.config.mjs)
  作用：Tailwind/PostCSS 配置
- [`next-env.d.ts`](./next-env.d.ts)
  作用：Next.js 的 TypeScript 声明文件

### `data/`

- [`data/closet.json`](./data/closet.json)
  作用：当前唯一持久化数据源，包含用户资料、衣物、搭配、互动记录

### `public/`

- [`public/icon.svg`](./public/icon.svg)
  作用：静态图标资源
- [`public/window.svg`](./public/window.svg)
  作用：静态图标资源
- [`public/file.svg`](./public/file.svg)
  作用：静态图标资源
- [`public/globe.svg`](./public/globe.svg)
  作用：静态图标资源
- [`public/next.svg`](./public/next.svg)
  作用：静态图标资源
- [`public/vercel.svg`](./public/vercel.svg)
  作用：静态图标资源

### `src/app/`

- [`src/app/layout.tsx`](./src/app/layout.tsx)
  作用：全局 HTML、元信息、主题/语言 Provider 和全局 Shell 入口
- [`src/app/globals.css`](./src/app/globals.css)
  作用：全局样式、颜色变量、主题样式
- [`src/app/manifest.ts`](./src/app/manifest.ts)
  作用：PWA manifest 生成
- [`src/app/page.tsx`](./src/app/page.tsx)
  作用：首页路由，拉取 dashboard 数据
- [`src/app/assistant/page.tsx`](./src/app/assistant/page.tsx)
  作用：视频助手页面路由
- [`src/app/outfits/page.tsx`](./src/app/outfits/page.tsx)
  作用：搭配列表页面路由
- [`src/app/profile/page.tsx`](./src/app/profile/page.tsx)
  作用：个人资料页面路由
- [`src/app/studio/page.tsx`](./src/app/studio/page.tsx)
  作用：AI Studio 页面路由，同时把用户城市传给 Studio
- [`src/app/wardrobe/page.tsx`](./src/app/wardrobe/page.tsx)
  作用：衣橱页面路由
- [`src/app/wardrobe/[id]/page.tsx`](./src/app/wardrobe/[id]/page.tsx)
  作用：衣物详情页面路由

### `src/app/api/`

- [`src/app/api/garments/route.ts`](./src/app/api/garments/route.ts)
  作用：衣物列表读取、批量新建衣物
- [`src/app/api/garments/[id]/route.ts`](./src/app/api/garments/[id]/route.ts)
  作用：单件衣物详情接口
- [`src/app/api/recommendations/route.ts`](./src/app/api/recommendations/route.ts)
  作用：按场景返回推荐搭配
- [`src/app/api/interactions/route.ts`](./src/app/api/interactions/route.ts)
  作用：保存 `LIKE / DISLIKE / SAVE / SHARE` 互动记录
- [`src/app/api/profile/route.ts`](./src/app/api/profile/route.ts)
  作用：读取和更新用户资料
- [`src/app/api/assistant/search/route.ts`](./src/app/api/assistant/search/route.ts)
  作用：视频助手问答入口
- [`src/app/api/ai/garment-process/route.ts`](./src/app/api/ai/garment-process/route.ts)
  作用：衣物预处理接口
- [`src/app/api/ai/body-parse/route.ts`](./src/app/api/ai/body-parse/route.ts)
  作用：人体解析接口
- [`src/app/api/ai/virtual-tryon/route.ts`](./src/app/api/ai/virtual-tryon/route.ts)
  作用：虚拟试穿接口，优先调本地 OOTDiffusion
- [`src/app/api/ai/daily-engine/route.ts`](./src/app/api/ai/daily-engine/route.ts)
  作用：每日推荐接口，负责接天气和推荐引擎

### `src/components/shell/`

- [`src/components/shell/app-shell.tsx`](./src/components/shell/app-shell.tsx)
  作用：全站布局、侧边导航、移动端底部导航、主题切换、语言切换

### `src/components/providers/`

- [`src/components/providers/preferences-provider.tsx`](./src/components/providers/preferences-provider.tsx)
  作用：管理前端主题和语言偏好，写入 localStorage

### `src/components/ui/`

- [`src/components/ui/button.tsx`](./src/components/ui/button.tsx)
  作用：全局按钮样式封装
- [`src/components/ui/card.tsx`](./src/components/ui/card.tsx)
  作用：卡片容器 UI
- [`src/components/ui/badge.tsx`](./src/components/ui/badge.tsx)
  作用：徽标 UI
- [`src/components/ui/section-heading.tsx`](./src/components/ui/section-heading.tsx)
  作用：统一的区块标题 UI

### `src/components/home/`

- [`src/components/home/home-dashboard.tsx`](./src/components/home/home-dashboard.tsx)
  作用：首页主内容，包括统计、今日推荐、久未穿单品

### `src/components/wardrobe/`

- [`src/components/wardrobe/wardrobe-page.tsx`](./src/components/wardrobe/wardrobe-page.tsx)
  作用：衣橱主页面，负责搜索、筛选、排序、空状态
- [`src/components/wardrobe/upload-panel.tsx`](./src/components/wardrobe/upload-panel.tsx)
  作用：上传衣物、填写基础信息、提交到后端
- [`src/components/wardrobe/garment-tile.tsx`](./src/components/wardrobe/garment-tile.tsx)
  作用：单件衣物卡片
- [`src/components/wardrobe/garment-detail-page.tsx`](./src/components/wardrobe/garment-detail-page.tsx)
  作用：衣物详情页，展示基础信息、穿着历史和相关搭配

### `src/components/outfits/`

- [`src/components/outfits/outfits-page.tsx`](./src/components/outfits/outfits-page.tsx)
  作用：搭配页，支持保存、好看、不好看、分享反馈

### `src/components/assistant/`

- [`src/components/assistant/video-stylist.tsx`](./src/components/assistant/video-stylist.tsx)
  作用：视频助手主页面
  包含：
  - 摄像头开启/关闭
  - 语音识别
  - 语音播报
  - 当前帧截取
  - 视频问答
  - 从当前帧直接提取衣物并写入衣橱
  - 对推荐结果做保存 / 好看 / 不好看反馈

### `src/components/studio/`

- [`src/components/studio/ai-studio.tsx`](./src/components/studio/ai-studio.tsx)
  作用：AI Studio 工作台
  包含：
  - 衣物处理预览
  - 虚拟试穿入口
  - 每日推荐入口
  - 视频检索入口

### `src/components/profile/`

- [`src/components/profile/profile-page.tsx`](./src/components/profile/profile-page.tsx)
  作用：个人资料页，可编辑姓名、城市、风格关键词

### `src/hooks/`

- [`src/hooks/use-interactions.ts`](./src/hooks/use-interactions.ts)
  作用：前端读取和写入互动状态的 Hook

### `src/lib/`

- [`src/lib/domain.ts`](./src/lib/domain.ts)
  作用：领域枚举定义，比如衣物类别、季节、场景、语言、主题
- [`src/lib/types.ts`](./src/lib/types.ts)
  作用：全项目共享 TypeScript 类型
- [`src/lib/content.ts`](./src/lib/content.ts)
  作用：中英文文案、颜色标签、场景标签、类别标签
- [`src/lib/utils.ts`](./src/lib/utils.ts)
  作用：通用工具函数，比如 `cn`、日期格式化、闲置天数计算
- [`src/lib/browser-speech.d.ts`](./src/lib/browser-speech.d.ts)
  作用：浏览器语音识别的类型补充
- [`src/lib/store.ts`](./src/lib/store.ts)
  作用：本地 JSON 数据读写、衣物标准化、互动状态聚合
- [`src/lib/queries.ts`](./src/lib/queries.ts)
  作用：项目的核心业务层
  包含：
  - 读取 dashboard 数据
  - 读取衣橱
  - 读取单件衣物详情
  - 读取推荐
  - 保存互动记录
  - 更新用户资料
  - 视频助手搜索与问答
  - 新建衣物
- [`src/lib/recommendations.ts`](./src/lib/recommendations.ts)
  作用：推荐算法和个性化重排
  包含：
  - 基础搭配组合生成
  - 分数计算
  - 去重
  - 根据用户喜欢 / 不喜欢 / 保存 / 风格关键词重排
- [`src/lib/weather.ts`](./src/lib/weather.ts)
  作用：天气查询与天气数据标准化，当前接的是 Open-Meteo
- [`src/lib/ai-engine.ts`](./src/lib/ai-engine.ts)
  作用：AI 能力的本地启发式实现层
  包含：
  - 衣物处理
  - 人体解析
  - 试穿预览
  - 每日推荐整合
- [`src/lib/frame-analysis.ts`](./src/lib/frame-analysis.ts)
  作用：视频帧分析层
  包含：
  - OpenAI Vision 调用
  - 启发式回退
  - 当前帧分析结果组装
- [`src/lib/ootd-adapter.ts`](./src/lib/ootd-adapter.ts)
  作用：本地 OOTDiffusion 适配层
  包含：
  - 检查本地仓库
  - 写入输入图片
  - 调 Python 推理
  - 失败时回退预览模式
- [`src/lib/mock-art.ts`](./src/lib/mock-art.ts)
  作用：生成 SVG 预览图，用于当前启发式流程的可视化输出

## 还没做完的部分

下面这些还不是最终版本：

- 还没有正式数据库，当前仍然是 `data/closet.json`
- 还没有登录/注册系统
- 还没有真正的服装识别模型、人体解析模型、兼容性评分模型
- App 端没有做，当前是 Web 优先

## 建议阅读顺序

如果你第一次接这个项目，建议按这个顺序看：

1. [`src/app/layout.tsx`](./src/app/layout.tsx)
2. [`src/components/shell/app-shell.tsx`](./src/components/shell/app-shell.tsx)
3. [`src/lib/queries.ts`](./src/lib/queries.ts)
4. [`src/lib/recommendations.ts`](./src/lib/recommendations.ts)
5. [`src/components/assistant/video-stylist.tsx`](./src/components/assistant/video-stylist.tsx)
6. [`src/components/studio/ai-studio.tsx`](./src/components/studio/ai-studio.tsx)
7. [`src/lib/frame-analysis.ts`](./src/lib/frame-analysis.ts)
8. [`src/lib/ootd-adapter.ts`](./src/lib/ootd-adapter.ts)

这样能最快理解“页面层 -> 业务层 -> AI 适配层”的关系。
