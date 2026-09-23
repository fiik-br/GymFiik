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
    @Query("SELECT * FROM workout_templates WHERE active = 1 ORDER BY name")
    fun observeActiveTemplates(): Flow<List<WorkoutTemplateEntity>>

    /**
     * All templates, including archived ones. Added in Task 5: the
     * "arquivar/reativar ficha" flow needs to list archived templates
     * before it can reactivate them.
     */
    @Query("SELECT * FROM workout_templates ORDER BY name")
    fun observeAllTemplates(): Flow<List<WorkoutTemplateEntity>>

    /**
     * Added in Task 5: archive/reactivate and edit flows read the row
     * first (to flip [WorkoutTemplateEntity.active] with a full-row
     * `@Update` without losing fields), so a suspend get-by-id is the
     * missing read primitive.
     */
    @Query("SELECT * FROM workout_templates WHERE id = :id")
    suspend fun getTemplateById(id: Long): WorkoutTemplateEntity?

    @Query("SELECT * FROM workout_template_exercises WHERE templateId = :templateId ORDER BY orderIndex")
    suspend fun getTemplateExercises(templateId: Long): List<WorkoutTemplateExerciseEntity>

    @Insert
    suspend fun insertTemplate(template: WorkoutTemplateEntity): Long

    /** Updates a template; also used to archive/reactivate it (active flag). */
    @Update
    suspend fun updateTemplate(template: WorkoutTemplateEntity)

    @Insert
    suspend fun insertTemplateExercise(templateExercise: WorkoutTemplateExerciseEntity): Long

    /** Removes one exercise line from a template; recorded sessions are untouched. */
    @Delete
    suspend fun deleteTemplateExercise(templateExercise: WorkoutTemplateExerciseEntity)
}
