# WeatherAQI

[![Android CI](https://github.com/cnperi/WeatherAQI/actions/workflows/ci.yml/badge.svg)](https://github.com/cnperi/WeatherAQI/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Android Min SDK](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84.svg)](app/build.gradle.kts)

一款轻量、无广告、注重视觉细节的开源 Android 空气质量与实况气象应用（Release APK 约 **3.3 MB**），基于 **Kotlin + Jetpack Compose + Glance + WorkManager** 构建，数据来自 [WAQI / AQICN](https://waqi.info/) 与 [Open-Meteo](https://open-meteo.com/)，并内置基于 [Natural Earth](https://www.naturalearthdata.com/) 的完全离线全球矢量地图。

> A lightweight (~3.3 MB), ad-free open-source Android Air Quality & Weather app built with Kotlin, Jetpack Compose, Glance Widgets, WorkManager, and a 100% offline Natural Earth 1:10m vector map.

---

## 界面预览 / Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/home.jpg" width="250" alt="Home Screen" /><br /><sub><b>首页 · 240° 污染物弧环与实时气象</b></sub></td>
    <td align="center"><img src="docs/screenshots/map.jpg" width="250" alt="Offline Vector Map" /><br /><sub><b>收藏 · 1:10m 离线矢量地图与 AQI 气泡</b></sub></td>
    <td align="center"><img src="docs/screenshots/settings.jpg" width="250" alt="Settings & Widgets" /><br /><sub><b>设置 · 桌面小组件与个性化样式</b></sub></td>
  </tr>
</table>

---

## 核心特性 / Features

- **实时空气质量与双评价标准**：支持 **US EPA（美标）** 与 **中国 HJ 633-2012（国标）** 一键切换，实时展示 6 项主要污染物（PM2.5、PM10、O₃、NO₂、SO₂、CO）的 240° 精工弧形进度环、语义细线图标与主要污染物高亮边框。
- **未来几日趋势图表**：原生 Compose 绘制柱状图 / 折线图，保留「昨天 + 今天 + 未来几日」的 PM2.5 / PM10 / O₃ / UVI 预报。
- **精准室外气象（Open-Meteo）**：按监测站经纬度自动补充精准室外温度、湿度、气压、8 方位风向/风速与 WMO 天气实况，支持公制（`°C · m/s · hPa`）与英制（`°F · mph · inHg`）即时换算。
- **完全离线全球矢量地图**：内置 **Natural Earth 1:10m（Public Domain）** 精简陆地海岸线、大型湖泊、主要水系与 3,100+ 中英双语分级城市锚点；零网络依赖、零被墙风险，支持双指捏合缩放至 **5 km** 比例尺与深/浅双主题原生配色。
- **1×1 与 3×2 桌面小组件（Jetpack Glance）**：支持「天气实况蒙版（自动适配壁纸 Material You 色调 + 三档蒙版浓度）」、「浅/深主题卡片」、「经典彩色实底」三种风格，可自定义大小圆角与数字字重，配合 WorkManager 按 15 分钟 – 6 小时自动刷新。
- **优雅双主题与双语**：提供浅色清透与深邃夜空玻璃双主题（支持跟随系统）、中/英文界面切换与监测站名智能中英提取，以及 Android 13+ 单色主题应用图标。

---

## 快速使用 / Quick Start

1. 前往 [Releases](https://github.com/cnperi/WeatherAQI/releases) 下载最新签名版 APK（如 `WeatherAQI-v0.2.0-release.apk`）并安装（要求 Android 8.0 / API 26 及以上）。
   > 公开版 APK **不内置任何个人 API Token**，安装后需填入你自己的免费 Token。
2. 前往 WAQI 官方平台免费申请个人 Token（约 1 分钟完成）：
   👉 <https://aqicn.org/data-platform/token/>
3. 打开 **WeatherAQI → 设置 → WAQI API Token**，粘贴你的 Token 并点击保存，返回首页即可获取实时数据。

---

## 从源码构建 / Build from Source

环境要求：**JDK 17**、**Android SDK 36**（Gradle Wrapper 8.13 已内置）。

```bash
git clone https://github.com/cnperi/WeatherAQI.git
cd WeatherAQI
cp local.properties.example local.properties
# 在 local.properties 中配置本机 Android SDK 路径（sdk.dir）；
# WAQI_TOKEN 可留空并在安装后通过 App「设置」页填写，或仅用于个人本地打包。

# 运行纯 JVM 单元测试（不访问外网，无需 Token）
./gradlew test --console=plain

# 构建 Debug APK
./gradlew assembleDebug

# 构建不含内置 Token 的精简 Release APK（已开启 R8 代码与资源压缩）
./gradlew assembleRelease -PWAQI_TOKEN=
```

如需正式签名 Release APK，可参考 [local.properties.example](local.properties.example) 配置本地 `RELEASE_STORE_*` 参数（`local.properties` 与 `*.jks` 已被 `.gitignore` 忽略，请勿提交到版本库）。

---

## 开源许可与数据源条款声明 / License & Data Attributions

### 1. 源代码许可证（MIT）
本项目的**源代码**采用 [MIT License](LICENSE) 开源（Copyright © 2026 Peri）。

> **重要边界声明**：MIT 许可**仅适用于本项目源代码本身，不涵盖第三方数据接口与外部服务**。任何基于本项目的二次分发或商业使用，须自行遵守各数据源服务条款或替换为自有数据源。

### 2. 数据与地理信息来源
- **空气质量数据**：[The World Air Quality Index Project (WAQI / AQICN)](https://waqi.info/) 及各监测站对应的官方环保监测机构（应用内会动态展示当前站点所属机构署名）。免费 API 面向个人非商业用途，请遵守 [WAQI 服务条款](https://aqicn.org/api/)，不得转售或批量缓存再分发。
- **实时室外气象**：[Open-Meteo Weather API](https://open-meteo.com/)，数据采用 [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) 许可。其免费公共接口仅限非商业用途；商业用途请购买官方商业计划或自建服务端。
- **离线矢量地图底图**：[Natural Earth](https://www.naturalearthdata.com/)（1:10m 陆地、湖泊、水系与城市数据），属于 **Public Domain（公有领域）**。

---

## 技术栈 / Tech Stack

- **UI**：Kotlin 2.2 · Jetpack Compose (Material 3) · 原生 Canvas 图表与离线矢量地图
- **桌面小组件 & 后台**：Jetpack Glance · WorkManager · DataStore Preferences
- **网络与序列化**：Retrofit 2 · OkHttp 4 · kotlinx.serialization
- **架构设计说明**：详见 [docs/mvp.md](docs/mvp.md)
