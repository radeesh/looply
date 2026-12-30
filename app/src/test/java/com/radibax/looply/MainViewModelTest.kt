package com.radibax.looply

import com.radibax.looply.data.NudgeTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MainViewModelTest {

    @Test
    fun testTaskDataModelCopy() {
        val originalTask = NudgeTask(
            id = 1,
            name = "Pay Bills",
            frequency = "Monthly",
            hour = 10,
            minute = 30,
            dayOfMonth = 15,
            isDone = false
        )

        // Simulate toggling status
        val updatedTask = originalTask.copy(isDone = true)
        assertTrue(updatedTask.isDone)
        assertEquals(originalTask.id, updatedTask.id)
        assertEquals(originalTask.name, updatedTask.name)

        // Simulate editing task name and time
        val editedTask = originalTask.copy(name = "Pay Electric Bill", hour = 11)
        assertEquals("Pay Electric Bill", editedTask.name)
        assertEquals(11, editedTask.hour)
        assertFalse(editedTask.isDone)
    }

    @Test
    fun testTaskDefaultsAndDistinctIds() {
        val defaultTask = NudgeTask(name = "Hydrate", frequency = "Daily")
        assertEquals(0, defaultTask.id)
        assertEquals(8, defaultTask.hour)
        assertEquals(0, defaultTask.minute)
        assertNull(defaultTask.dayOfWeek)
        assertNull(defaultTask.dayOfMonth)
        assertFalse(defaultTask.isDone)

        val first = NudgeTask(id = 1, name = "Credit", frequency = "Monthly")
        val second = NudgeTask(id = 2, name = "Credit", frequency = "Monthly")
        assertNotEquals(first, second)
    }
}
