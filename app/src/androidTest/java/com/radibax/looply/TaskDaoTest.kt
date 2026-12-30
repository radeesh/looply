package com.radibax.looply

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.radibax.looply.data.LooplyDatabase
import com.radibax.looply.data.NudgeTask
import com.radibax.looply.data.TaskDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class TaskDaoTest {
    private lateinit var taskDao: TaskDao
    private lateinit var db: LooplyDatabase

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, LooplyDatabase::class.java).build()
        taskDao = db.taskDao()
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        db.close()
    }

    @Test
    @Throws(Exception::class)
    fun writeTaskAndReadInList() = runBlocking {
        val task = NudgeTask(name = "Test Task", frequency = "Daily")
        taskDao.insertTask(task)
        val allTasks = taskDao.getAllTasks().first()
        assertEquals(allTasks[0].name, task.name)
    }

    @Test
    @Throws(Exception::class)
    fun updateTaskStatus() = runBlocking {
        val task = NudgeTask(name = "Test Task", frequency = "Daily")
        taskDao.insertTask(task)
        taskDao.updateTaskStatus("Test Task", true)
        val updatedTask = taskDao.getTaskByName("Test Task")
        assertNotNull(updatedTask)
        assertEquals(true, updatedTask?.isDone)
    }

    @Test
    @Throws(Exception::class)
    fun deleteTask() = runBlocking {
        val task = NudgeTask(id = 1, name = "To Delete", frequency = "Daily")
        taskDao.insertTask(task)
        
        taskDao.deleteTask(task)
        
        val deletedTask = taskDao.getTaskByName("To Delete")
        assertNull(deletedTask)
    }

    @Test
    @Throws(Exception::class)
    fun updateFullTask() = runBlocking {
        val task = NudgeTask(id = 1, name = "Original Name", frequency = "Daily")
        taskDao.insertTask(task)

        val updatedTask = task.copy(name = "Updated Name", frequency = "Monthly")
        taskDao.updateTask(updatedTask)

        val retrievedTask = taskDao.getTaskByName("Updated Name")
        assertNotNull(retrievedTask)
        assertEquals("Monthly", retrievedTask?.frequency)
    }

    @Test
    @Throws(Exception::class)
    fun duplicateNamesTrackedIndependentlyById() = runBlocking {
        val firstId = taskDao.insertTask(NudgeTask(name = "Credit", frequency = "Monthly")).toInt()
        val secondId = taskDao.insertTask(NudgeTask(name = "Credit", frequency = "Quarterly")).toInt()

        taskDao.updateTaskStatusById(firstId, true)

        val first = taskDao.getTaskById(firstId)
        val second = taskDao.getTaskById(secondId)
        assertEquals(true, first?.isDone)
        assertEquals(false, second?.isDone)
    }

    @Test
    @Throws(Exception::class)
    fun emptyDatabaseAndMissingIdLookup() = runBlocking {
        assertTrue(taskDao.getAllTasks().first().isEmpty())
        assertNull(taskDao.getTaskById(999))
    }

    @Test
    @Throws(Exception::class)
    fun insertReturnsUniquePositiveIds() = runBlocking {
        val id1 = taskDao.insertTask(NudgeTask(name = "A", frequency = "Daily"))
        val id2 = taskDao.insertTask(NudgeTask(name = "B", frequency = "Weekly"))
        assertTrue(id1 > 0)
        assertTrue(id2 > 0)
        assertNotEquals(id1, id2)
    }

    @Test
    @Throws(Exception::class)
    fun deleteAndRestorePreservesIdAndCompletionState() = runBlocking {
        val insertedId = taskDao.insertTask(
            NudgeTask(name = "Amex Credit", frequency = "Monthly", hour = 9, minute = 0, dayOfMonth = 1, isDone = true)
        ).toInt()
        val original = taskDao.getTaskById(insertedId)!!

        taskDao.deleteTask(original)
        assertNull(taskDao.getTaskById(insertedId))

        taskDao.insertTask(original)
        val restored = taskDao.getTaskById(insertedId)
        assertEquals(original, restored)
    }

    @Test
    @Throws(Exception::class)
    fun deleteRemovesOnlyTargetedDuplicateName() = runBlocking {
        val firstId = taskDao.insertTask(NudgeTask(name = "Duplicate", frequency = "Daily")).toInt()
        val secondId = taskDao.insertTask(NudgeTask(name = "Duplicate", frequency = "Monthly")).toInt()
        val first = taskDao.getTaskById(firstId)!!

        taskDao.deleteTask(first)

        assertNull(taskDao.getTaskById(firstId))
        val remaining = taskDao.getTaskById(secondId)
        assertNotNull(remaining)
        assertEquals("Monthly", remaining?.frequency)
    }
}
