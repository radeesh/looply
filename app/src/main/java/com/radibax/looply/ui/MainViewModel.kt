package com.radibax.looply.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.radibax.looply.data.LooplyDatabase
import com.radibax.looply.data.NudgeTask
import com.radibax.looply.receiver.ReminderHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val database = LooplyDatabase.getDatabase(application)
    private val taskDao = database.taskDao()

    val tasks: Flow<List<NudgeTask>> = taskDao.getAllTasks()

    fun addTask(name: String, frequency: String, hour: Int, minute: Int, dayOfWeek: Int?, dayOfMonth: Int?) {
        viewModelScope.launch {
            val newTask = NudgeTask(
                name = name,
                frequency = frequency,
                hour = hour,
                minute = minute,
                dayOfWeek = dayOfWeek,
                dayOfMonth = dayOfMonth
            )
            val generatedId = taskDao.insertTask(newTask).toInt()
            ReminderHelper.scheduleReminder(
                context = getApplication(),
                task = newTask.copy(id = generatedId)
            )
        }
    }

    fun restoreTask(task: NudgeTask) {
        viewModelScope.launch {
            val restoredId = taskDao.insertTask(task).toInt()
            ReminderHelper.scheduleReminder(
                context = getApplication(),
                task = task.copy(id = restoredId)
            )
        }
    }

    fun addDefaultTasks() {
        val defaults = listOf(
            Triple("Lunch", "Monthly", null),
            Triple("Amex Gold - Dining Credit", "Monthly", null),
            Triple("Amex Gold - Uber Credit", "Monthly", null),
            Triple("Amex Gold - Dunkin", "Monthly", null),
            Triple("Amex Gold - 7/19 x2 \$40 1000pts", "Monthly", null),
        )

        defaults.forEach { (name, freq, day) ->
            addTask(name, freq, 9, 0, day, 1)
        }
    }

    fun deleteTask(task: NudgeTask) {
        viewModelScope.launch {
            ReminderHelper.cancelReminder(getApplication(), task.id, legacyTaskName = task.name)
            taskDao.deleteTask(task)
        }
    }

    fun updateTaskStatus(task: NudgeTask, isDone: Boolean) {
        viewModelScope.launch {
            taskDao.updateTask(task.copy(isDone = isDone))
        }
    }

    fun editTask(oldName: String, task: NudgeTask) {
        viewModelScope.launch {
            ReminderHelper.cancelReminder(getApplication(), task.id, legacyTaskName = oldName)
            taskDao.updateTask(task)
            ReminderHelper.scheduleReminder(getApplication(), task)
        }
    }
}
