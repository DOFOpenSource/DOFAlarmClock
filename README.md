# DOFAlarmClock

DOFAlarmClock 是一款原生 Android 闹钟应用，支持智能法定工作日、手动周/月循环、重叠策略与通话联动。应用使用 Kotlin、Jetpack Compose、Material 3 Expressive、Room、WorkManager 与 AlarmManager 构建，包名为 `org.dofopensource.dofalarmclock`。

仓库地址：<https://github.com/DOFOpenSource/DOFAlarmClock>

## 功能

- 多闹钟：每个闹钟独立保存时间、标签、启用状态、规则、重叠策略、通话策略与振动开关。
- 智能法定工作日：区分普通工作日、周末、法定节假日与调休补班日。
- 手动循环：支持每周指定星期几，或每月指定日期。
- 双规则并行：同一闹钟可同时启用智能法定工作日与手动循环。
- 重叠策略：
  - `DEDUPLICATE`：任意一条命中即响一次，两条同时命中只生成一次响铃。
  - `SOUND_BOTH`：两条同时命中时不合并，按来源分别触发。
- 通话联动：
  - 触发时正在通话，可配置“延迟到通话结束后响”或“静默跳过”。
  - 响铃中来电/去电时暂停音频与振动，通话结束后恢复。
  - 拒绝 `READ_PHONE_STATE` 权限时降级为不感知通话，闹钟照常响。
- 精确调度：使用 `AlarmManager.setAlarmClock()`，每个闹钟与触发来源使用唯一 `requestCode + data` 的 PendingIntent。
- 前台响铃：5 秒内调用 `startForeground()`，通知渠道为 `IMPORTANCE_HIGH`，通过全屏 PendingIntent 展示锁屏响铃 Activity。
- 顺序响铃：多个闹钟或 `SOUND_BOTH` 来源同时到达时，使用单一播放器按队列依次响铃，不混音；每个触发最长响铃 60 秒。
- 响铃操作：支持关闭当前、关闭全部与稍后 5 分钟提醒。
- Material 3 Expressive：使用官方 `MaterialExpressiveTheme`、Expressive motion、`MaterialShapes`、`ToggleButton`、`LoadingIndicator` 与 Material 3 Compose 组件。
- 维护任务：WorkManager 每日重算闹钟并尝试刷新节假日数据；开机、系统时间或时区变化后重新注册调度。
- Android 10+ 电池优化引导：提供加入白名单的入口，不阻断创建与使用闹钟。

## 架构

```text
app/src/main/java/org/dofopensource/dofalarmclock/
├── data/       # Room 实体/DAO、闹钟仓库、离线/远程节假日仓库
├── domain/     # 纯 Kotlin 规则引擎、重叠判定、通话决策、下一次触发计算
├── alarm/      # AlarmManager 调度、前台响铃服务、通话监听、广播与 Worker
└── ui/         # Material 3 Expressive Compose 列表/编辑页与 ViewModel
```

`domain` 不依赖 Android API，可直接在 JVM 上单元测试。节假日数据由内置离线 JSON 作为种子写入 Room，并通过 `HolidayRemoteSource` 接口预留远程刷新。

## 构建

### 环境要求

- JDK 17
- Android SDK Platform 35（`compileSdk = 35`）
- `minSdk = 26`
- `targetSdk = 29`
- 可用的 Android SDK Build-Tools

在 `local.properties` 中配置 SDK 路径，例如：

```properties
sdk.dir=D\:\\Android\\Sdk
```

Windows PowerShell：

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
.\gradlew.bat assembleDebug
.\gradlew.bat test
```

macOS / Linux：

```bash
export JAVA_HOME=/path/to/jdk-17
./gradlew assembleDebug
./gradlew test
```

Debug APK 输出位置：

```text
app/build/outputs/apk/debug/app-debug.apk
```

安装到已连接的设备或模拟器：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 节假日远程刷新接口

默认 `HOLIDAY_REMOTE_URL` 为空，应用只使用内置离线数据。构建时可通过 Gradle 属性配置 HTTPS JSON 地址：

```bash
./gradlew assembleDebug -PdofHolidayRemoteUrl=https://example.com/holidays.json
```

远程响应约定：

```json
{
  "version": 2027,
  "entries": [
    {
      "date": "2027-01-01",
      "type": "STATUTORY_HOLIDAY",
      "name": "元旦"
    },
    {
      "date": "2027-01-04",
      "type": "MAKEUP_WORKDAY",
      "name": "调休上班"
    }
  ]
}
```

`type` 可取值：`WORKDAY`、`WEEKEND`、`STATUTORY_HOLIDAY`、`MAKEUP_WORKDAY`。网络请求在 IO 线程执行；远程不可用或未配置时保留本地缓存。

## 已知限制

- 仓库内置离线节假日数据覆盖 2025–2026 年；未在离线数据或远程结果中的年份按普通周一至周五工作日、周六周日周末处理，不会推断未来调休安排。
- 默认未配置在线节假日服务地址；需要自行部署符合上述格式的 HTTPS JSON 数据源并在构建时传入 `-PdofHolidayRemoteUrl=...`。
- 当前仅使用系统默认闹钟铃声，未实现按闹钟选择本地音频文件的选择器。
- 通话联动只识别通话状态，不读取或记录来电号码。
- 项目按约束不声明 `USE_EXACT_ALARM`、`SCHEDULE_EXACT_ALARM` 等 API 31+ 权限，也不使用 `TelephonyCallback`。若个别 OEM 仍限制 `setAlarmClock()`，调度层会降级到 `setAndAllowWhileIdle()`；此时精确性取决于系统策略。
- 项目按约束不声明 `POST_NOTIFICATIONS`；在 Android 13 及以上设备上，全屏与通知展示受系统对 `targetSdk 29` 兼容行为及用户通知设置影响。
- Material 3 使用 `1.5.0-alpha12`：这是同时满足 `compileSdk 35`、AGP 8.6 与公开 Expressive API 的兼容版本，属于预发布依赖。
- 未配置 release 签名；当前交付验证范围为 debug 构建与 JVM 单元测试，建议在目标真机上额外验证厂商后台限制、锁屏与通话场景。

## 测试

```bash
./gradlew test
```

JVM 单测覆盖：

- 普通工作日、周末、法定节假日、调休补班日；
- 双规则都命中、仅一条命中、都不命中；
- `DEDUPLICATE` 与 `SOUND_BOTH` 重叠策略；
- 下一次触发计算、节假日跳过、月循环；
- 通话中延迟/跳过策略与电话权限拒绝降级。

## 许可证

本项目使用 Apache License 2.0，版权声明为 `Copyright (C) 2025 DOFOpenSource`。详见 [LICENSE](LICENSE)。
