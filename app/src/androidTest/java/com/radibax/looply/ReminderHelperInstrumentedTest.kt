package com.radibax.looply

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.radibax.looply.data.NudgeTask
import com.radibax.looply.receiver.ReminderHelper
import com.radibax.looply.receiver.ReminderReceiver
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReminderHelperInstrumentedTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scheduledIds = mutableListOf<Int>()
    private val legacyNames = mutableListOf<String>()

    @After
    fun cleanup() {
        scheduledIds.forEach { id ->
            ReminderHelper.cancelReminder(context, id)
        }
        legacyNames.forEach { name ->
            ReminderHelper.cancelReminder(context, taskId = -1, legacyTaskName = name)
        }
        scheduledIds.clear()
        legacyNames.clear()
    }

    @Test
    fun scheduleAndCancelReminder_byId() {
        val task = NudgeTask(id = 1001, name = "Water Plants", frequency = "Daily", hour = 9, minute = 0)
        scheduledIds.add(task.id)

        ReminderHelper.scheduleReminder(context, task)
        assertNotNull(findIdPendingIntent(task.id))

        ReminderHelper.cancelReminder(context, task.id)
        assertNull(findIdPendingIntent(task.id))
    }

    @Test
    fun duplicateNames_haveIndependentAlarms() {
        val first = NudgeTask(id = 2001, name = "Credit", frequency = "Monthly", hour = 9, minute = 0, dayOfMonth = 1)
        val second = NudgeTask(id = 2002, name = "Credit", frequency = "Quarterly", hour = 10, minute = 0, dayOfMonth = 15)
        scheduledIds.addAll(listOf(first.id, second.id))

        ReminderHelper.scheduleReminder(context, first)
        ReminderHelper.scheduleReminder(context, second)

        assertNotNull(findIdPendingIntent(first.id))
        assertNotNull(findIdPendingIntent(second.id))

        ReminderHelper.cancelReminder(context, first.id)
        assertNull(findIdPendingIntent(first.id))
        assertNotNull(findIdPendingIntent(second.id))
    }

    @Test
    fun cancelReminder_alsoRemovesLegacyNameAlarm() {
        val taskId = 3001
        val legacyName = "Legacy Loop"
        scheduledIds.add(taskId)
        legacyNames.add(legacyName)

        ReminderHelper.scheduleReminder(context, taskId, legacyName, "Monthly", 9, 0, dayOfMonth = 1)

        val legacyIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = "${ReminderHelper.ACTION_PREFIX}$legacyName"
            putExtra(ReminderHelper.EXTRA_TASK_NAME, legacyName)
        }
        PendingIntent.getBroadcast(
            context,
            legacyName.hashCode(),
            legacyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        assertNotNull(findIdPendingIntent(taskId))
        assertNotNull(findLegacyPendingIntent(legacyName))

        ReminderHelper.cancelReminder(context, taskId, legacyTaskName = legacyName)

        assertNull(findIdPendingIntent(taskId))
        assertNull(findLegacyPendingIntent(legacyName))
    }

    @Test
    fun rescheduleNext_keepsIdPendingIntent() {
        val taskId = 4001
        scheduledIds.add(taskId)

        ReminderHelper.rescheduleNext(context, taskId, "Amex Credit", "Monthly", 9, 0, dayOfMonth = 1)
        assertNotNull(findIdPendingIntent(taskId))
    }

    private fun findIdPendingIntent(taskId: Int): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "${ReminderHelper.ACTION_ID_PREFIX}$taskId"
        }
        return PendingIntent.getBroadcast(
            context,
            taskId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun findLegacyPendingIntent(taskName: String): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "${ReminderHelper.ACTION_PREFIX}$taskName"
        }
        return PendingIntent.getBroadcast(
            context,
            taskName.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
