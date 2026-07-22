# 猫眼电影 Android 项目文档

## 一、项目概述

基于猫眼电影开放 API（`https://apis.netstart.cn/maoyan/`）实现的 Android 原生应用，使用 **Java + XML** 开发。  
复刻了猫眼 App 的核心功能：**首页浏览、搜索、城市切换、电影详情、图集浏览、视频播放**。

| 项目信息 | 详情 |
|---------|------|
| 语言 | Java 11 |
| 最低 SDK | API 26 (Android 8.0) |
| UI 框架 | Material Design 3 + ConstraintLayout |
| 网络层 | Retrofit2 + Gson + OkHttp |
| 图片加载 | Glide |
| 定位服务 | Android LocationManager（无 Google Play Services 依赖） |

---

## 二、项目结构

```
app/src/main/java/com/example/maoyanfilm/
│
├── Constants.java              ← 全局常量（Intent Key 等）
├── MainActivity.java           ← 入口 Activity，底部导航容器
│
├── activity/                   ← 各页面 Activity
│   ├── MovieDetailActivity.java   电影详情页
│   ├── MovieListActivity.java     "全部 >" 列表页
│   ├── SearchActivity.java        搜索页（建议+历史+结果）
│   ├── CityPickerActivity.java    城市选择页（GPS+搜索+字母索引）
│   ├── PhotoGalleryActivity.java  图集浏览页（ViewPager2）
│   └── VideoPlayerActivity.java   视频播放页
│
├── fragment/                   ← Fragment
│   ├── MovieFragment.java         电影首页（核心）
│   ├── CinemaFragment.java        影院（占位）
│   ├── ShowFragment.java          演出（占位）
│   └── MineFragment.java          我的（占位）
│
├── adapter/                    ← RecyclerView 适配器
│   ├── MovieAdapter.java          电影卡片（3 种模式：小卡/横条/列表）
│   ├── BannerAdapter.java         Banner 轮播图
│   ├── TopRatedAdapter.java       最受好评榜单
│   └── CategoryAdapter.java       分类入口栏
│
├── model/                      ← 数据模型（Gson 解析）
│   ├── MovieModel.java            通用电影模型
│   ├── TopRatedMovie.java         好评电影模型
│   ├── SearchMovieItem.java       搜索结果条目
│   ├── SearchSuggestResponse.java 搜索建议响应
│   ├── MovieDetailResponse.java   电影详情响应
│   ├── HotMovieResponse.java      热映列表响应
│   ├── ComingMovieResponse.java   待映列表响应
│   ├── MostExpectedResponse.java  最受期待响应
│   ├── TopRatedResponse.java      好评榜单响应
│   ├── CityResponse.java          城市列表响应
│   └── LocationCityResponse.java  GPS定位城市响应
│
├── network/                    ← 网络层
│   ├── ApiService.java            Retrofit API 接口定义（7 个端点）
│   └── RetrofitClient.java        Retrofit 单例（Holder 模式）
│
├── view/                       ← 自定义控件
│   ├── StackedMediaView.java      媒体卡片轮播控件
│   └── BetterNestedScrollView.java 优化过的滚动容器
│
└── util/                       ← 工具类
    └── SearchHistoryHelper.java    搜索历史（SharedPreferences）
```

---

## 三、主要流程

### 3.1 应用启动流程

```
App 启动
  → MainActivity.onCreate()
    → 初始化 BottomNavigationView（电影/影院/演出/我的）
    → 默认显示 MovieFragment（首页）
    → 点击 Tab 切换 Fragment（hide/show 复用，无重建）
```

### 3.2 电影首页加载流程

```
MovieFragment.onCreateView()
  → 初始化 RecyclerView（横向列表）
  → 并行发起 4 个 API 请求:
      ├── /index/movieOnInfoList   → 正在热映 + Banner 数据
      ├── /index/comingList        → 即将上映
      ├── /index/mostExpected      → 近期最受期待
      └── /index/topRatedMovies    → 最受好评榜单
  → 各回调中设置 Adapter，数据渲染
```

### 3.3 搜索流程

```
用户点击搜索栏
  → SearchActivity 启动
  → 输入关键词 → 300ms 防抖 → 调用 /search/suggest
  → 显示实时建议下拉
  → 点击建议项 → 直接跳转电影详情页
  → 点击"搜索"或键盘确认 → 调用 /search/movies
  → 展示搜索结果列表 → 点击 → 跳转详情页
```

### 3.4 电影详情加载流程

```
MovieDetailActivity.onCreate()
  → fillFromIntent()  用 Intent 携带的基础数据快速填充 UI
  → loadMovieDetail() 调用 /movie/detail?movieId=xxx
  → 回调中填充：
      ├── 海报/剧照/视频 → StackedMediaView 媒体轮播
      ├── 基本信息 → 片名/评分/想看/场次
      ├── 类型标签 → 剧情/喜剧/IMAX
      ├── 剧情简介 → 可展开/收起
      └── 演职人员 → 头像卡片横滑
```

### 3.5 城市切换流程

```
点击城市名 → CityPickerActivity 启动
  ├── 热门城市 Chip 标签
  ├── 搜索框实时过滤
  ├── 右侧 A-Z 字母索引
  └── GPS 定位按钮
       → 请求权限 → LocationManager 获取坐标
       → 调用 /city/latlng?lat=xxx&lng=xxx
       → 选中城市 → setResult 返回 → MovieFragment 重载数据
```

---

## 四、API 接口一览

所有接口基于 `https://apis.netstart.cn/maoyan/`。

| 接口 | 用途 | 调用位置 |
|------|------|---------|
| `index/movieOnInfoList` | 正在热映 | MovieFragment, MovieListActivity, VideoPlayerActivity |
| `index/comingList?ci=&limit=` | 即将上映 | MovieFragment, MovieListActivity |
| `index/mostExpected?ci=&limit=&offset=` | 近期最受期待 | MovieFragment, MovieListActivity |
| `index/topRatedMovies` | 最受好评 | MovieFragment |
| `movie/detail?movieId=` | 电影详情 | MovieDetailActivity, VideoPlayerActivity |
| `search/suggest?kw=&cityId=1&stype=-1` | 搜索建议 | SearchActivity |
| `search/movies?keyword=&ci=&offset=&limit=` | 电影搜索 | SearchActivity |
| `cities.json` | 城市列表 | CityPickerActivity |
| `city/latlng?lat=&lng=` | GPS→城市 | CityPickerActivity |

---

## 五、包职责详解

### 5.1 `activity/` — 页面

| 类 | 对应页面 | 核心职责 |
|----|---------|---------|
| `MovieDetailActivity` | 电影详情 | 海报轮播 + 剧情展开/收起 + 演员卡片 + 想看/看过 + 购票 |
| `MovieListActivity` | "全部 >" 列表 | 复用 MovieAdapter.LIST 模式的全宽横条列表 |
| `SearchActivity` | 搜索 | 实时建议 + 搜索历史 + 搜索结果三条数据链路 |
| `CityPickerActivity` | 城市选择 | GPS 定位 + 搜索过滤 + 字母索引 |
| `PhotoGalleryActivity` | 图集 | ViewPager2 滑动浏览全部剧照 |
| `VideoPlayerActivity` | 视频 | VideoView + 简介/评论 Tab + 推荐电影 |

### 5.2 `fragment/` — 首页 Tab

| 类 | 对应 Tab | 状态 |
|----|---------|------|
| `MovieFragment` | 电影 | ✅ 完整实现（Banner + 分类 + 4 个电影列表 + 城市切换） |
| `CinemaFragment` | 影院 | ⏳ 占位 |
| `ShowFragment` | 演出 | ⏳ 占位 |
| `MineFragment` | 我的 | ⏳ 占位 |

### 5.3 `adapter/` — 适配器

| 类 | 使用布局 | 使用场景 |
|----|---------|---------|
| `MovieAdapter` | `item_movie_card.xml` / `item_movie_row.xml` | 3 种模式：`HOT`（小竖卡）、`COMING`（小竖卡）、`LIST`（全宽横条） |
| `BannerAdapter` | `item_banner.xml` | 首页 Banner 轮播（无限循环） |
| `TopRatedAdapter` | `item_top_rated.xml` | 最受好评榜单（排名序号 + 购票按钮） |
| `CategoryAdapter` | `item_category.xml` | 首页分类入口（横向图标+文字） |

### 5.4 `model/` — 数据模型

所有模型字段通过 `@SerializedName` 与 API JSON 字段映射。Gson 通过反射注入，无需 Setter。

核心模型 `MovieModel` 被多个页面共用，通过 `getPosterUrl(w, h)` 方法动态替换图片 URL 中的 `w.h` 占位符为实际尺寸。

### 5.5 `network/` — 网络层

- **`ApiService`**：Retrofit 接口，定义了全部 9 个 API 端点
- **`RetrofitClient`**：Holder 模式单例，配置了 OkHttp（15s 超时、User-Agent 头、日志拦截器）

### 5.6 `view/` — 自定义控件

- **`StackedMediaView`**：媒体卡片轮播。双缓冲（两张 ImageView 交替淡入淡出），单张时退化为静态圆角图。支持类型标签（海报/图集/视频）和点击分发
- **`BetterNestedScrollView`**：继承 NestedScrollView，解决内部 ViewPager2 横向滑动被拦截的问题

### 5.7 `util/` — 工具类

- **`SearchHistoryHelper`**：基于 SharedPreferences 的搜索历史管理。最多 10 条，自动去重+置顶，支持单条删除和清空

---

## 六、组件间数据传递

```
MovieFragment
  │ Intent(movie_id, movie_name, poster, score, starring, release)
  ├──→ MovieDetailActivity
  │      │ Intent(video_url, movie_id)
  │      └──→ VideoPlayerActivity
  │      │ Intent(photo_urls[])
  │      └──→ PhotoGalleryActivity
  │
  │ Intent(type: hot/coming/expected)
  └──→ MovieListActivity
         │ Intent(movie_id, ...)
         └──→ MovieDetailActivity

MovieFragment
  └── ActivityResultLauncher
       └──→ CityPickerActivity
              └── setResult(city_id, city_name) → MovieFragment 更新

MovieFragment
  └──→ SearchActivity
         │ Intent(movie_id, ...)
         └──→ MovieDetailActivity
```

---

## 七、关键设计模式

| 模式 | 应用场景 |
|------|---------|
| **Holder 单例** | `RetrofitClient` — 线程安全且无同步开销 |
| **hide/show 复用** | `MainActivity` 底部导航切换 — 避免 Fragment 重建 |
| **双缓冲** | `StackedMediaView` 两张 ImageView 交替淡入淡出 |
| **SafeCallback** | `MovieFragment` 内嵌抽象类 — 统一处理 Fragment 销毁后的回调安全 |
| **ActivityResultLauncher** | `MovieFragment` → `CityPickerActivity` — 替代废弃的 startActivityForResult |
| **DisplayMode 枚举** | `MovieAdapter` — 同一适配器支持 3 种布局（HOT / COMING / LIST） |
| **ViewTreeObserver** | `MovieDetailActivity` 剧情展开/收起 — 等待布局完成再截断文本 |
| **SpannableString** | `MovieDetailActivity` 剧情"展开"/"收起" — 可点击的文字链接 |

---

## 八、布局文件索引

| 布局文件 | 对应页面/组件 |
|---------|-------------|
| `activity_main.xml` | 主页面（BottomNavigationView + Fragment 容器） |
| `fragment_movie.xml` | 电影首页（Banner + 分类 + 4 个列表区） |
| `activity_movie_detail.xml` | 电影详情（海报头图 + 评分 + 剧情 + 演员 + 购票栏） |
| `activity_search.xml` | 搜索页（建议 + 历史 + 结果三视图） |
| `activity_city_picker.xml` | 城市选择（搜索框 + 定位按钮 + 字母索引） |
| `activity_video_player.xml` | 视频页（播放器 + 简介/评论 Tab + 推荐列表） |
| `activity_photo_gallery.xml` | 图集浏览（ViewPager2） |
| `activity_movie_list.xml` | "全部 >" 列表页 |
| `item_movie_card.xml` | 电影小竖卡（首页横向列表用） |
| `item_movie_row.xml` | 电影横条卡（"全部 >" 列表用） |
| `item_banner.xml` | Banner 轮播单页 |
| `item_top_rated.xml` | 最受好评榜单条目（排名 + 海报 + 评分 + 购票） |
| `item_category.xml` | 分类入口（图标 + 文字） |
| `item_cast.xml` | 演员卡片（头像 + 名字 + 角色） |
| `item_search_result.xml` | 搜索结果条目 |
| `item_suggest.xml` | 搜索建议条目 |
| `item_city.xml` | 城市列表条目 |
| `item_city_section.xml` | 城市分组标题 |
| `fragment_placeholder.xml` | 占位页面（影院/演出/我的） |

---

## 九、依赖库

| 库 | 用途 |
|----|------|
| `com.squareup.retrofit2:retrofit` | 网络请求框架 |
| `com.squareup.retrofit2:converter-gson` | Retrofit → Gson 转换 |
| `com.squareup.okhttp3:logging-interceptor` | 网络日志（调试用） |
| `com.github.bumptech.glide:glide` | 图片加载 |
| `com.google.android.material:material` | Material Design 组件（Button、Chip、BottomNavigation 等） |
| `androidx.viewpager2:viewpager2` | Banner 轮播、图集浏览 |
| `androidx.recyclerview:recyclerview` | 列表展示 |
| `androidx.constraintlayout:constraintlayout` | 约束布局 |
| `androidx.core:core` | AndroidX 核心库 |