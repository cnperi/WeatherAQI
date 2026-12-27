# WeatherAQI MVP 规格

个人自用的 Android 空气质量 App，数据来自 [WAQI / AQICN 官方 API](https://aqicn.org/json-api/doc/)，用于替代已不兼容新系统的旧版 aqicn APK。只复刻功能与交互，不使用原 App 的商标、图标与素材。

## 1. 技术栈

| 项 | 选择 |
| --- | --- |
| 语言 / UI | Kotlin + Jetpack Compose（Material 3） |
| 桌面小组件 | Jetpack Glance（appwidget） |
| 后台刷新 | WorkManager `PeriodicWorkRequest`（间隔 60 分钟，系统下限 15 分钟） |
| 网络 / 解析 | Retrofit + OkHttp + kotlinx.serialization（宽松解析） |
| 本地存储 | DataStore（收藏站点列表、最近一次结果缓存） |
| 依赖注入 | 不引入框架，手动构造（单模块 `app`） |
| SDK | `minSdk 26`；`compileSdk 36` / `targetSdk 36`（AGP `8.13.2`，Kotlin `2.2.21`，Compose BOM `2026.05.01`） |
| 构建 | Gradle `8.13` Wrapper + 版本目录 `gradle/libs.versions.toml`，JDK 17 |

## 2. 核心页面（MVP）

1. **首页**：当前站点 AQI 数值 + 等级文字 + 等级颜色；主要污染物（`dominentpol`）；各分项（PM2.5 / PM10 / O3 / NO2 / SO2 / CO）；温湿度等气象值（有则显示）；未来几日 PM2.5 / PM10 / O3 / UVI 预报；数据更新时间；数据来源署名（`attributions`）。下拉刷新。
2. **城市搜索**：关键字搜索站点，结果显示名称与当前 AQI，可点进查看或加入收藏。
3. **收藏列表**：已收藏站点及其 AQI，可删除、切换为首页站点。默认首页站点为「当前位置（按 IP）」。
4. **桌面小组件**：显示所选站点（默认首页站点）名称、AQI、等级颜色和更新时间；点击打开 App；由 WorkManager 定时刷新。

不在 MVP 范围（后续版本）：GPS 定位与权限、通知提醒、地图、多种小组件尺寸、深色主题细调。

## 3. API 契约

- Base URL：`https://api.waqi.info`；所有请求带查询参数 `token`。
- 统一响应：`{"status": "ok" | "error", "data": ...}`。`status=error` 时 `data` 为字符串（如 `Invalid key`、`Unknown station`、`Over quota`），须映射为用户可读错误，不得崩溃。

| 用途 | 请求 | 关键返回字段 |
| --- | --- | --- |
| 当前位置（按 IP） | `GET /feed/here/` | 见下方 feed 结构 |
| 指定站点 | `GET /feed/@{idx}/` | 同上 |
| 按经纬度 | `GET /feed/geo:{lat};{lng}/` | 同上（MVP 预留，暂不使用） |
| 搜索 | `GET /search/?keyword={kw}` | `data[]`: `uid`、`aqi`、`station.name`、`station.geo`、`time.stime` |

feed `data` 结构（只取需要的字段，其余忽略）：

- `aqi`：整数，**也可能是字符串 `"-"`**（无数据）→ 解析为可空。
- `idx`：站点 ID；`city.name`、`city.geo[lat,lng]`、`city.url`。
- `dominentpol`：主要污染物（官方拼写即为 `dominentpol`）。
- `iaqi.{pm25,pm10,o3,no2,so2,co,t,h,p,w}.v`：分项指数（污染物为 US EPA 分项 AQI，不是浓度）及气象值；各键都可能缺失。
- `time.s`、`time.tz`、`time.iso`：观测时间。
- `forecast.daily.{pm25,pm10,o3,uvi}[]`：`day`、`avg`、`min`、`max`；整体可能缺失。
- `attributions[]`：`name`、`url`，界面必须展示。

## 4. AQI 等级映射（US EPA 标准，与 aqicn 一致）

| AQI | 等级 | 颜色 |
| --- | --- | --- |
| 0–50 | 优 | `#009966` |
| 51–100 | 良 | `#FFDE33` |
| 101–150 | 轻度污染（对敏感人群不健康） | `#FF9933` |
| 151–200 | 中度污染（不健康） | `#CC0033` |
| 201–300 | 重度污染（非常不健康） | `#660099` |
| > 300 | 严重污染（危险） | `#7E0023` |
| 无数据 | — | 灰色 |

## 5. Token 与配额

- Token 可通过 App 内「设置 → WAQI API Token」在运行时配置，或放在本地 `local.properties`（已被 `.gitignore` 排除）：`WAQI_TOKEN=<你的 token>`，构建时注入 `BuildConfig.WAQI_TOKEN`；缺失时仍可编译，App 提示用户前往设置页填写。
- 严禁把 Token 写进源码、文档、提交记录、日志或截图。公开发布的 Release APK 使用 `-PWAQI_TOKEN=` 构建（零内置 Token）。
- 遵守 WAQI 服务条款：非商业使用、展示数据来源；刷新频率克制（前台手动刷新 + 后台 60 分钟）。
- 单元测试只用 `app/src/test/resources/` 中的脱敏 JSON 样例，不访问网络、不消耗配额。

## 6. 验收标准

| 里程碑 | 验收证据 |
| --- | --- |
| M2 空壳 App | `./gradlew assembleDebug` 成功并在真机正常打开 |
| M3 数据层 | `./gradlew test` 全部通过，覆盖正常 feed、`aqi="-"`、缺失 `forecast` / `iaqi` 字段、`status=error`、搜索结果解析、等级边界值（0/50/51/100/101/…/300/301） |
| M4 页面 | 真机：首页、搜索/收藏、设置三页可用；断网 / Token 错误时显示错误提示不崩溃；`logcat` 无 `FATAL EXCEPTION` |
| M5 小组件 | 真机：添加小组件后显示正确；刷新时间随后台任务更新（等待 ≥ 1 个周期或用 `adb shell cmd jobscheduler run` 强制触发） |

每项结论须注明状态：已写代码（未验证）/ 已编译 / 已单测 / 已真机验证。
