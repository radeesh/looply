package com.radibax.looply.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.radibax.looply.data.NudgeTask
import java.util.Calendar

object ReminderHelper {

    const val EXTRA_TASK_ID = "TASK_ID"
    const val EXTRA_TASK_NAME = "TASK_NAME"
    internal const val ACTION_PREFIX = "com.radibax.looply.RESET_"
    internal const val ACTION_ID_PREFIX = "com.radibax.looply.RESET_ID_"

    fun scheduleReminder(context: Context, task: NudgeTask) {
        scheduleReminder(
            context = context,
            taskId = task.id,
            task = task.name,
            frequency = task.frequency,
            hour = task.hour,
            minute = task.minute,
            dayOfWeek = task.dayOfWeek,
            dayOfMonth = task.dayOfMonth
        )
    }

    fun scheduleReminder(
        context: Context,
        taskId: Int,
        task: String,
        frequency: String,
        hour: Int = 8,
        minute: Int = 0,
        dayOfWeek: Int? = null,
        dayOfMonth: Int? = null
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = getPendingIntent(context, taskId, task)

        val triggerTime = calculateNextTrigger(
            frequency = frequency,
            hour = hour,
            minute = minute,
            dayOfMonth = dayOfMonth,
            dayOfWeek = dayOfWeek
        )

        if (frequency == "Daily" || frequency == "Weekly") {
            val interval = if (frequency == "Daily") AlarmManager.INTERVAL_DAY else AlarmManager.INTERVAL_DAY * 7
            alarmManager.setInexactRepeating(AlarmManager.RTC_WAKEUP, triggerTime, interval, pendingIntent)
        } else {
            setAlarm(alarmManager, triggerTime, pendingIntent)
        }
    }

    fun rescheduleNext(
        context: Context,
        taskId: Int,
        taskName: String,
        frequency: String,
        hour: Int,
        minute: Int,
        dayOfMonth: Int? = null,
        dayOfWeek: Int? = null
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = getPendingIntent(context, taskId, taskName)
        val triggerTime = calculateNextTrigger(
            frequency = frequency,
            hour = hour,
            minute = minute,
            dayOfMonth = dayOfMonth,
            dayOfWeek = dayOfWeek
        )
        setAlarm(alarmManager, triggerTime, pendingIntent)
    }

    private fun getPendingIntent(context: Context, taskId: Int, taskName: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "$ACTION_ID_PREFIX$taskId"
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TASK_NAME, taskName)
        }
        return PendingIntent.getBroadcast(
            context,
            taskId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun calculateNextTrigger(
        frequency: String,
        hour: Int,
        minute: Int,
        dayOfMonth: Int?,
        now: Long = System.currentTimeMillis(),
        dayOfWeek: Int? = null
    ): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val targetDay = dayOfMonth ?: 1

        when (frequency) {
            "Daily" -> {
                if (calendar.timeInMillis <= now) {
                    calendar.add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            "Weekly" -> {
                if (dayOfWeek != null) {
                    calendar.set(Calendar.DAY_OF_WEEK, dayOfWeek)
                }
                if (calendar.timeInMillis <= now) {
                    calendar.add(Calendar.DAY_OF_YEAR, 7)
                }
            }
            "Monthly" -> {
                // Set to day 1 first to avoid overflow when moving between months of different lengths
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                setCalendarToTargetDay(calendar, targetDay)
                if (calendar.timeInMillis <= now) {
                    calendar.set(Calendar.DAY_OF_MONTH, 1)
                    calendar.add(Calendar.MONTH, 1)
                    setCalendarToTargetDay(calendar, targetDay)
                }
            }
            "Quarterly" -> {
                val currentMonth = calendar.get(Calendar.MONTH)
                val periodStartMonth = currentMonth - (currentMonth % 3)
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.MONTH, periodStartMonth)
                setCalendarToTargetDay(calendar, targetDay)
                if (calendar.timeInMillis <= now) {
                    calendar.set(Calendar.DAY_OF_MONTH, 1)
                    calendar.add(Calendar.MONTH, 3)
                    setCalendarToTargetDay(calendar, targetDay)
                }
            }
            "Semi-Annual" -> {
                val currentMonth = calendar.get(Calendar.MONTH)
                val periodStartMonth = currentMonth - (currentMonth % 6)
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.MONTH, periodStartMonth)
                setCalendarToTargetDay(calendar, targetDay)
                if (calendar.timeInMillis <= now) {
                    calendar.set(Calendar.DAY_OF_MONTH, 1)
                    calendar.add(Calendar.MONTH, 6)
                    setCalendarToTargetDay(calendar, targetDay)
                }
            }
        }
        return calendar.timeInMillis
    }

    private fun setCalendarToTargetDay(calendar: Calendar, targetDay: Int) {
        val maxDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        calendar.set(Calendar.DAY_OF_MONTH, targetDay.coerceIn(1, maxDay))
    }

    private fun setAlarm(am: AlarmManager, time: Long, pi: PendingIntent) {
        am.set(AlarmManager.RTC_WAKEUP, time, pi)
    }

    fun cancelReminder(context: Context, taskId: Int, legacyTaskName: String? = null) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "$ACTION_ID_PREFIX$taskId"
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }

        if (legacyTaskName != null) {
            val legacyIntent = Intent(context, ReminderReceiver::class.java).apply {
                action = "$ACTION_PREFIX$legacyTaskName"
            }
            val legacyPi = PendingIntent.getBroadcast(
                context,
                legacyTaskName.hashCode(),
                legacyIntent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (legacyPi != null) {
                alarmManager.cancel(legacyPi)
                legacyPi.cancel()
            }
        }
    }
}
