package com.androidvirtualmaster.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface VirtualDeviceDao {
    @Query("SELECT * FROM virtual_devices ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<VirtualDevice>>

    @Query("SELECT * FROM virtual_devices WHERE id = :id")
    suspend fun getById(id: Long): VirtualDevice?

    @Insert
    suspend fun insert(device: VirtualDevice): Long

    @Update
    suspend fun update(device: VirtualDevice)

    @Delete
    suspend fun delete(device: VirtualDevice)
}

@Database(entities = [VirtualDevice::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class VmDatabase : RoomDatabase() {
    abstract fun virtualDeviceDao(): VirtualDeviceDao

    companion object {
        @Volatile private var INSTANCE: VmDatabase? = null

        fun getInstance(context: Context): VmDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VmDatabase::class.java,
                    "android_virtual_master.db"
                ).build().also { INSTANCE = it }
            }
    }
}

class Converters {
    @TypeConverter
    fun fromAccelMode(mode: AccelMode): String = mode.name

    @TypeConverter
    fun toAccelMode(value: String): AccelMode =
        runCatching { AccelMode.valueOf(value) }.getOrDefault(AccelMode.UNKNOWN)
}
