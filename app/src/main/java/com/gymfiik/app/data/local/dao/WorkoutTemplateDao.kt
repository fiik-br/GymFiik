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
