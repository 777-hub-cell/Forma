package com.pat.forma.record

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters

/**
 * The academic record is append-only for anything that has been submitted or graded.
 * An IN_PROGRESS session may still be updated as the student works, but once it moves
 * to SUBMITTED or GRADED, its rows are frozen. A retake always creates a new session
 * row — it never overwrites a previous attempt.
 *
 * Five things are tracked and never merged into one score: lesson completion,
 * practice history, chapter assessment results, mastery, and exam results.
 */

enum class SessionKind { PRACTICE, CHAPTER_ASSESSMENT, STAGE_EXAM }

enum class SessionStatus { IN_PROGRESS, SUBMITTED, GRADED }

enum class ScopeType { EVERYTHING, STAGE, CHAPTER, LESSON, WEAK_AREAS }

enum class GradedBy { AUTO, SELF, AI }

enum class AttachmentKind { WORKING_PHOTO, DRAWING }

@Entity(tableName = "lesson_completion")
data class LessonCompletionEntity(
    @PrimaryKey val lessonId: String,
    val completedAt: Long
)

@Entity(
    tableName = "session",
    indices = [Index("subjectId"), Index("kind"), Index("status")]
)
data class SessionEntity(
    @PrimaryKey val id: String,
    val kind: SessionKind,
    val subjectId: String,
    val scopeType: ScopeType,
    /** Stage/chapter/lesson ID the scope refers to; null for EVERYTHING or WEAK_AREAS. */
    val scopeId: String?,
    val startedAt: Long,
    /** Absolute deadline for timed sessions (stage exams). Null for untimed sessions. */
    val deadlineAt: Long? = null,
    val submittedAt: Long? = null,
    val status: SessionStatus = SessionStatus.IN_PROGRESS,
    /** JSON blob: difficulty, time limit, blueprint ID, etc. — whatever configured this session. */
    val configJson: String,
    /**
     * JSON blob, set only once grading is complete: score, maxScore, passMark, passed,
     * and for chapter assessments what it covered (e.g. "covers 1 of 6 planned lessons").
     */
    val resultJson: String? = null
)

@Entity(
    tableName = "item",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId"), Index("questionId")]
)
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val position: Int,
    val questionId: String,
    /** The question bank version at attempt time — the bank can change later without rewriting history. */
    val questionVersion: Int,
    /** Seed used to fill the question's {placeholders}, so the exact wording can be reconstructed. */
    val seed: Long,
    /** JSON array of objective IDs this item counts as evidence for. */
    val objectiveIdsJson: String,
    /** The rendered question, expected answer, marks and rubric exactly as shown at attempt time. */
    val snapshotJson: String,
    /** The student's response — selected option, numeric value, written text, or null if unanswered. */
    val responseJson: String? = null,
    val marks: Int? = null,
    val maxMarks: Int,
    val gradedBy: GradedBy? = null,
    val hintsUsed: Int = 0,
    val timeSpentSeconds: Int = 0
)

@Entity(
    tableName = "attachment",
    foreignKeys = [
        ForeignKey(
            entity = ItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("itemId")]
)
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: Long,
    /** App-private storage path. Must be included in backups alongside the database — see BackupManifest. */
    val filePath: String,
    val kind: AttachmentKind
)

/**
 * Rebuildable from [ItemEntity] rows. Safe to drop and recompute at any time —
 * it is a cache, not a record.
 */
@Entity(tableName = "mastery_cache")
data class MasteryCacheEntity(
    @PrimaryKey val objectiveId: String,
    /** 0f..1f. Null-equivalent "not enough evidence" is represented by evidenceCount being low;
     *  callers should check evidenceCount before trusting level. */
    val level: Float,
    val evidenceCount: Int,
    val updatedAt: Long
)

class RecordConverters {
    @TypeConverter
    fun sessionKindFrom(value: String) = SessionKind.valueOf(value)
    @TypeConverter
    fun sessionKindTo(value: SessionKind) = value.name

    @TypeConverter
    fun sessionStatusFrom(value: String) = SessionStatus.valueOf(value)
    @TypeConverter
    fun sessionStatusTo(value: SessionStatus) = value.name

    @TypeConverter
    fun scopeTypeFrom(value: String) = ScopeType.valueOf(value)
    @TypeConverter
    fun scopeTypeTo(value: ScopeType) = value.name

    @TypeConverter
    fun gradedByFrom(value: String?): GradedBy? = value?.let { GradedBy.valueOf(it) }
    @TypeConverter
    fun gradedByTo(value: GradedBy?): String? = value?.name

    @TypeConverter
    fun attachmentKindFrom(value: String) = AttachmentKind.valueOf(value)
    @TypeConverter
    fun attachmentKindTo(value: AttachmentKind) = value.name
}
