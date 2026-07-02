package com.radibax.looply.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.radibax.looply.data.LooplyDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskName = intent.getStringExtra("TASK_NAME") ?: return

        showNotification(context, taskName)
        handleResetAndReschedule(context, taskName)
    }

    private fun handleResetAndReschedule(context: Context, taskName: String) {
        val database = LooplyDatabase.getDatabase(context)
        CoroutineScope(Dispatchers.IO).launch {
            val task = database.taskDao().getTaskByName(taskName)
            if (task != null) {
                database.taskDao().updateTaskStatus(taskName, false)

                if (task.frequency in listOf("Monthly", "Quarterly", "Semi-Annual")) {
                    ReminderHelper.rescheduleNext(context, taskName, task.frequency)
                }
            }
        }
    }

    private fun showNotification(context: Context, taskName: String) {
        val channelId = "nudge_channel"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Looply Reminders", NotificationManager.IMPORTANCE_HIGH)
            notificationManager.createNotificationChannel(channel)
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("Looply Reset")
            .setContentText("Your loop '$taskName' has reset!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        notificationManager.notify(taskName.hashCode(), builder.build())
    }
}
