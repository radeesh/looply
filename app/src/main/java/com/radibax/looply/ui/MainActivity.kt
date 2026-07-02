package com.radibax.looply.ui

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import com.radibax.looply.data.LooplyDatabase
import com.radibax.looply.data.NudgeTask
import com.radibax.looply.receiver.ReminderHelper
import com.radibax.looply.ui.theme.LooplyTheme
import com.radibax.looply.ui.components.LooplyApp
import android.Manifest
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var database: LooplyDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        database = LooplyDatabase.getDatabase(this)

        setContent {
            val tasks by database.taskDao().getAllTasks().collectAsState(initial = emptyList())
            val scope = rememberCoroutineScope()

            val launcher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            LooplyTheme {
                LooplyApp(
                    tasks = tasks,
                    onAddTask = { name, freq ->
                        val newTask = NudgeTask(name = name, frequency = freq)
                        scope.launch {
                            database.taskDao().insertTask(newTask)
                        }
                        ReminderHelper.scheduleReminder(this, name, freq)
                    },
                    onDeleteTask = { task ->
                        ReminderHelper.cancelReminder(this, task.name)
                        scope.launch {
                            database.taskDao().deleteTask(task)
                        }
                    },
                    onTaskStatusChange = { task, isDone ->
                        scope.launch {
                            database.taskDao().updateTask(task.copy(isDone = isDone))
                        }
                    }
                )
            }
        }
    }
}
