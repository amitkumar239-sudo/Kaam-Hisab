package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance_records ORDER BY dateIso ASC")
    fun observeAll(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance_records ORDER BY dateIso ASC")
    suspend fun getAllOnce(): List<AttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: AttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<AttendanceEntity>)

    @Query("DELETE FROM attendance_records WHERE dateIso = :dateIso")
    suspend fun deleteByDate(dateIso: String)

    @Query("DELETE FROM attendance_records WHERE dateIso IN (:dates)")
    suspend fun deleteByDates(dates: List<String>)

    @Query("DELETE FROM attendance_records")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(records: List<AttendanceEntity>) {
        deleteAll()
        upsertAll(records)
    }
}

@Dao
interface MoneyEntryDao {
    @Query("SELECT * FROM money_entries ORDER BY dateIso DESC, createdAt DESC")
    fun observeAll(): Flow<List<MoneyEntryEntity>>

    @Query("SELECT * FROM money_entries ORDER BY dateIso ASC, createdAt ASC")
    suspend fun getAllOnce(): List<MoneyEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: MoneyEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<MoneyEntryEntity>)

    @Update
    suspend fun update(entry: MoneyEntryEntity)

    @Query("DELETE FROM money_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM money_entries")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(entries: List<MoneyEntryEntity>) {
        deleteAll()
        insertAll(entries)
    }
}

@Database(
    entities = [AttendanceEntity::class, MoneyEntryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun attendanceDao(): AttendanceDao
    abstract fun moneyEntryDao(): MoneyEntryDao
}
