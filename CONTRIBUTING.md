# 贡献指南

感谢参与 DOFAlarmClock。提交 Issue 或 Pull Request 前，请先确认变更符合项目约束。

## 开发流程

1. 从 `main` 创建功能分支。
2. 保持变更聚焦，并在提交前运行：

   ```bash
   ./gradlew assembleDebug
   ./gradlew test
   ```

3. 在 Pull Request 中说明行为变化、测试方式、权限/Manifest 影响以及已知风险。
4. 同步更新 `AGENTS.md`、`README.md` 与 `CHANGELOG.md` 中受影响的内容。

## 代码约束

- 使用 Kotlin、Jetpack Compose 与 Material 3 Expressive。
- `minSdk = 26`、`targetSdk = 29`、`compileSdk = 35`。
- `domain` 层必须保持纯 Kotlin，不引用 Android API，并补充对应 JVM 单测。
- 电话监听仅使用 `PhoneStateListener` + `TelephonyManager.listen()`，禁止改用 `TelephonyCallback`。
- 不声明 `USE_EXACT_ALARM`、`SCHEDULE_EXACT_ALARM`，不使用 `foregroundServiceType`。
- 精确调度使用 `AlarmManager.setAlarmClock()`；响铃使用前台服务，并在启动后 5 秒内调用 `startForeground()`。
- 每个闹钟/来源的 PendingIntent 必须保持唯一，禁止在主线程执行数据库或网络操作。
- 多闹钟同时触发必须顺序播放，禁止混音。
- 节假日数据必须通过可插拔数据源提供，不要把不可更新的调休表硬编码进规则引擎。

## 提交信息

建议使用清晰的祈使句，例如：

- `Add monthly cycle editor validation`
- `Fix call pause state after activity recreation`
- `Update bundled 2027 statutory holiday data`

## 许可证

提交贡献即表示你同意以 Apache License 2.0 授权该贡献，版权归属项目 `DOFOpenSource`。
