package com.radibax.looply.receiver

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.radibax.looply.data.LooplyDatabase
import com.radibax.looply.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getIntExtra(ReminderHelper.EXTRA_TASK_ID, -1)
        val taskName = intent.getStringExtra(ReminderHelper.EXTRA_TASK_NAME)
        if (taskId == -1 && taskName == null) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = LooplyDatabase.getDatabase(appContext)
                val taskDao = database.taskDao()
                val task = if (taskId != -1) {
                    taskDao.getTaskById(taskId)
                } else {
                    taskDao.getTaskByName(taskName!!)
                }

                if (task != null) {
                    taskDao.updateTaskStatusById(id = task.id, isDone = false)
                    showNotification(appContext, task.id, task.name)

                    if (task.frequency in listOf("Monthly", "Quarterly", "Semi-Annual")) {
                        ReminderHelper.rescheduleNext(
                            context = appContext,
                            taskId = task.id,
                            taskName = task.name,
                            frequency = task.frequency,
                            hour = task.hour,
                            minute = task.minute,
                            dayOfMonth = task.dayOfMonth,
                            dayOfWeek = task.dayOfWeek
                        )
                    } else if (taskId == -1) {
                        // Migrate legacy name-keyed Daily/Weekly alarm to ID-keyed alarm
                        ReminderHelper.cancelReminder(appContext, task.id, legacyTaskName = task.name)
                        ReminderHelper.scheduleReminder(appContext, task)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showNotification(context: Context, notificationId: Int, taskName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val channelId = "nudge_channel"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("Looply Reset")
            .setContentText("Your loop '$taskName' has reset!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)

        notificationManager.notify(notificationId, builder.build())
    }
}
