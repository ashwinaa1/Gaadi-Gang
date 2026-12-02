package com.example.data.offline

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

object OfflineActionTypes {
    const val CREATE_RIDE = "CREATE_RIDE"
    const val UPDATE_TRACKING = "UPDATE_TRACKING"
    const val TOPUP_WALLET = "TOPUP_WALLET"
    const val SUBMIT_RATING = "SUBMIT_RATING"
    const val BOOK_SEAT = "BOOK_SEAT"
}

@Entity(tableName = "pending_sync_actions")
data class PendingSyncAction(
    @PrimaryKey val actionId: String,
    val userId: String,
    val actionType: String,
    val summary: String,
    val payloadJson: String,
    val createdAtMillis: Long,
    val retryCount: Int = 0,
    val lastError: String? = null,
)

@Dao
interface OfflineSyncDao {
    @Query("SELECT * FROM pending_sync_actions WHERE userId = :userId ORDER BY createdAtMillis ASC")
    fun observePendingActions(userId: String): Flow<List<PendingSyncAction>>

    @Query("SELECT * FROM pending_sync_actions WHERE userId = :userId ORDER BY createdAtMillis ASC")
    suspend fun getPendingActionsOnce(userId: String): List<PendingSyncAction>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(action: PendingSyncAction)

    @Query("DELETE FROM pending_sync_actions WHERE actionId = :actionId")
    suspend fun remove(actionId: String)

    @Query("UPDATE pending_sync_actions SET retryCount = retryCount + 1, lastError = :error WHERE actionId = :actionId")
    suspend fun recordFailure(actionId: String, error: String)
}

@Database(entities = [PendingSyncAction::class], version = 1, exportSchema = false)
abstract class OfflineSyncDatabase : RoomDatabase() {
    abstract fun offlineSyncDao(): OfflineSyncDao

    companion object {
        @Volatile
        private var instance: OfflineSyncDatabase? = null

        fun getInstance(context: Context): OfflineSyncDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    OfflineSyncDatabase::class.java,
                    "corppool_offline_sync.db"
                ).build().also { instance = it }
            }
        }
    }
}
