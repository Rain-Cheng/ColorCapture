package com.colortell.app.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "palettes")
data class PaletteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** JSON 数组字符串，如 ["#FF8A5C","#06D6A0"] */
    val colorsJson: String,
    val createdAt: Long,
)

@Dao
interface PaletteDao {
    @Query("SELECT * FROM palettes ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<PaletteEntity>>

    @Insert
    suspend fun insert(palette: PaletteEntity): Long

    @Query("UPDATE palettes SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM palettes WHERE id = :id")
    suspend fun delete(id: Long)
}

// MVP 阶段单表无 schema 变更；未来若加字段需先升 version 并写 Migration（或启用 fallbackToDestructiveMigration）
@Database(entities = [PaletteEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun paletteDao(): PaletteDao

    companion object {
        @Volatile private var instance: AppDatabase? = null
        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext, AppDatabase::class.java, "colortell.db"
                ).build().also { instance = it }
            }
    }
}
