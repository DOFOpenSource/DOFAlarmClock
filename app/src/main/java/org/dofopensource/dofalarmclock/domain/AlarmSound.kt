package org.dofopensource.dofalarmclock.domain

data class AlarmSoundOption(
    val id: String,
    val title: String,
    val description: String,
)

object AlarmSounds {
    const val DEFAULT_ID = "sunrise_beacon"
    const val SYSTEM_DEFAULT_ID = "system_default"
    const val IMPORTED_PREFIX = "imported:"

    val builtIn: List<AlarmSoundOption> = listOf(
        AlarmSoundOption(
            id = DEFAULT_ID,
            title = "晨光强唤醒",
            description = "清晰上行三音，适合日常起床",
        ),
        AlarmSoundOption(
            id = "clear_bell",
            title = "清脆铃声",
            description = "明亮铃音，辨识度高",
        ),
        AlarmSoundOption(
            id = "deep_pulse",
            title = "低频脉冲",
            description = "沉稳低频节拍，穿透力强",
        ),
        AlarmSoundOption(
            id = "urgent_tri_tone",
            title = "紧急三连音",
            description = "高频连续提示，适合重要提醒",
        ),
    )

    fun titleFor(token: String?): String {
        return when {
            token == null || token.isBlank() || token == SYSTEM_DEFAULT_ID -> "系统默认闹钟"
            token.startsWith(IMPORTED_PREFIX) -> "导入铃声"
            else -> builtIn.firstOrNull { it.id == token }?.title ?: "系统默认闹钟"
        }
    }
}