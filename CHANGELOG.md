# Changelog

本项目的重要变更记录在此文件中。

## [0.0.1 Alpha (000001)]

- 增加内置强唤醒铃声、系统音频导入和左滑移除导入记录（不删除原文件）。
- 编辑页改为 M3 时间选择弹窗，新增响铃时长、再响次数、再响间隔。
- 增加 M3E 页面过渡、FAB 缩放显隐与状态栏背景联动。
- 客户向多页使用文档与 APK 下载页。

## [0.1.0] - 2026-12-19

### Added

- 多闹钟 Room 数据层与独立配置编辑界面。
- 纯 Kotlin 规则引擎：智能法定工作日、每周/每月手动循环与重叠来源判定。
- `DEDUPLICATE` 与 `SOUND_BOTH` 重叠策略。
- `AlarmManager.setAlarmClock()` 精确调度、唯一 PendingIntent、每日 WorkManager 重算与开机恢复。
- 前台响铃服务、高重要性通知渠道、全屏锁屏响铃 Activity、顺序响铃队列与 5 分钟贪睡。
- 通话联动：`PhoneStateListener` 状态监听、通话中延迟/跳过、响铃中暂停/恢复与权限拒绝降级。
- Material 3 Expressive Compose UI、深色/浅色配色、权限引导与 Android 10+ 电池优化引导。
- 可插拔节假日仓库：2025–2026 离线 JSON 种子、Room 缓存与可选远程 HTTPS 刷新。
- 规则、重叠、下一次触发和通话决策的 24 项 JVM 单元测试。
- 开源文档与无外部 CDN 的 `docs/` 静态项目页。
