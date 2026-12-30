package com.radibax.looply.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks")
    fun getAllTasks(): Flow<List<NudgeTask>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: NudgeTask): Long

    @Update
    suspend fun updateTask(task: NudgeTask)

    @Delete
    suspend fun deleteTask(task: NudgeTask)

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Int): NudgeTask?

    @Query("SELECT * FROM tasks WHERE name = :name LIMIT 1")
    suspend fun getTaskByName(name: String): NudgeTask?

    @Query("UPDATE tasks SET isDone = :isDone WHERE id = :id")
    suspend fun updateTaskStatusById(id: Int, isDone: Boolean)

    @Query("UPDATE tasks SET isDone = :isDone WHERE name = :name")
    suspend fun updateTaskStatus(name: String, isDone: Boolean)
}
