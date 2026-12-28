package com.chesssolver.app.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_games")
data class SavedGameEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val pgn: String,
    val savedAt: Long
)

@Dao
interface SavedGameDao {
    @Query("SELECT * FROM saved_games ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<SavedGameEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SavedGameEntity): Long

    @Query("DELETE FROM saved_games WHERE id = :id")
    suspend fun delete(id: Long)
}

@Database(
    entities = [SavedGameEntity::class],
    version = 1,
    exportSchema = true
)
abstract class ChessSolverDatabase : RoomDatabase() {
    abstract fun savedGameDao(): SavedGameDao
}
