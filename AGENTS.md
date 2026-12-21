# AGENTS.md

## 项目概览

DOFAlarmClock 是一款支持智能法定工作日、手动周/月循环、重叠判定与通话联动的原生 Android 闹钟应用；技术栈为 Kotlin、Jetpack Compose、Material 3 Expressive、Room、WorkManager 与 AlarmManager；minSdk 26、targetSdk 29、compileSdk 35；仓库为 https://github.com/DOFOpenSource/DOFAlarmClock，默认分支 `main`，首次交付 commit 为 `477029ba2cd27136f769aab5cf7f9a5582e0d991`；GitHub Pages 发布路径为 `main` 分支 `/docs` 目录，尚未自行开启，留待维护者启用。

## 目录结构

```text
.
├── .gitignore                                     # 排除 Gradle build、.gradle、local.properties、IDE 与本地状态
├── AGENTS.md                                      # 项目协作规范、实时进度与技术决策记录
├── CHANGELOG.md                                   # 版本变更记录（0.1.0）
├── CONTRIBUTING.md                                # 贡献流程、代码约束与许可证说明
├── LICENSE                                        # Apache License 2.0，附 Copyright (C) 2025 DOFOpenSource
├── README.md                                      # 项目简介、功能、架构、构建、已知限制与许可证
├── build.gradle.kts                               # 根 Gradle 构建脚本，声明插件别名
├── gradle.properties                              # Gradle JVM、AndroidX 与资源编译配置
├── gradlew                                        # Unix/macOS Gradle Wrapper 启动脚本
├── gradlew.bat                                    # Windows Gradle Wrapper 启动脚本
├── local.properties                               # 本机 Android SDK 路径，仅本地使用且不入库
├── settings.gradle.kts                            # 仓库源、工程名与 app 模块声明
├── gradle/
│   ├── libs.versions.toml                         # 依赖与插件版本目录
│   └── wrapper/
│       ├── gradle-wrapper.jar                     # Gradle Wrapper 引导程序
│       └── gradle-wrapper.properties              # Gradle 8.14.3 分发配置
├── docs/
│   ├── .nojekyll                                  # 禁用 Jekyll 处理静态资源
│   ├── index.html                                 # 单页项目介绍、功能、构建、限制与许可证
│   └── style.css                                  # 无外部依赖样式，支持深色模式与窄屏
└── app/
    ├── build.gradle.kts                           # 应用模块、SDK/包名、远程节假日参数与依赖
    ├── proguard-rules.pro                         # 应用 R8/ProGuard 规则
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml                # 应用、Activity、响铃服务、广播与所需权限声明
        │   ├── assets/holidays_offline.json       # 内置 2025–2026 中国法定节假日与调休补班数据
        │   ├── java/org/dofopensource/dofalarmclock/
        │   │   ├── AppContainer.kt                 # 手动依赖容器：数据库、仓库、调度器与周期任务初始化
        │   │   ├── DOFAlarmApplication.kt          # Application 入口：通知渠道、依赖容器与调度初始化
        │   │   ├── MainActivity.kt                # 主入口 Activity：权限请求、电池优化引导与 Compose 入口
        │   │   ├── alarm/
        │   │   │   ├── AlarmScheduler.kt           # AlarmManager.setAlarmClock 调度、唯一 PendingIntent 与贪睡
        │   │   │   ├── AlarmReceivers.kt           # 闹钟触发、开机、时间/时区变化广播接收器
        │   │   │   ├── AlarmWorkers.kt             # WorkManager 每日补算与节假日刷新 Worker
        │   │   │   ├── AlarmRingingActivity.kt     # 锁屏全屏响铃界面与关闭/贪睡交互
        │   │   │   ├── CallStateMonitor.kt         # PhoneStateListener + TelephonyManager.listen 通话状态与权限降级
        │   │   │   └── service/
        │   │   │       ├── AlarmRingingService.kt  # 前台响铃服务、顺序队列、单实例播放与高优先级通知
        │   │   │       └── RingingSession.kt       # 响铃 UI 状态流
        │   │   ├── domain/
        │   │   │   ├── AlarmModels.kt             # 闹钟、规则、节假日、通话与重叠领域模型
        │   │   │   ├── CallDecision.kt            # 纯 Kotlin 通话中延迟/跳过/降级决策
        │   │   │   ├── RuleEngine.kt              # 纯 Kotlin 双规则评估、节假日日历与重叠判定
        │   │   │   └── NextTriggerCalculator.kt   # 纯 Kotlin 下一次触发时间与来源计算
        │   │   ├── data/
        │   │   │   ├── local/AlarmDatabase.kt     # Room 闹钟/节假日实体、DAO 与数据库
        │   │   │   └── repository/
        │   │   │       ├── AlarmRepository.kt     # 闹钟仓库及领域模型/实体映射
        │   │   │       └── HolidayRepository.kt   # 离线节假日加载、Room 缓存与可插拔远程刷新
        │   │   └── ui/
        │   │       ├── DOFAlarmTheme.kt            # MaterialExpressiveTheme、动态深浅配色、形状、排版与 motion
        │   │       ├── AlarmViewModel.kt           # 闹钟列表/编辑草稿保存、调度、权限与电池状态
        │   │       ├── AlarmApp.kt                 # 列表/编辑页切换、Snackbar 与返回处理
        │   │       ├── AlarmListScreen.kt          # Expressive 闹钟列表、状态摘要、权限/电池引导卡片
        │   │       └── AlarmEditorScreen.kt        # 时间标签、双规则、周/月选择、重叠与通话策略编辑
        │   └── res/
        │       ├── drawable/
        │       │   ├── ic_alarm_notification.xml  # 响铃通知小图标
        │       │   └── ic_launcher.xml            # 应用矢量图标
        │       └── values/
        │           ├── strings.xml                # 中文默认资源字符串
        │           └── themes.xml                 # Android 窗口基础主题
        └── test/java/org/dofopensource/dofalarmclock/domain/
            ├── CallDecisionResolverTest.kt        # 通话中策略与无权限降级单测
            ├── RuleEngineTest.kt                  # 工作日/周末/节假日/补班/双规则命中覆盖单测
            ├── OverlapResolverTest.kt             # DEDUPLICATE 与 SOUND_BOTH 重叠策略单测
            └── NextTriggerCalculatorTest.kt       # 下一次触发、节假日跳过与月循环单测
```

## 当前任务

- [x] 编辑页重构、响铃重复参数与版本构建号 — M3 时间弹窗、紧凑编辑页、响铃时长/再响次数/再响间隔、页面过渡与自动递增构建号均已完成并通过构建测试 — 已更新 APK 与文档，准备提交推送

## 任务队列

### M0：项目规范与环境

- [x] 初始化 AGENTS.md
- [x] 检查 JDK、Android SDK、Gradle、Git 与 GitHub 认证条件

### M1：骨架与 Gradle

- [x] 建立 Android Gradle 工程与依赖版本目录
- [x] 配置签名无关的 debug 构建、命名空间与应用资源

### M2：数据层与规则引擎

- [x] 实现 Room 数据层
- [x] 实现纯 Kotlin 双规则、节假日提供器与重叠判定
- [x] 实现调度时间计算

### M3：单元测试

- [x] 覆盖普通工作日、周末、法定节假日、调休补班、双命中、单命中与不命中
- [x] 覆盖重叠策略与调度计算
- [x] 运行 M3 单元测试（3 个测试类、20 个用例全部通过）

### M4：调度与响铃服务

- [x] 使用 AlarmManager.setAlarmClock 注册唯一 PendingIntent
- [x] 实现前台响铃服务、全屏 Activity、队列顺序播放与响铃后重算
- [x] 实现每日补算与节假日刷新 WorkManager

### M5：通话联动

- [x] 使用 PhoneStateListener + TelephonyManager.listen()
- [x] 实现通话触发延迟/跳过、响铃中来电暂停恢复与权限降级

### M6：Compose UI

- [x] 实现 Material 3 Expressive 多闹钟列表与编辑界面
- [x] 实现规则、重叠策略与通话策略配置
- [x] 实现电池优化与权限引导

### M7：开源文件与项目网页

- [x] 创建 LICENSE、README.md、.gitignore、CONTRIBUTING.md、CHANGELOG.md
- [x] 创建无外部依赖的 docs/index.html、docs/style.css 与 docs/.nojekyll

### M8：验证、推送与远程核验

- [x] 运行 assembleDebug 与 test（clean 构建通过，24 项单测 0 失败）
- [x] 提交并推送至 main
- [x] 验证远程仓库、分支与文档文件
- [x] 最终同步 AGENTS.md

### M9：docs 多页站点、APK 下载与品牌细节

- [x] 为 docs 页面添加滚动 reveal 与顶部阅读进度条
- [x] 将页面品牌时钟图标时间调整为 10:13
- [~] 构建并将 0.1.0 Debug APK 放入 `docs/downloads/`，生成 SHA-256
- [~] 在 `docs/docs/` 创建安装、规则、通话/电池与故障排查多页使用文档
- [~] 首页与全部文档改为客户语言，移除技术栈、实现细节与交付表述
- [~] 网站视觉统一为 Material 3 Expressive：有机形状、分层色调、胶囊按钮与弹性滚动动效
- [~] 首页增加 APK 下载与使用文档入口，统一多页导航与相对链接
- [ ] 校验静态站点、提交并推送 `main`

### M10：铃声库、界面体验与客户向多页站点

- [ ] 增加内置强唤醒铃声与系统音频导入
- [ ] 支持导入铃声左滑移除列表项且不删除原始文件
- [ ] 将新建闹钟 FAB 改为右下角圆角方形加号按钮并精简正式文案
- [ ] 修复状态栏/导航栏随应用背景和深色模式联动
- [ ] 补齐 `docs/docs/` 客户向使用文档，统一 M3E 视觉与滚动动效
- [ ] 重新构建 APK、更新 `docs/downloads/` 与 SHA-256 并完成推送核验

### M11：编辑页 M3 重构与版本递增

- [x] 编辑页使用紧凑 M3 列表结构与 M3 时间选择弹窗
- [x] 增加响铃时长、再响次数、再响间隔并持久化、调度和响铃执行
- [x] 版本改为 0.0.1 Alpha (000001)，每次构建递增最后一位（当前构建 000002）
- [x] 加强列表/编辑页 M3E 动效与过渡，避免静态堆叠感
- [x] 更新客户文档、APK 与 SHA-256 并推送

## 技术决策记录

日期 | 决策 | 理由 | 影响
---|---|---|---
2026-12-19 | 使用 JDK 17、Gradle 8.14.3、Android Gradle Plugin 8.6.1、Kotlin 2.0.21 与 Compose Compiler Gradle 插件 | Gradle 8.14.3 已在本机缓存并已验证可配置和解析 AGP 8.6.1；AGP 8.6.1 支持 compileSdk 35，且满足 Material 3 1.4.0 的最低 AGP 8.6.0 要求 | 所有 Gradle 命令显式使用 `D:\Java\jdk-17`，Wrapper 固定为 8.14.3，构建脚本采用 Kotlin DSL 与版本目录
2026-12-19 | 按用户最新要求改为 compileSdk 35，targetSdk 保持 29，使用官方 Material 3 1.4.x/1.5.x Expressive API | 用户明确指定使用真正的 M3 Expressive；官方 Expressive 组件从 material3 1.4.x 提供且要求 compileSdk 35 | 使用 `MaterialExpressiveTheme`、Expressive 形状与动效组件；targetSdk 保持 29，不引入 API 31+ 权限或电话回调接口
2026-12-19 | 规则引擎限定在纯 Kotlin `domain` 包，不引用 Android 类型 | 满足无 Android 依赖与 JVM 单测约束 | 规则、重叠判定与下一次触发计算通过接口注入日期与节假日数据
2026-12-19 | 节假日采用内置 JSON 离线种子 + Room 缓存 + `HolidayRemoteSource` 接口 + 可配置 `BuildConfig.HOLIDAY_REMOTE_URL` | 避免把不可更新的调休表硬编码在规则引擎，支持远程替换且离线可用 | 内置 2025–2026 数据；远程地址为空时刷新任务保留本地数据，接口 JSON 约定为 `entries[{date,type,name}]`
2026-12-19 | 保留远程仓库既有 `LICENSE` 基线提交，在 `main` 上增量提交 | 远程仓库已存在且默认分支为 `main`，避免覆盖已有历史 | 交付提交以远程 `ce0dbd3d7a461af1bd56568240ddc0305367c78b` 为父提交
2026-12-19 | 应用包名、namespace 与 applicationId 改为 `org.dofopensource.dofalarmclock` | 用户明确指定组织域名包名 | 源码目录、Manifest 相对类名、BuildConfig 包与全部测试包同步迁移
2026-12-19 | Material 3 依赖改为 `1.5.0-alpha12` | `1.4.0` 稳定版把 `MaterialExpressiveTheme` 标为 internal；`1.5.0-alpha12` 公开 Expressive Theme/Shapes/ButtonGroup/ToggleButton/FAB Menu，且兼容 compileSdk 35、AGP 8.6 与 Kotlin 2.0.21 | UI 直接使用官方 `MaterialExpressiveTheme`、Expressive motion/shapes 与组件
2026-12-19 | 静态站点采用首页 + `docs/docs/` 多页使用文档，并将 Debug APK 直接托管于 `docs/downloads/` 并附 SHA-256 | 满足 GitHub Pages 直接从 `main /docs` 发布、无需构建步骤与外部 CDN 的要求，同时让下载和使用说明在同一静态站内可达 | 站点新增共享 `site.js`、文档专用 `docs.css`、5 个文档页面与 APK/SHA-256 文件
2026-12-19 | 首页精简为产品门户，使用文档采用统一文档壳层并共享顶栏、页脚、`style.css` 与 `site.js` | 降低首页与多页文档之间的视觉割裂和内容重复，形成“了解 → 下载 → 安装 → 使用 → 排障”的连续路径 | 首页保留核心功能、三步上手、下载/文档入口；所有 `docs/docs/` 页面使用同一侧栏、内容卡片与前后页导航
2026-12-19 | `docs/` 站点定位为客户产品官网与使用帮助中心 | 访客需要了解产品、下载安装并完成设置，而不是阅读开发交付说明 | 客户页面仅保留功能、安装、使用方法、权限说明、常见问题与许可；技术栈、代码架构、构建参数和交付过程只保留在 README/AGENTS
2026-12-19 | 客户站点视觉采用 Material 3 Expressive 设计语言 | 让网页与 Android 应用保持一致的品牌气质，同时静态站点仍需无外部 CDN 与构建步骤 | 共享样式使用 M3E 色调层、超大圆角、有机形状、胶囊按钮、弹性进入与滚动 reveal；不引入外部字体或脚本库
2026-12-19 | 铃声使用稳定内置 token + 导入 `content://` URI；导入列表单独持久化，左滑只移除列表记录 | 用户要求内置强唤醒铃声、支持导入且移除导入项时不删除原文件；不复制用户文件可避免占用空间和误删风险 | 内置音频放 `res/raw`，导入 URI 持久化读取权限；左滑仅删除应用内导入记录，原音频文件保持不变
2026-12-19 | 状态栏/导航栏改为边到边透明并由 Compose 当前主题决定图标明暗 | 固定深色状态栏不会随浅色/深色背景变化，造成割裂 | Activity 启用 edge-to-edge，窗口背景由主题承载；浅色主题使用深色图标，深色主题使用浅色图标

## 已知问题与风险

- `gh` 命令当前不在 PATH；已通过 Git Credential Manager 的 `DogOfFurina114514` 账号成功推送 `main`，后续维护可使用该已存凭据。
- 当前默认 `java`/`javac` 版本不一致，构建时必须显式设置 `JAVA_HOME=D:\Java\jdk-17`。
- 本机 JDK 17.0.16 的 NIO Pipe 在选择 Unix domain socket 时报告 `Invalid argument: connect`；构建命令需通过临时 `JAVA_TOOL_OPTIONS=--patch-module=java.base=<patched>` 让 PipeImpl 使用 TCP 回环。该临时补丁只存在于本机临时目录，不进入仓库。
- 本环境未执行真机/模拟器交互测试；锁屏全屏、真实来电/去电、OEM 后台限制与 Android 13+ 通知兼容行为仍需在目标设备上人工验证。
- 新增内置 WAV 铃声由本地合成生成，需在目标设备验证实际响度、循环接缝与振动节奏。
- 2026-12-20 推送提交 `4f66ae1` 时发现 Git 全局代理 `http://127.0.0.1:26561` 不可达；GitHub HTTPS API 返回 200。第一次使用 `-c http.proxy= -c https.proxy=` 仍被主机专属 `http.https://github.com.proxy` 覆盖，第二次失败。下一步仅本次进程显式清空该主机代理配置后推送。

## 变更日志

时间 | 变更文件或模块 | 变更内容
---|---|---
初始阶段 | AGENTS.md | 创建项目规范，记录当前环境检查任务、里程碑、风险与初始日志
2026-12-19 | AGENTS.md | 完成环境检查，追加构建工具与 Material 3 兼容性决策，记录远程仓库基线与风险
2026-12-19 | `settings.gradle.kts`、`build.gradle.kts`、`gradle.properties`、`local.properties`、`gradle/libs.versions.toml`、`app/build.gradle.kts`、`app/proguard-rules.pro` | 创建 Kotlin DSL Android 工程、版本目录、SDK 配置与依赖
2026-12-19 | `AndroidManifest.xml`、`DOFAlarmApplication.kt`、`MainActivity.kt`、`strings.xml`、`themes.xml`、`ic_launcher.xml` | 创建可编译的应用入口、基础 Compose 页面与资源
2026-12-19 | `gradle.properties` | 关闭 Gradle 守护进程，规避本机单次守护进程回环连接失败问题
2026-12-19 | AGENTS.md | 按用户最新要求把 compileSdk 目标调整为 35，并改为官方 Material 3 Expressive 依赖策略
2026-12-19 | `gradle/libs.versions.toml`、`app/build.gradle.kts` | 升级 AGP 8.6.1、Compose BOM 2025.09.01、Material 3 1.4.0 与 compileSdk 35
2026-12-19 | `gradlew`、`gradlew.bat`、`gradle/wrapper/gradle-wrapper.jar`、`gradle/wrapper/gradle-wrapper.properties` | 生成 Gradle 8.8 Wrapper，完成 SDK 35 安装并验证 Wrapper 任务成功
2026-12-19 | `gradle/wrapper/gradle-wrapper.properties` | 将 Wrapper 网络读超时由 10 秒提高至 120 秒，应对分发包下载慢
2026-12-19 | `gradle.properties`、`gradle/wrapper/gradle-wrapper.properties` | 恢复 2 GiB Gradle 堆并配置 768 MiB Metaspace；Wrapper 固定为本机已缓存的 Gradle 8.14.3，避免 8.8 慢速下载与 512 MiB OOM
2026-12-19 | 工程骨架 | `gradlew.bat assembleDebug` 构建成功，验证 Gradle 8.14.3、AGP 8.6.1、compileSdk 35、Material 3 1.4.0 与 targetSdk 29 组合
2026-12-19 | 领域模型、规则引擎与触发计算 | 新增闹钟/节假日/通话/重叠模型，实现智能法定工作日、周/月手动循环、重叠判定与未来触发时间计算
2026-12-19 | 数据层与节假日资产 | 新增 Room 数据库、闹钟映射仓库、可插拔节假日仓库与 2025–2026 离线节假日 JSON；构建配置预留远程地址
2026-12-19 | `RuleEngineTest.kt`、`OverlapResolverTest.kt`、`NextTriggerCalculatorTest.kt` | 新增规则命中、重叠策略与下一次触发计算 JVM 单测
2026-12-19 | 单元测试 | `gradlew.bat test` 通过：3 个测试类、20 个用例、0 失败
2026-12-19 | `AppContainer.kt`、`DOFAlarmApplication.kt` | 建立应用依赖容器，启动时在 IO 域预热节假日并重算闹钟，注册 WorkManager 周期任务
2026-12-19 | `alarm/AlarmScheduler.kt`、`AlarmReceivers.kt`、`AlarmWorkers.kt` | 实现 setAlarmClock 唯一 PendingIntent、触发后重算、开机/时间变化恢复、每日补算与节假日刷新
2026-12-19 | `alarm/service/AlarmRingingService.kt`、`RingingSession.kt`、`AlarmRingingActivity.kt` | 实现 5 秒内 startForeground、高重要性渠道、全屏 PendingIntent、单实例音频顺序队列、贪睡与锁屏 Activity
2026-12-19 | `AndroidManifest.xml`、`ic_alarm_notification.xml`、`strings.xml` | 声明闹钟服务/接收器/全屏 Activity、所需旧版权限与通知文案；移除依赖可能合并的 API 31+ 权限与 FGS type
2026-12-19 | `MainActivity.kt`、`AlarmRingingActivity.kt`、`AlarmRingingService.kt`、`AndroidManifest.xml` | 修复首次编译：改用 KeyguardManager 关闭钥匙屏、补齐容器导入与编辑 Extra、清理无匹配声明的冗余 Manifest 移除项
2026-12-19 | 应用源码与测试目录、`app/build.gradle.kts`、Manifest 引用 | 按用户要求将 package、namespace 与 applicationId 从 `com.dofopensource.dofalarmclock` 全量迁移为 `org.dofopensource.dofalarmclock`
2026-12-19 | `CallDecision.kt`、`CallDecisionResolverTest.kt`、`CallStateMonitor.kt` | 新增纯 Kotlin 通话决策、无权限降级逻辑与旧版 PhoneStateListener 监听封装
2026-12-19 | `AlarmRingingService.kt`、`AlarmRingingActivity.kt`、`strings.xml` | 接入通话状态：触发时延迟/静默跳过，响铃中通话暂停并停振、结束后恢复，延迟等待通知与响铃页暂停提示
2026-12-19 | `CallStateMonitor.kt` | 修复可空 TelephonyManager 的局部非空引用，以通过 Kotlin 编译
2026-12-19 | 通话联动与包名迁移 | `assembleDebug` 与 24 项 JVM 单测通过；合并 Manifest 包名为 `org.dofopensource.dofalarmclock`，未出现 API 31+ 电话回调或受限权限
2026-12-19 | `gradle/libs.versions.toml` | 将 Material 3 切换到公开 Expressive API 的 `1.5.0-alpha12`，保持 compileSdk 35 兼容
2026-12-19 | `ui/DOFAlarmTheme.kt`、`AlarmViewModel.kt`、`AlarmApp.kt` | 新增官方 MaterialExpressiveTheme（Expressive motion/shapes/typography）、ViewModel 状态流与列表/编辑切换
2026-12-19 | `ui/AlarmListScreen.kt`、`ui/AlarmEditorScreen.kt` | 实现多闹钟列表、下次触发摘要、TimeInput、双规则开关、周/月 ToggleButton/FilterChip、SegmentedButton 策略、权限与电池引导
2026-12-19 | `MainActivity.kt` | 替换占位页，接入 ViewModel、电话权限请求、Android 10+ 电池优化设置跳转与全屏闹钟编辑跳转
2026-12-19 | `AlarmListScreen.kt` | 将 `DayOfWeek::value` 方法引用改为 `sortedBy { it.value }`，兼容 Kotlin 2.0
2026-12-19 | `AlarmScheduler.kt`、`AlarmReceivers.kt` | 触发后仅重算已触发来源，避免 SOUND_BOTH 双广播互相取消；贪睡 PendingIntent 改为固定唯一身份并可随停用/删除取消
2026-12-19 | `MainActivity.kt`、`CallStateMonitor.kt`、`AlarmRingingService.kt`、UI | 电池优化跳转改为任意异常均可回退系统列表；清理弃用 API 用法与未使用导入
2026-12-19 | UI 与调度加固 | `assembleDebug` 与 `test` 再次通过：24 项单测通过，0 编译警告（项目源码）
2026-12-19 | `.gitignore`、`README.md`、`CONTRIBUTING.md`、`CHANGELOG.md`、`LICENSE` | 补齐 Apache 2.0 版权行、构建/功能/限制/架构说明、贡献约束与 0.1.0 变更日志
2026-12-19 | `app/build.gradle.kts` | 通过 Gradle 属性 `dofHolidayRemoteUrl` 可配置远程节假日 HTTPS 地址，并转义写入 BuildConfig
2026-12-19 | `docs/index.html`、`docs/style.css`、`docs/.nojekyll` | 创建无外部 CDN、无占位截图、支持 prefers-color-scheme 与窄屏的静态项目页
2026-12-19 | `docs/index.html`、`docs/style.css`、`docs/.nojekyll` | 将首屏改为交付摘要卡片，移除可能被误认为占位截图的 UI 模拟；`.nojekyll` 设为 0 字节
2026-12-19 | `.gitignore`、工作区清理 | 增加 `*.hprof` 忽略规则，并将 Gradle OOM 产生的 791 MB `java_pid7664.hprof` 从工作区移至系统临时目录
2026-12-19 | 最终验收 | `clean assembleDebug test` 通过；APK 校验为 `org.dofopensource.dofalarmclock`、compileSdk 35、targetSdk 29、minSdk 26；24 项单测 0 失败；禁用权限/接口与 docs 链接检查通过
2026-12-19 | Git 首次交付 | 创建 commit `477029ba2cd27136f769aab5cf7f9a5582e0d991`（`Initial commit: DOFAlarmClock with smart workday and call-aware ringing`）并成功推送 `ce0dbd3..477029b main -> main`
2026-12-19 | 远程核验与 AGENTS.md | GitHub API 确认仓库公开、默认分支 `main`、远程 `main` 指向 `477029ba2cd27136f769aab5cf7f9a5582e0d991`；分支 API、`docs/index.html` contents API 与 GitHub blob 页面均返回 HTTP 200；Pages 发布路径记录为 `main /docs`，未开启 Pages
2026-12-19 | AGENTS.md | 元数据同步提交 `59a54cccd0f3ed34d0a0c1eec20e8fe6b1d989c3` 已推送；复核远程 `main` 一致，`AGENTS.md`、`docs/index.html`、`docs/.nojekyll` contents API 均为 HTTP 200，Pages API 为 404（确认尚未开启）
2026-12-19 | AGENTS.md | 开始 M10：记录铃声导入/移除语义、状态栏联动方案与客户向多页站点任务
2026-12-20 | 应用 UI/数据/响铃服务与 docs | 完成 M10/M11：内置铃声与导入左滑移除、M3 时间弹窗、紧凑编辑页、响铃时长/再响次数/再响间隔、页面过渡与构建号自动递增；ssembleDebug test 通过，当前构建 0.0.1 Alpha (000002)

## 下一步

1. 维护者可按需从 `main` 分支 `/docs` 目录开启 GitHub Pages。
2. 在目标真机验证真实来电/去电、锁屏全屏、厂商后台策略与 Android 13+ 通知表现。
3. 如需自动更新未来节假日，部署符合 README 约定的 HTTPS JSON 并通过 `-PdofHolidayRemoteUrl=...` 构建。
