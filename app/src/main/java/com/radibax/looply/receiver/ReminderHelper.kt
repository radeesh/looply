package com.radibax.looply.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object ReminderHelper {

    fun scheduleReminder(context: Context, task: String, frequency: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.radibax.looply.RESET_$task"
            putExtra("TASK_NAME", task)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            task.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val calendar = Calendar.getInstance()

        when (frequency) {
            "Daily" -> {
                calendar.set(Calendar.HOUR_OF_DAY, 8)
                if (calendar.before(Calendar.getInstance())) calendar.add(Calendar.DATE, 1)
                alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent
                )
            }
            "Weekly" -> {
                calendar.set(Calendar.HOUR_OF_DAY, 8)
                if (calendar.before(Calendar.getInstance())) calendar.add(Calendar.WEEK_OF_YEAR, 1)
                alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    AlarmManager.INTERVAL_DAY * 7,
                    pendingIntent
                )
            }
            "Monthly" -> {
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 8)
                calendar.add(Calendar.MONTH, 1)
                setAlarm(alarmManager, calendar.timeInMillis, pendingIntent)
            }
            "Quarterly" -> {
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 8)
                val nextQuarterMonth = when (calendar.get(Calendar.MONTH)) {
                    in 0..2 -> Calendar.APRIL
                    in 3..5 -> Calendar.JULY
                    in 6..8 -> Calendar.OCTOBER
                    else -> {
                        calendar.add(Calendar.YEAR, 1)
                        Calendar.JANUARY
                    }
                }
                calendar.set(Calendar.MONTH, nextQuarterMonth)
                setAlarm(alarmManager, calendar.timeInMillis, pendingIntent)
            }
            "Semi-Annual" -> {
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 8)
                if (calendar.get(Calendar.MONTH) < 6) calendar.set(Calendar.MONTH, Calendar.JULY)
                else {
                    calendar.add(Calendar.YEAR, 1)
                    calendar.set(Calendar.MONTH, Calendar.JANUARY)
                }
                setAlarm(alarmManager, calendar.timeInMillis, pendingIntent)
            }
        }
    }

    fun rescheduleNext(context: Context, taskName: String, frequency: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.radibax.looply.RESET_$taskName"
            putExtra("TASK_NAME", taskName)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context, taskName.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val calendar = Calendar.getInstance()
        val triggerTime = when (frequency) {
            "Monthly" -> {
                calendar.add(Calendar.MONTH, 1)
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 8)
                calendar.timeInMillis
            }
            "Quarterly" -> {
                calendar.add(Calendar.MONTH, 3)
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 8)
                calendar.timeInMillis
            }
            "Semi-Annual" -> {
                calendar.add(Calendar.MONTH, 6)
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 8)
                calendar.timeInMillis
            }
            else -> return
        }

        setAlarm(alarmManager, triggerTime, pendingIntent)
    }

    private fun setAlarm(am: AlarmManager, time: Long, pi: PendingIntent) {
        am.set(AlarmManager.RTC_WAKEUP, time, pi)
    }

    fun cancelReminder(context: Context, taskName: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.radibax.looply.RESET_$taskName"
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskName.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
