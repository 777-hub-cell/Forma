package com.pat.forma.record

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FormaDao {

    // --- Lesson completion -------------------------------------------------

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markLessonComplete(entity: LessonCompletionEntity)

    @Query("SELECT lessonId FROM lesson_completion")
    fun completedLessonIds(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM lesson_completion WHERE lessonId = :lessonId)")
    suspend fun isLessonComplete(lessonId: String): Boolean

    // --- Sessions ------------------------------------------------------------
    // IN_PROGRESS sessions may be updated; SUBMITTED/GRADED rows should only ever
    // be updated to move status forward (e.g. SUBMITTED -> GRADED) or set resultJson.

    @Insert
    suspend fun insertSession(session: SessionEntity)

    @Update
    suspend fun updateSession(session: SessionEntity)

    @Query("SELECT * FROM session WHERE id = :sessionId")
    suspend fun getSession(sessionId: String): SessionEntity?

    @Query("SELECT * FROM session WHERE subjectId = :subjectId AND kind = :kind ORDER BY startedAt DESC")
    fun sessionsFor(subjectId: String, kind: SessionKind): Flow<List<SessionEntity>>

    @Query(
        "SELECT * FROM session WHERE kind = :kind AND scopeType = :scopeType AND scopeId = :scopeId " +
            "AND status = 'GRADED' ORDER BY submittedAt DESC LIMIT 1"
    )
    suspend fun latestGradedResult(kind: SessionKind, scopeType: ScopeType, scopeId: String): SessionEntity?

    @Query("DELETE FROM session WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("SELECT * FROM session WHERE kind = 'PRACTICE' AND status = 'IN_PROGRESS' ORDER BY startedAt DESC")
    suspend fun practiceInProgress(): List<SessionEntity>

    @Query("SELECT * FROM session WHERE status = 'IN_PROGRESS' AND kind = :kind LIMIT 1")
    suspend fun inProgressSession(kind: SessionKind): SessionEntity?

    // --- Items ---------------------------------------------------------------

    @Insert
    suspend fun insertItem(item: ItemEntity): Long

    @Update
    suspend fun updateItem(item: ItemEntity)

    @Query("SELECT * FROM item WHERE sessionId = :sessionId ORDER BY position ASC")
    suspend fun itemsFor(sessionId: String): List<ItemEntity>

    @Query("SELECT * FROM item WHERE sessionId = :sessionId AND position = :position LIMIT 1")
    suspend fun item(sessionId: String, position: Int): ItemEntity?

    /**
     * Practice questions the learner got wrong in this subject and has not since answered correctly,
     * newest first, one per question. Used by "Revisit incorrect answers".
     */
    @Query(
        "SELECT item.* FROM item JOIN session ON session.id = item.sessionId " +
            "WHERE session.kind = 'PRACTICE' AND session.subjectId = :subjectId " +
            "AND item.responseJson IS NOT NULL AND item.marks = 0 " +
            "AND NOT EXISTS (SELECT 1 FROM item i2 WHERE i2.questionId = item.questionId AND i2.marks > 0) " +
            "GROUP BY item.questionId ORDER BY item.id DESC LIMIT :limit"
    )
    suspend fun missedPracticeItems(subjectId: String, limit: Int): List<ItemEntity>

    /** All graded items touching a given objective — the raw evidence mastery is built from. */
    @Query(
        "SELECT item.* FROM item " +
            "JOIN session ON session.id = item.sessionId " +
            "WHERE session.status = 'GRADED' AND item.objectiveIdsJson LIKE '%' || :objectiveId || '%'"
    )
    suspend fun gradedItemsForObjective(objectiveId: String): List<ItemEntity>

    // --- Attachments -----------------------------------------------------------

    @Insert
    suspend fun insertAttachment(attachment: AttachmentEntity): Long

    @Query("SELECT * FROM attachment WHERE itemId = :itemId")
    suspend fun attachmentsFor(itemId: Long): List<AttachmentEntity>

    @Query("SELECT filePath FROM attachment")
    suspend fun allAttachmentPaths(): List<String>

    // --- Mastery cache (rebuildable) -------------------------------------------

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMastery(entity: MasteryCacheEntity)

    @Query("SELECT * FROM mastery_cache WHERE objectiveId = :objectiveId")
    suspend fun mastery(objectiveId: String): MasteryCacheEntity?

    @Query("SELECT * FROM mastery_cache")
    fun allMastery(): Flow<List<MasteryCacheEntity>>

    @Query("DELETE FROM mastery_cache")
    suspend fun clearMasteryCache()
}
