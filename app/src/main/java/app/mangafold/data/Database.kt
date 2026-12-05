package app.mangafold.data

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

/** One download / library-sync run (history shown in the Activity tab). */
@Entity(tableName = "jobs")
data class JobRecord(
    @PrimaryKey val id: String,
    val title: String,
    val url: String?,
    val type: String,
    val status: String,
    val startedAt: Long,
    val finishedAt: Long? = null,
    val totalChapters: Int = 0,
    val doneChapters: Int = 0,
    val message: String = "",
)

/** A finished file produced by a job: index for the in-app reader and "open externally". */
@Entity(tableName = "files")
data class FileRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jobId: String,
    val seriesTitle: String,
    val fileName: String,
    /** cbz, cbr, epub, pdf or "raw". */
    val format: String,
    /** Absolute path of the in-app copy (reader / FileProvider); null when not kept. */
    val localPath: String?,
    /** content:// Uri of the exported copy in the user's folder or Downloads; null if export failed. */
    val externalUri: String?,
    val sizeBytes: Long,
    val createdAt: Long,
)

@Entity(tableName = "reading_progress")
data class ReadingProgress(
    @PrimaryKey val fileKey: String,
    val page: Int,
    val pageCount: Int,
    val updatedAt: Long,
)

@Entity(tableName = "followed_series")
data class FollowedSeries(
    @PrimaryKey val url: String,
    val title: String,
    val language: String? = null,
    val format: String? = null,
    val addedAt: Long,
    val lastSyncAt: Long? = null,
)

@Dao
interface JobDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(job: JobRecord)
    @Query("SELECT * FROM jobs ORDER BY startedAt DESC LIMIT 200") fun observe(): Flow<List<JobRecord>>
    @Query("DELETE FROM jobs") suspend fun clear()
    @Query("UPDATE jobs SET status = 'FAILED', message = 'interrupted', finishedAt = :now WHERE status IN ('QUEUED','RUNNING','EXPORTING')")
    suspend fun failStale(now: Long)
}

@Dao
interface FileDao {
    @Insert suspend fun insert(f: FileRecord): Long
    @Query("SELECT * FROM files ORDER BY createdAt DESC") fun observeAll(): Flow<List<FileRecord>>
    @Query("SELECT * FROM files WHERE jobId = :jobId ORDER BY id") fun observeForJob(jobId: String): Flow<List<FileRecord>>
    @Query("DELETE FROM files WHERE id = :id") suspend fun delete(id: Long)
}

@Dao
interface ProgressDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(p: ReadingProgress)
    @Query("SELECT * FROM reading_progress WHERE fileKey = :key") suspend fun get(key: String): ReadingProgress?
    @Query("SELECT * FROM reading_progress") fun observeAll(): Flow<List<ReadingProgress>>
}

@Dao
interface SeriesDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(s: FollowedSeries)
    @Query("SELECT * FROM followed_series ORDER BY title COLLATE NOCASE") fun observe(): Flow<List<FollowedSeries>>
    @Query("SELECT * FROM followed_series ORDER BY title COLLATE NOCASE") suspend fun all(): List<FollowedSeries>
    @Query("DELETE FROM followed_series WHERE url = :url") suspend fun delete(url: String)
    @Query("UPDATE followed_series SET lastSyncAt = :t") suspend fun touchAll(t: Long)
}

@Database(
    entities = [JobRecord::class, FileRecord::class, ReadingProgress::class, FollowedSeries::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun jobs(): JobDao
    abstract fun files(): FileDao
    abstract fun progress(): ProgressDao
    abstract fun series(): SeriesDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "mangafold.db").build()
    }
}
