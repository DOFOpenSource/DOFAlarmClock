package org.dofopensource.dofalarmclock.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val label: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean,
    val smartWorkdayEnabled: Boolean,
    val manualCycleEnabled: Boolean,
    val manualMode: String,
    val weekDaysMask: Int,
    val monthDaysCsv: String,
    val overlapPolicy: String,
    val callPolicy: String,
    val vibrate: Boolean,
    val soundUri: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour, minute, id")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms ORDER BY hour, minute, id")
    suspend fun getAll(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alarm: AlarmEntity): Long

    @Delete
    suspend fun delete(alarm: AlarmEntity)

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE alarms SET enabled = :enabled, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean, updatedAt: Long)
}

@Entity(tableName = "holiday_days")
data class HolidayEntity(
    @PrimaryKey
    val date: String,
    val type: String,
    val name: String,
    val source: String,
    val updatedAt: Long,
)

@Dao
interface HolidayDao {
    @Query("SELECT * FROM holiday_days ORDER BY date")
    suspend fun getAll(): List<HolidayEntity>

    @Query("SELECT COUNT(*) FROM holiday_days")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(days: List<HolidayEntity>)

    @Query("DELETE FROM holiday_days")
    suspend fun clear()
}

@Database(
    entities = [AlarmEntity::class, HolidayEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AlarmDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao

    abstract fun holidayDao(): HolidayDao

    companion object {
        @Volatile
        private var instance: AlarmDatabase? = null

        fun getInstance(context: Context): AlarmDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AlarmDatabase::class.java,
                    "dof_alarm_clock.db",
                ).build().also { instance = it }
            }
        }
    }
}
