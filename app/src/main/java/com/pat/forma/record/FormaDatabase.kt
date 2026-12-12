package com.pat.forma.record

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        LessonCompletionEntity::class,
        SessionEntity::class,
        ItemEntity::class,
        AttachmentEntity::class,
        MasteryCacheEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(RecordConverters::class)
abstract class FormaDatabase : RoomDatabase() {
    abstract fun dao(): FormaDao

    companion object {
        @Volatile private var instance: FormaDatabase? = null

        fun get(context: Context): FormaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FormaDatabase::class.java,
                    "forma.db"
                ).build().also { instance = it }
            }
    }
}

/**
 * A manual export must package three things together: the database, every attachment
 * file the database references, and a manifest. Restoring the database alone leaves
 * attachment paths pointing at files that no longer exist.
 *
 * The API key vault (Keystore-backed) is deliberately excluded from both the manual
 * export and from Android's automatic backup rules — it must never leave the device
 * in a backup.
 */
object BackupManifest {

    data class Manifest(
        val createdAt: Long,
        val databaseFile: String,
        val attachmentFiles: List<String>,
        val appVersion: String
    )

    /** Call with [FormaDao.allAttachmentPaths] to know exactly which files an export must include. */
    fun build(attachmentPaths: List<String>, appVersion: String): Manifest = Manifest(
        createdAt = System.currentTimeMillis(),
        databaseFile = "forma.db",
        attachmentFiles = attachmentPaths,
        appVersion = appVersion
    )
}
