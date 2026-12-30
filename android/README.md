# Vocap Android

把 [vocap](https://github.com/huangjunsen0406/vocap) 桌面版（Electron + Vue 3 的悬浮胶囊背单词）**移植为安卓 App**：
Kotlin + Jetpack Compose 原生工程，**界面按「不背单词」安卓版逐屏复刻**（首页 / 学习卡 / 选义 / 拼写 / 复习 / 词库 / 仪表盘 / 随身听 / 我的），
可直接在 Android Studio 打开或在 GitHub Actions 上编译出 APK。

> 非官方项目，与「不背单词」及其运营方无任何关联。界面为布局与交互风格的复刻，未使用对方的商标、Logo、字体或图片素材；
> 词库来自 qwerty-learner 开源词表，英文释义来自 ECDICT，例句来自 Tatoeba（CC BY 2.0 FR）与 dictionaryapi.dev，
> 记忆算法使用 MIT 许可的 FSRS-5 默认参数（从 vocap 桌面版 `src/shared/fsrs.ts` 移植）。

## 界面

| 页面 | 说明 |
| --- | --- |
| 首页 | 全屏风景背景 + 签到卡片（可签到、显示连续天数）+ 词书大标题 + **Learn / Review** 磨砂卡片（带待学 / 待复习数字）+ 4 项底部导航 |
| 学习（Learn） | 每组最多 10 个新词：**词卡**（单词、英美音标、发音、例句大图卡、中文释义 + 英文释义）→ **4 选 1 选释义** → **拼写**（自定义字母键盘、首字母给定、错键标红）→ 本组完成 |
| 复习（Review） | 到期词回忆卡：单词 → 显示答案（例句 + 释义）→ 不认识 / 模糊 / 认识 三档自评（FSRS-5 调度，不认识本轮重新排队） |
| 词库 | 10 本开源词书：分类筛选、封面、进度条、已学/总数，点击确认后切换（首次使用时从 assets 导入 SQLite） |
| 仪表盘 | 正在学习的词书 + 进度、今日/累计学习数据、28 天打卡日历 |
| 随身听 | 转动唱片、基础模式 / 进阶模式 / 听写模式、上一首 / 播放暂停 / 下一首，使用系统 TTS 朗读单词、释义与例句 |
| 我的 | 用户卡片、每日新词目标、发音口音（美音 / 英音）、自动发音开关、关于 |

## 功能

- **FSRS-5 间隔重复**：新词全对 → Good（约 3 天后再复习），有错 → Hard（当天进入复习队列）；复习三档评分与 vocap 桌面版完全一致。
- **每日新词目标**：10 / 20 / 30 / 50 可选，首页 Learn 数字 = min(今日剩余配额, 未学新词数)。
- **签到与统计**：每日签到、连续签到天数、28 天日历、今日/累计学习词数与时长。
- **完全离线**：词书与例句打包在 `assets/`，不申请任何网络权限；数据存本机 SQLite（`vocap.db`）。
- **系统 TTS**：无需第三方语音 SDK，支持美音 / 英音切换与中文释义朗读。

## 编译 APK

要求：**JDK 17**、**Android SDK**（Platform 35、Build-Tools 35.0.0）、**Gradle 8.11.1**。

> 说明：仓库不提交二进制与大体积资源（`assets/dicts/*.json` 词书、`res/drawable/*.jpg` 背景图、`gradle-wrapper.jar`），
> GitHub Actions 会在构建前自动下载资源包并按原路径解压到 `android/`（见 `.github/workflows/android.yml` 的 `Restore bundled assets` 步骤）。
> 本地编译前同样先执行这一步即可：

```bash
cd android
curl -L -o /tmp/vocap_assets.zip "https://aka.doubaocdn.com/s/UQip7X0ube"
unzip -o -q /tmp/vocap_assets.zip -d .
```

### 命令行

```bash
cd android

# Debug APK
gradle assembleDebug
# -> app/build/outputs/apk/debug/app-debug.apk

# Release APK（已用 debug 签名，方便直接安装）
gradle assembleRelease
# -> app/build/outputs/apk/release/app-release.apk
```

如果没有 `local.properties`，先设置 `ANDROID_HOME` 环境变量（或新建 `local.properties` 写入 `sdk.dir=/path/to/Android/Sdk`）。

### Android Studio

用 Android Studio（Ladybug 或更新）直接打开 `android/` 目录，等待 Gradle Sync 后点击 Run 即可（需先执行上面的资源包解压步骤）。

### GitHub Actions（推荐）

仓库带 `.github/workflows/android.yml`：推送 `android/` 变更（或手动触发 workflow_dispatch）后，
GitHub Actions 会自动用 JDK 17 + Android SDK 35 编译 **Debug APK**，产物两处可拿：

- Actions 运行页面的 **Artifacts**：`vocap-android-debug-apk`
- Releases 页面（tag `android-latest`）的 `app-debug.apk` 附件

## 工程结构

```
android/
├── app/src/main/
│   ├── assets/
│   │   ├── catalog.json          # 10 本词书目录（名称/分类/颜色/词数）
│   │   └── dicts/<id>.json       # 词条（w 单词 / us,uk 音标 / t 释义 / d 英文释义 / e 例句）
│   ├── res/drawable/             # 首页与例句卡背景图、启动图标
│   └── java/com/vocap/android/
│       ├── data/
│       │   ├── Fsrs.kt           # FSRS-5（移植自 vocap src/shared/fsrs.ts）
│       │   ├── Db.kt             # SQLiteOpenHelper（words / progress / daily_stats）
│       │   ├── Repository.kt     # 词书懒加载、学习会话、评分、统计、签到
│       │   ├── Prefs.kt          # 当前词书 / 每日目标 / 口音 / 自动发音
│       │   └── Models.kt
│       ├── ui/
│       │   ├── AppRoot.kt        # 导航 + 底部导航栏
│       │   ├── HomeScreen.kt     # 首页
│       │   ├── StudyScreen.kt    # Learn（词卡→选义→拼写）与 Review
│       │   ├── LibraryScreen.kt  # 词库
│       │   ├── DashboardScreen.kt# 仪表盘
│       │   ├── ListeningScreen.kt# 随身听
│       │   ├── MineScreen.kt     # 我的
│       │   └── components/Widgets.kt
│       ├── util/                 # TTS 封装、日期工具
│       └── MainActivity.kt
└── build.gradle.kts / settings.gradle.kts / gradle.properties
```

## 数据来源

| 数据 | 来源 | 许可 / 说明 |
| --- | --- | --- |
| 词书（10 本：CET-4/6、考研、雅思、托福、GRE、高考、中考、BEC、IT 词汇） | [RealKai42/qwerty-learner](https://github.com/RealKai42/qwerty-learner) 公开词表 | 社区开源词表，MIT |
| 英文释义 | [ECDICT](https://github.com/skywind3000/ECDICT) | MIT |
| 双语例句 | [Tatoeba](https://tatoeba.org) | CC BY 2.0 FR（已按词条挑选，最多 2 条） |
| 英文例句 | [dictionaryapi.dev](https://dictionaryapi.dev) | 免费词典 API |
| 间隔重复算法 | [open-spaced-repetition FSRS-5](https://github.com/open-spaced-repetition) | MIT，19 个默认权重 |

桌面版原有的以下能力未移植到安卓端：AI 精讲 / 串词短文（BYOK）、Edge-TTS 自定义音色、Anki `.apkg` 导入、WebDAV 同步、PDF 默写纸、快捷键自定义。
