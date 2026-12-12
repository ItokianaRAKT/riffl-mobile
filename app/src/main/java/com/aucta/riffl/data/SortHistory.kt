package com.aucta.riffl.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** A sorted file: enough to put it back where it was. One row per decision, in order. */
@Entity(tableName = "moves")
data class Move(
    /** The chosen music folder. */
    val root: String,
    /** The file, now inside `riffl/<decision>/`. */
    val document: String,
    val sortedFolder: String,
    /** The folder it came from. */
    val parent: String,
    val name: String,
    /** The track's folder relative to [root] before the move. */
    val folder: String,
    val decision: Decision,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)

/**
 * The sorting history of each folder, kept across launches so a decision can be undone after the
 * app restarts (the backend kept it in memory only). The files themselves stay the truth: a
 * session is rebuilt by scanning what is left outside `riffl/`.
 */
@Dao
interface SortHistory {
    @Insert
    suspend fun record(move: Move)

    @Query("SELECT * FROM moves WHERE root = :root ORDER BY id DESC LIMIT 1")
    suspend fun last(root: String): Move?

    @Delete
    suspend fun forget(move: Move)

    @Query("SELECT COUNT(*) FROM moves WHERE root = :root")
    fun count(root: String): Flow<Int>
}

@Database(entities = [Move::class], version = 1, exportSchema = false)
abstract class RifflDatabase : RoomDatabase() {
    abstract fun history(): SortHistory

    companion object {
        fun open(context: Context): RifflDatabase =
            Room.databaseBuilder(context, RifflDatabase::class.java, "riffl.db").build()
    }
}
