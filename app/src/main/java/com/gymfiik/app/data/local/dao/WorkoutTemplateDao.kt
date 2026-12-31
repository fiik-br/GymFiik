package com.gymfiik.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.gymfiik.app.data.local.entities.WorkoutTemplateEntity
import com.gymfiik.app.data.local.entities.WorkoutTemplateExerciseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutTemplateDao {
    @Query("SELECT * FROM workout_templates WHERE active = 1 ORDER BY sortOrder, name")
    fun observeActiveTemplates(): Flow<List<WorkoutTemplateEntity>>

    @Query("SELECT * FROM workout_templates WHERE active = 1 ORDER BY sortOrder, name")
    suspend fun getActiveTemplates(): List<WorkoutTemplateEntity>

    /**
     * All templates, including archived ones. Added in Task 5: the
     * "arquivar/reativar ficha" flow needs to list archived templates
     * before it can reactivate them.
     */
    @Query("SELECT * FROM workout_templates ORDER BY sortOrder, name")
    fun observeAllTemplates(): Flow<List<WorkoutTemplateEntity>>

    /**
     * Added in Task 5: archive/reactivate and edit flows read the row
     * first (to flip [WorkoutTemplateEntity.active] with a full-row
     * `@Update` without losing fields), so a suspend get-by-id is the
     * missing read primitive.
     */
    @Query("SELECT * FROM workout_templates WHERE id = :id")
    suspend fun getTemplateById(id: Long): WorkoutTemplateEntity?

    @Query("SELECT id FROM workout_templates WHERE active = 1")
    suspend fun getActiveTemplateIds(): List<Long>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM workout_templates")
    suspend fun getMaxSortOrder(): Int

    @Query("UPDATE workout_templates SET sortOrder = :sortOrder WHERE id = :id AND active = 1")
    suspend fun updateTemplateSortOrder(id: Long, sortOrder: Int)

    @Query("SELECT * FROM workout_template_exercises WHERE templateId = :templateId ORDER BY orderIndex")
    suspend fun getTemplateExercises(templateId: Long): List<WorkoutTemplateExerciseEntity>

    /**
     * Added in Task 7 (Task 4 review follow-up): read primitive for a
     * single exercise line, so a targeted edit can check ownership
     * without loading the whole ficha.
     */
    @Query("SELECT * FROM workout_template_exercises WHERE id = :id")
    suspend fun getTemplateExerciseById(id: Long): WorkoutTemplateExerciseEntity?

    @Insert
    suspend fun insertTemplate(template: WorkoutTemplateEntity): Long

    /** Updates a template; also used to archive/reactivate it (active flag). */
    @Update
    suspend fun updateTemplate(template: WorkoutTemplateEntity)

    @Delete
    suspend fun deleteTemplate(template: WorkoutTemplateEntity)

    @Insert
    suspend fun insertTemplateExercise(templateExercise: WorkoutTemplateExerciseEntity): Long

    /**
     * Targeted in-place update of one exercise line (Task 4 review
     * follow-up): editing targets/notes of a line no longer needs
     * delete+reinsert, and reordering can rewrite `orderIndex` rows
     * in place too. Recorded sessions keep their own copies, so this
     * never rewrites history.
     */
    @Update
    suspend fun updateTemplateExercise(templateExercise: WorkoutTemplateExerciseEntity)

    /** Removes one exercise line from a template; recorded sessions are untouched. */
    @Delete
    suspend fun deleteTemplateExercise(templateExercise: WorkoutTemplateExerciseEntity)

    // Backup export/restore: full-table reads and wipes.

    @Query("SELECT * FROM workout_templates ORDER BY id")
    suspend fun getAllTemplates(): List<WorkoutTemplateEntity>

    @Query("SELECT * FROM workout_template_exercises ORDER BY id")
    suspend fun getAllTemplateExercises(): List<WorkoutTemplateExerciseEntity>

    @Query("DELETE FROM workout_templates")
    suspend fun deleteAllTemplates()

    @Query("DELETE FROM workout_template_exercises")
    suspend fun deleteAllTemplateExercises()
}
