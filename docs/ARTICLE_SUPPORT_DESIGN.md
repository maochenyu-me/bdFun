# 专栏适配设计方案（feat/article-support）

> 目标：为 bdFun 补齐 B 站专栏（cv 长文 / opus 图文）的原生阅读与互动，并让专栏出现在动态页、
> 搜索、历史、收藏等入口。参考实现：`E:\github_maochenyu_me\some-github\BiliPai` 的
> `feature/article`（约 3300 行，结构化解析，无 WebView）。
>
> 本文件是设计阶段的决策记录，动工前先读它；实现完成后再补「落地情况」小节。

---

## 0. 已确认的需求边界（2026-12-02 访谈结论）

| 决策 | 结论 |
|---|---|
| 设置粒度 | **5 个位置独立开关**（动态/搜索/历史/收藏/空间），默认**全部关闭** |
| 阅读页互动 | 点赞 / 收藏 / 分享 / 评论（专栏无投币，不接） |
| 范围边界 | **对齐 BiliPai 实际实现**，超出范围的部分不做 |
| 正文渲染 | **结构化解析**（不引入 WebView） |
| 动态入口 | 动态页新增独立「专栏」分段 tab |
| 历史 + 收藏 | 两项全做 |
| 空间 + 搜索 | 空间改原生跳转 + 搜索新增专栏 tab |

**不做**：专栏创作/编辑、专栏笔记（note/cvid）、文集详情页的「上下篇」之外的额外功能、
BiliPai 的「订阅」(Subscription) 体系、阅读进度云同步、字号设置（先跟随系统）。

---

## 1. BiliPai 的能力清单（复刻基准）

### 1.1 阅读页 `feature/article`（3300 行）

| 文件 | 职责 |
|---|---|
| `ArticleContentBlockParser.kt` (718) | 正文解析：**三路输入择优** |
| `ArticleContentBlock` (同文件) | 8 种块：Heading / Paragraph / Quote / ListBlock / Code / MediaCard / Image + `ArticleTextSpan` |
| `ArticleDetailScreen.kt` (926) | 整页：加载、顶栏、正文 LazyColumn、互动、评论、共享转场 |
| `ArticleContentLoadPolicy.kt` (136) | 加载状态与重试策略 |
| `ArticleInteractionBar.kt` (413) | 点赞/收藏/分享/评论入口 |
| `ArticleComments.kt` (136) | 复用动态评论（`DynamicViewModel`） |
| `ArticleCollectionEntry.kt` (247) + `ArticleCollectionScreen/Navigation` | 文集卡片与文集页 |
| `ArticleMediaCard*.kt` (77+76+42) | 正文里的卡片（视频/番剧/直播/音乐/投票） |
| `ArticleRichTextRenderer.kt` (63) | `ArticleTextSpan` → `AnnotatedString` |
| `ArticleImagePreviewPolicy.kt` / `ArticleOutline*` / `ArticleReading*` | 图片预览 / 大纲 / 阅读位置与设置 |

### 1.2 正文解析（最关键，照此复刻）

入口 `parseArticleContentBlocks(structuredParagraphs, htmlContent, ops)`：

1. **`structuredParagraphs`**：`data.opus.content.paragraphs[]`，`para_type` 2=图片 3=行内图
   4=引用 5=列表 6=链接卡 7=代码，其余按 text/heading 的 `nodes` 内联解析。
2. **`ops`**：`data.ops[]`（Opus 文档模型，富文本 op 列表）。
3. **`htmlContent`**：`data.content` 是 HTML 时用正则抓 `<h1-6>/<p>/<pre>/<blockquote>/<li>/<figure>/<img>`。
4. **`selectRicherArticleBlocks(structured, ops, html)`** 取信息量最大的那一路。

内联富文本 `ArchiveTextSpan` 支持：字号(`word.font_size` 8..64)、颜色(`word.color`，`#RRGGBB`/
`#AARRGGBB`/`rgb()`)、粗体/斜体/删除线(`word.style`)、链接(`rich.jump_url`)、表情、公式
(`formula.latex_content` 渲染为原文)。

### 1.3 数据获取（`ArticleRepository`）

```
GET /x/article/view  (WBI 签名, 参数 id/gaia_source=main_web/web_location=333.976)
  → ArticleViewData { id,title,summary,banner_url,author,image_urls,origin_image_urls,
                      dyn_id_str,type,content,opus,ops,list,stats }
备用 GET /x/note/publish/info?cvid=xx       （视频笔记，note 类型文章）
增强 GET /x/polymer/web-dynamic/v1/opus/detail?id={dyn_id_str}&features=…（Opus 正文块）
```

`ArticleViewData.opus.paragraphs()` + `ops` + `content` 三者合并 → blocks。
`dyn_id_str` 非空时：点赞走 `dynamic/thumb`，评论 oid = `dyn_id_str`(type 17)。

### 1.4 互动 API

| 能力 | 接口 |
|---|---|
| 点赞 | 有 `dyn_id_str` → `POST x/dynamic/thumb`(dyn_id_str, up=1/2) ；否则 `POST x/article/like`(id, type=1/2, csrf) |
| 收藏 | `POST x/article/favorites/add` / `del` (id, csrf) |
| 状态 | `GET x/article/viewinfo`(WBI: id, mobi_app=pc, from=web, gaia_source=main_web) → `{like, favorite, stats}` |
| 评论 | 动态评论体系，oid = dyn_id_str 或 `article:{id}`，type=17 |
| 历史上报 | `POST x/v2/history/report` 的 article 分支（`business=article`） |

### 1.5 各入口（BiliPai）

| 入口 | BiliPai 做法 |
|---|---|
| 动态页 | 顶部 tab「全部/投稿/番剧/**专栏**」，服务端 `type=article` 过滤；卡片 `DYNAMIC_TYPE_ARTICLE` 的评论目标是 null（不内嵌评论） |
| 搜索 | 独立 `SearchType.ARTICLE`（`search_type=article`，`order`/`category_id` 筛选），卡片显示 图/标题/发布时间·分区/播放·评论·点赞 |
| 历史 | `HistoryFilterPolicy.ARTICLE` 过滤 + `HistoryArticleCard`（封面按专栏比例），点击 → `ArticleDetail` |
| 收藏 | 独立分类 `FavoriteSection.ARTICLE`，`GET x/polymer/web-dynamic/v1/opus/feed/fav?page=&page_size=20`，点击 → ArticleDetail |
| 空间 | 投稿分类里有「专栏」tab，点击 → 原生 `ArticleDetail` |
| 首页推荐 | **没有**（本功能不碰首页） |

---

## 2. bdFun 现状与挂载点

| 位置 | 现状 | 需要改动 |
|---|---|---|
| 阅读页 | 不存在 | 新建 `feature:article` 模块 |
| 动态卡片 | `FeedItemMapper` 已解析 `major.article`（标题/desc/covers）；`FeedContentMapper.feedImages` 已取 article covers | 卡片加「专栏」标识与阅读页跳转；`FeedItem` 加 `articleId` |
| 动态 feed 请求 | `FeedPageApi` 支持 `type` 参数? | 需核实并支持 `type=article` |
| 搜索 | 有 video/user/pgc 三类（`SearchApi.search/searchUsers/searchPgc`） | 新增 `searchArticles` + tab + 卡片 |
| 历史 | `LibraryHistoryMapper` **第 16-17 行 bvid 空就丢弃** | 放开过滤，加 `business` 分支卡片 |
| 收藏 | 视频收藏夹结构（`LibraryRepository.videos`） | 新增专栏收藏入口（可否独立分类需定） |
| 空间 | `SpaceArticleItems` 点击 **外跳浏览器** | 改为原生阅读页 |
| 评论 | 按 oid/type 参数化（`videoCommentTarget`） | 专栏 oid = dyn_id_str 或 `article:{id}`，type 17 |
| 图片查看器 | `PhotoViewerRoot` + `PhotoThumbCache`（页面级） | 正文图片复用查看器 |
| 富文本 | `analyzeRichText`（表情/@/链接，非 HTML） | **不复用**，新写文章富文本渲染器 |
| 路由 | `Route.kt` 密封接口 + `RouteIntents` + Activity 分发 | 新增 `Route.Article` |
| 设置 | `WatchStatsSettings` 模式（独立接口 + StateHolder + Bindings + 索引） | 新增 `ArticleSettings` |

---

## 3. 目标结构（遵循 AGENTS §0.1 二改约定）

### 3.1 模块

```
:feature:article                     新模块，只依赖 core:model / core:domain / core:navigation / TeakUI
  application/
    ArticleDetailStateHolder.kt      加载/错误/重试/互动状态（StateFlow）
    ArticleSettingsGate.kt           读 5 个开关的只读门面（不持有写）
  presentation/
    ArticleDetailScreen.kt           整页装配（短入口）
    ArticleContentBlockParser.kt     解析器（纯 Kotlin，可 JVM 测试）
    ArticleBlockModel.kt             ArticleContentBlock / ArticleTextSpan
    ArticleRichTextRenderer.kt       spans → AnnotatedString
    ArticleBlocks.kt                 每种块的 Composable
    ArticleHeader.kt                 作者/时间/统计
    ArticleInteractionBar.kt         点赞/收藏/分享/评论
    ArticleCollectionCard.kt         文集卡
    ArticleSkeleton.kt               首屏骨架
```

> 解析器放 `presentation` 还是 `core:domain`？→ **放 `feature:article` 内**。BiliPai 也放在
> feature 内；它是「把 JSON 变成 UI 块」的展示相关转换，不是领域规则。解析器本身是纯函数，
> 可在 feature 模块做纯 JVM 测试。

```
:core:model
  article/ArticleModels.kt           ArticleDetail / ArticleAuthor / ArticleStats / ArticleCollection
:core:domain
  ArticleRepository.kt               只读端口：detail(id) / info(id) / collection(id) / favoriteArticles(page)
  ArticleActionsRepository.kt        写端口：like / favorite
  ArticleSettings.kt                 5 个开关接口
:infra:bili
  ArticleApi.kt                      view / viewinfo / favorites/add|del / like / opus feed fav
  mapper/ArticleMapper.kt            JSON → core:model
  BiliArticleRepository.kt           实现只读端口
  BiliArticleActionsRepository.kt    实现写端口
```

### 3.2 路由

`core:navigation/Route.kt`：
```kotlin
data class Article(
    val articleId: Long,
    val dynamicId: String = "",      // opus / 动态专栏：dyn_id_str
    val title: String = "",          // 卡片快照，避免加载中空白标题
) : Route
```
> 新增 `Route` 分支会触发 `RouteIntents` / `RouteJsonCodec` 的 when 穷尽检查——这是**上游共享
> 文件**，改动要按 `[本地修改]` 标注。

### 3.3 Activity

`ArticleActivity`：薄壳，只做 `readRouteIntent` → 组合 `ArticleDetailScreen`，复用
`TeakActivityScaffold` 与 `BackgroundDiscDockLift`（唱片位置与其他独立页一致）。

### 3.4 设置（对齐 WatchStatsSettings 模式，全默认关闭）

```kotlin
interface ArticleSettings {
    var articleEnabledInDynamic: Boolean   // 动态页「专栏」tab 与专栏卡片
    var articleEnabledInSearch: Boolean    // 搜索「专栏」tab
    var articleEnabledInHistory: Boolean   // 历史页专栏条目
    var articleEnabledInFavorite: Boolean  // 收藏页专栏分类
    var articleEnabledInSpace: Boolean     // 空间投稿「专栏」tab
}
```
- 存储：`ArticleSettingsStateHolder` → 独立 `article_*` 键
- 投影：`SettingsBindings.articleEnabledXxx` + `IndexedSettingBindings` 5 条
- 索引：`app/src/main/assets/settings-index.json` 新增「专栏」分组 + 5 个 switch，跑
  `python3 tools/sync-settings-catalog.py`
- **关闭时路径必须与未加此功能一致**：
  - 动态：tab 不出现、专栏卡片按原动态卡渲染（不给专栏标识、点击仍是动态详情）
  - 搜索：tab 不出现
  - 历史：专栏条目仍被过滤掉（保持原 bvid 空丢弃行为）
  - 收藏：分类不出现
  - 空间：专栏 tab 维持原来的外跳浏览器行为

> ⚠️ 「关闭时完全一致」是最容易漏的一条。每个入口都要有显式的 `if (enabled)` 分支，
> 并且默认值走旧路径，而不是「UI 藏起来但后台还在请求」。

---

## 4. 各入口接入细节

### 4.1 动态页

1. `FeedTab`/分类常量新增「专栏」（服务端 `type=article`）。需先核实
   `FeedPageApi` 是否已支持 `type` 请求参数。
2. 专栏卡：`FeedCardAttachments` 增加专栏分支——显示标题 + 封面（已有 `major.article`）。
3. `FeedItem` 增加 `articleId: Long`（来自 `major.article.id` 或 `major.opus.id_str`）。
4. 点击：`articleId > 0` → `Route.Article`；否则维持原 `openFeed`。

### 4.2 搜索

1. `SearchApi.searchArticles(keyword, page)`：`search_type=article`、`page_size=20`。
2. 新增 `searchArticleItems` 排序与 tab UI（复用现有 `teakSlidingChipRow`）。
3. 卡片：`SearchArticleCard`（图 + 标题 + 时间·分区 + 三统计）。

### 4.3 历史

1. `LibraryHistoryMapper`：`business == "article"` 时保留条目（bvid 空也不丢）。
2. `HistoryItem` 已有 `business`；补 `articleId`（`history.oid`）。
3. 历史卡片：专栏条目的封面比例与视频不同，按 `ArticleSharedTransition` 的 16:10 相似比例
   （**需在 BiliPai 里核实** `resolveHistoryArticleCoverAspectRatio`）。
4. 点击：`business == article` → `Route.Article`。

### 4.4 收藏

1. 新增 `GET x/polymer/web-dynamic/v1/opus/feed/fav`。
2. **结构待定**：bdFun 收藏页是「收藏夹列表 → 收藏夹内视频」结构。专栏收藏没有收藏夹概念，
   要么做独立顶部分类，要么做成「专栏收藏」伪收藏夹。**这是待确认问题（见 §6）**。

### 4.5 空间

`SpaceArticleItems` 的 `onClick`：开关开 → `Route.Article`；关 → 原外跳。

---

## 5. 合并上游风险控制（强制）

- 新文件全部首行 `// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。`
- 触碰上游文件的每一处加 `// [本地修改] …` 并说明原因。
- 预计触碰的上游文件（越少越好）：
  `Route.kt`（加 1 个分支）、`RouteIntents.kt`（加 1 分支）、`RouteJsonCodec`（加 1 分支）、
  `SettingsRepository.kt`（加 1 行继承 + 1 行访问器）、`SettingsBindings.kt`（加 5 行）、
  `IndexedSettingBindings.kt`（加 5 条）、`FeedItemMapper/FeedContentMapper`（加 articleId）、
  `LibraryHistoryMapper`（放开过滤 + articleId）、`FeedTab` 常量、搜索 tab 常量、
  `SpaceArticleItems`（1 处跳转）、`settings-index.json`。
- **不动**：`BiliApi`(3758 行) 不动，新 API 走独立 `ArticleApi.kt` 分片；`SettingsStore` 不动。
- 解析器与渲染器全部新文件，不改 `analyzeRichText`。

---

## 6. 动工前的核实结果（2026-12-02 自查）

1. ✅ **收藏页结构**：bdFun 收藏页有三个 mode（收藏/历史/稍后再看）；收藏夹是视频收藏夹结构。
   专栏收藏（opus fav）没有收藏夹概念 → 采用「收藏页顶部新增独立分类胶囊」的方式，
   与历史分类胶囊（`LibraryHistoryCategoryBar`）同一套控件，**不动收藏夹数据模型**。
2. ✅ **动态 feed 的 type 参数**：`core:domain/FeedSource.kt` 的 `dynamicFeedTypes` **已包含
   `"article"`**，`dynamicFeedParams(type, ...)` 已支持；只需在 `DynamicFeedTab` 加一项。
3. ✅ **首页推荐**：确认不做（BiliPai 也没有）。
4. ✅ **文集**：包含。BiliPai 的 `ArticleCollectionCard` 随正文详情一起出现，只需要
   `ArticleViewData.list.id` + `GET x/article/list/web/articles?id=`。上下篇导航做最简版。
5. ✅ **历史封面比例**：BiliPai `resolveHistoryArticleCoverAspectRatio() = 16f / 10f`（已核实）。
6. ✅ **空间「专栏」tab**：`SpaceArticleItems` 已存在且已有列表数据，只改点击跳转。

**新增发现**：`HistoryCategory` 已经有 `Article("专栏")` 分类，历史 mapper 因 `bvid.isBlank()`
把专栏条目丢了，所以分类永远没内容——放开过滤即可。

**新增决策**：动态页「专栏」tab 走 `DynamicFeedTab` 枚举 + `AppGraph.settings.dynamicFeedTabs`
的既有可配置机制，是否显示由 `articleEnabledInDynamic` 开关 + `dynamicFeedTabs` 共同决定
（只有开关开且用户在该设置里勾了专栏才显示，默认不显示）。

---

## 7. 实施步骤（按 tracer-bullet 顺序）

1. `:feature:article` 模块 + 解析器 + 块渲染 + 单测（先能渲染一条固定 JSON）。
2. `:core:model` / `:core:domain` / `:infra:bili` 三层 + mapper 单测（真实响应样本）。
3. `Route.Article` + `ArticleActivity` + 装配接线（先能打通入口）。
4. 设置接口 + StateHolder + Bindings + 索引（5 开关）。
5. 空间跳转（最小下游改动，先验证阅读页）。
6. 动态页 tab + 卡片 + 跳转。
7. 搜索 tab。
8. 历史。
9. 收藏。
10. 收尾：`checkLayering` / 尺寸门槛 / 构建 / 装机验证。

---

## 8. 验证清单

- [ ] `checkLayering`（Kotlin PSI 0 violations）
- [ ] `:feature:article:test`（解析器：段落/图片/引用/列表/代码/富文本/链接卡）
- [ ] `:infra:bili:test`（mapper：真实响应样本，注明来源日期）
- [ ] `:app:testDebugUnitTest`（设置往返）
- [ ] `:app:assembleDebug` / `assembleRelease`
- [ ] 装机：5 个入口逐个开关验证「关闭 = 原行为」
- [ ] 装机：阅读页正文长文/图/代码/引用/列表/链接卡
- [ ] 装机：点赞、收藏、评论、分享
- [ ] 装机：从动态/搜索/历史/收藏/空间各入口进入阅读页，返回行为正确