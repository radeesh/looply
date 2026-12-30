package com.radibax.looply.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class NudgeTask(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val frequency: String,
    val hour: Int = 8,
    val minute: Int = 0,
    val dayOfWeek: Int? = null,
    val dayOfMonth: Int? = null,
    val isDone: Boolean = false
)
