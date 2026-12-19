package org.dofopensource.dofalarmclock.data.repository

import android.content.Context
import org.dofopensource.dofalarmclock.BuildConfig
import org.dofopensource.dofalarmclock.data.local.HolidayDao
import org.dofopensource.dofalarmclock.data.local.HolidayEntity
import org.dofopensource.dofalarmclock.domain.HolidayCalendar
import org.dofopensource.dofalarmclock.domain.HolidayDayInfo
import org.dofopensource.dofalarmclock.domain.HolidayDayType
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

sealed interface HolidayRefreshResult {
    data class Updated(val count: Int) : HolidayRefreshResult

    data class KeptLocal(val count: Int, val reason: String) : HolidayRefreshResult
}

interface HolidayOfflineSource {
    suspend fun load(): List<HolidayDayInfo>
}

interface HolidayRemoteSource {
    val isConfigured: Boolean
    suspend fun fetch(): List<HolidayDayInfo>
}

class AssetHolidayOfflineSource(
    context: Context,
) : HolidayOfflineSource {
    private val appContext = context.applicationContext

    override suspend fun load(): List<HolidayDayInfo> = withContext(Dispatchers.IO) {
        appContext.assets.open(OFFLINE_DATA_ASSET)
            .bufferedReader(Charsets.UTF_8)
            .use { reader -> HolidayJsonParser.parse(reader.readText()) }
    }

    private companion object {
        const val OFFLINE_DATA_ASSET = "holidays_offline.json"
    }
}

class HttpHolidayRemoteSource(
    private val endpoint: String = BuildConfig.HOLIDAY_REMOTE_URL,
) : HolidayRemoteSource {
    override val isConfigured: Boolean
        get() = endpoint.isNotBlank()

    override suspend fun fetch(): List<HolidayDayInfo> = withContext(Dispatchers.IO) {
        check(isConfigured) { "Remote holiday endpoint is not configured" }
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "DOFAlarmClock/${BuildConfig.VERSION_NAME}")
            val status = connection.responseCode
            if (status !in 200..299) {
                error("Remote holiday endpoint returned HTTP $status")
            }
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                HolidayJsonParser.parse(reader.readText())
            }
        } finally {
            connection.disconnect()
        }
    }
}

object HolidayJsonParser {
    fun parse(rawJson: String): List<HolidayDayInfo> {
        val root = JSONObject(rawJson)
        val entries = root.optJSONArray("entries") ?: return emptyList()
        return buildList {
            for (index in 0 until entries.length()) {
                val item = entries.getJSONObject(index)
                val date = runCatching { LocalDate.parse(item.getString("date")) }.getOrNull()
                    ?: continue
                val type = runCatching {
                    HolidayDayType.valueOf(item.getString("type"))
                }.getOrNull() ?: continue
                add(
                    HolidayDayInfo(
                        date = date,
                        type = type,
                        name = item.optString("name", type.name),
                    ),
                )
            }
        }
    }
}

class HolidayRepository(
    private val holidayDao: HolidayDao,
    private val offlineSource: HolidayOfflineSource,
    private val remoteSource: HolidayRemoteSource,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    suspend fun ensureSeeded(): List<HolidayDayInfo> {
        val cached = holidayDao.getAll()
        if (cached.isNotEmpty()) {
            return cached.mapNotNull(::toDomain)
        }

        val offline = offlineSource.load()
        if (offline.isNotEmpty()) {
            holidayDao.insertAll(offline.map { toEntity(it, SOURCE_OFFLINE) })
        }
        return offline
    }

    suspend fun calendar(): HolidayCalendar {
        return HolidayCalendar(ensureSeeded())
    }

    suspend fun refresh(): HolidayRefreshResult {
        if (!remoteSource.isConfigured) {
            val local = ensureSeeded()
            return HolidayRefreshResult.KeptLocal(
                count = local.size,
                reason = "未配置远程节假日地址",
            )
        }

        return runCatching { remoteSource.fetch() }.fold(
            onSuccess = { remote ->
                if (remote.isEmpty()) {
                    val local = ensureSeeded()
                    HolidayRefreshResult.KeptLocal(local.size, "远程数据为空")
                } else {
                    holidayDao.clear()
                    holidayDao.insertAll(remote.map { toEntity(it, SOURCE_REMOTE) })
                    HolidayRefreshResult.Updated(remote.size)
                }
            },
            onFailure = { error ->
                val local = ensureSeeded()
                HolidayRefreshResult.KeptLocal(
                    count = local.size,
                    reason = error.message ?: error.javaClass.simpleName,
                )
            },
        )
    }

    private fun toEntity(day: HolidayDayInfo, source: String): HolidayEntity {
        return HolidayEntity(
            date = day.date.toString(),
            type = day.type.name,
            name = day.name,
            source = source,
            updatedAt = nowMillis(),
        )
    }

    private fun toDomain(entity: HolidayEntity): HolidayDayInfo? {
        val date = runCatching { LocalDate.parse(entity.date) }.getOrNull() ?: return null
        val type = runCatching { HolidayDayType.valueOf(entity.type) }.getOrNull() ?: return null
        return HolidayDayInfo(date, type, entity.name)
    }

    private companion object {
        const val SOURCE_OFFLINE = "offline"
        const val SOURCE_REMOTE = "remote"
    }
}
