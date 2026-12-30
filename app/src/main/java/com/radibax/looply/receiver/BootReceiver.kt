package com.radibax.looply.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.radibax.looply.data.LooplyDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val database = LooplyDatabase.getDatabase(appContext)
                    val tasks = database.taskDao().getAllTasks().first()
                    tasks.forEach { task ->
                        ReminderHelper.scheduleReminder(appContext, task)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
