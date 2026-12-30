package com.radibax.looply

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.espresso.Espresso
import com.radibax.looply.data.NudgeTask
import com.radibax.looply.ui.components.LooplyApp
import com.radibax.looply.ui.theme.LooplyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Calendar

class LooplyUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testEmptyStateDisplay() {
        var defaultsClicked = false
        composeTestRule.setContent {
            LooplyTheme {
                LooplyApp(
                    tasks = emptyList(),
                    onAddTask = { _, _, _, _, _, _ -> },
                    onEditTask = { _, _ -> },
                    onAddDefaults = { defaultsClicked = true },
                    onDeleteTask = { },
                    onTaskStatusChange = { _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithText("No loops yet.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add Sample Loops").assertIsDisplayed().performClick()
        assertTrue(defaultsClicked)
    }

    @Test
    fun testTaskItemDisplay_allFrequenciesAndOrdinals() {
        val tasks = listOf(
            NudgeTask(id = 1, name = "Daily Task", frequency = "Daily", hour = 9, minute = 0),
            NudgeTask(id = 2, name = "Weekly Task", frequency = "Weekly", hour = 7, minute = 30, dayOfWeek = Calendar.WEDNESDAY),
            NudgeTask(id = 3, name = "Monthly Task", frequency = "Monthly", hour = 8, minute = 5, dayOfMonth = 1),
            NudgeTask(id = 4, name = "Quarterly Task", frequency = "Quarterly", hour = 12, minute = 0, dayOfMonth = 11),
            NudgeTask(id = 5, name = "Semi-Annual Task", frequency = "Semi-Annual", hour = 21, minute = 45, dayOfMonth = 23),
        )

        composeTestRule.setContent {
            LooplyTheme {
                LooplyApp(
                    tasks = tasks,
                    onAddTask = { _, _, _, _, _, _ -> },
                    onEditTask = { _, _ -> },
                    onAddDefaults = { },
                    onDeleteTask = { },
                    onTaskStatusChange = { _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithText("Resets daily at 09:00").assertIsDisplayed()
        composeTestRule.onNodeWithText("Resets every Wed at 07:30").assertIsDisplayed()
        composeTestRule.onNodeWithText("Resets monthly on the 1st at 08:05").assertIsDisplayed()
        composeTestRule.onNodeWithText("Resets quarterly on the 11th at 12:00").assertIsDisplayed()
        composeTestRule.onNodeWithText("Resets semi-annual on the 23rd at 21:45").assertIsDisplayed()
    }

    @Test
    fun testCheckboxTogglesTaskStatus() {
        val task = NudgeTask(id = 1, name = "Take Vitamins", frequency = "Daily", isDone = false)
        var toggled: Pair<NudgeTask, Boolean>? = null

        composeTestRule.setContent {
            LooplyTheme {
                LooplyApp(
                    tasks = listOf(task),
                    onAddTask = { _, _, _, _, _, _ -> },
                    onEditTask = { _, _ -> },
                    onAddDefaults = { },
                    onDeleteTask = { },
                    onTaskStatusChange = { t, isDone -> toggled = t to isDone }
                )
            }
        }

        composeTestRule.onNode(isToggleable()).assertIsOff().performClick()
        assertEquals(task to true, toggled)
    }

    @Test
    fun testNotificationPermissionBanner() {
        var enableClicked = false

        composeTestRule.setContent {
            LooplyTheme {
                LooplyApp(
                    tasks = emptyList(),
                    onAddTask = { _, _, _, _, _, _ -> },
                    onEditTask = { _, _ -> },
                    onAddDefaults = { },
                    onDeleteTask = { },
                    onTaskStatusChange = { _, _ -> },
                    showNotificationBanner = true,
                    onRequestNotificationPermission = { enableClicked = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Notifications are off. Enable them to get loop reset reminders.")
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Enable").assertIsDisplayed().performClick()
        assertTrue(enableClicked)
    }

    @Test
    fun testOpenAddLoopSheet_validatesBlankNameAndTrimsInput() {
        var savedName: String? = null
        var savedFrequency: String? = null

        composeTestRule.setContent {
            LooplyTheme {
                LooplyApp(
                    tasks = emptyList(),
                    onAddTask = { name, freq, _, _, _, _ ->
                        savedName = name
                        savedFrequency = freq
                    },
                    onEditTask = { _, _ -> },
                    onAddDefaults = { },
                    onDeleteTask = { },
                    onTaskStatusChange = { _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Add Loop").performClick()
        composeTestRule.onNodeWithText("New Loop").assertIsDisplayed()
        composeTestRule.onNodeWithText("Create Loop").assertIsNotEnabled()

        composeTestRule.onNodeWithText("What needs to reset?").performTextInput("   ")
        composeTestRule.onNodeWithText("Create Loop").assertIsNotEnabled()

        composeTestRule.onNodeWithText("What needs to reset?").performTextClearance()
        composeTestRule.onNodeWithText("What needs to reset?").performTextInput("  Water plants  ")
        Espresso.closeSoftKeyboard()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Create Loop").performScrollTo().assertIsEnabled().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) { savedName != null }

        assertEquals("Water plants", savedName)
        assertEquals("Monthly", savedFrequency)
    }

    @Test
    fun testEditLoop_preservesIdAndCompletionState() {
        val task = NudgeTask(
            id = 42,
            name = "Old Name",
            frequency = "Monthly",
            hour = 9,
            minute = 15,
            dayOfMonth = 5,
            isDone = true
        )
        var editedOldName: String? = null
        var editedTask: NudgeTask? = null

        composeTestRule.setContent {
            LooplyTheme {
                LooplyApp(
                    tasks = listOf(task),
                    onAddTask = { _, _, _, _, _, _ -> },
                    onEditTask = { oldName, updated ->
                        editedOldName = oldName
                        editedTask = updated
                    },
                    onAddDefaults = { },
                    onDeleteTask = { },
                    onTaskStatusChange = { _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Edit").performClick()
        composeTestRule.onNodeWithText("Edit Loop").assertIsDisplayed()
        composeTestRule.onNode(hasText("Old Name") and hasSetTextAction()).performTextClearance()
        composeTestRule.onNodeWithText("What needs to reset?").performTextInput("New Name")
        Espresso.closeSoftKeyboard()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Update Loop").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) { editedTask != null }

        assertEquals("Old Name", editedOldName)
        assertEquals(task.copy(name = "New Name"), editedTask)
    }

    @Test
    fun testEditThenAdd_startsWithEmptyNameField() {
        val task = NudgeTask(id = 7, name = "Existing Loop", frequency = "Daily")

        composeTestRule.setContent {
            LooplyTheme {
                LooplyApp(
                    tasks = listOf(task),
                    onAddTask = { _, _, _, _, _, _ -> },
                    onEditTask = { _, _ -> },
                    onAddDefaults = { },
                    onDeleteTask = { },
                    onTaskStatusChange = { _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Edit").performClick()
        composeTestRule.onNodeWithText("Edit Loop").assertIsDisplayed()
        composeTestRule.onNodeWithText("Update Loop").performClick()

        composeTestRule.onNodeWithContentDescription("Add Loop").performClick()
        composeTestRule.onNodeWithText("New Loop").assertIsDisplayed()
        composeTestRule.onNodeWithText("Create Loop").assertIsNotEnabled()
    }

    @Test
    fun testDeleteAndUndo_callsRestoreWithOriginalTask() {
        val task = NudgeTask(id = 99, name = "Amex Uber", frequency = "Monthly", hour = 9, minute = 0, dayOfMonth = 1, isDone = true)
        var deletedTask: NudgeTask? = null
        var restoredTask: NudgeTask? = null

        composeTestRule.setContent {
            LooplyTheme {
                LooplyApp(
                    tasks = listOf(task),
                    onAddTask = { _, _, _, _, _, _ -> },
                    onEditTask = { _, _ -> },
                    onAddDefaults = { },
                    onDeleteTask = { deletedTask = it },
                    onRestoreTask = { restoredTask = it },
                    onTaskStatusChange = { _, _ -> }
                )
            }
        }

        composeTestRule.onNode(isToggleable()).assertIsOn()
        composeTestRule.onNodeWithContentDescription("Delete").performClick()
        assertEquals(task, deletedTask)

        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithText("Amex Uber deleted").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Amex Uber deleted").assertIsDisplayed()
        composeTestRule.onNodeWithText("Undo").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000) { restoredTask != null }
        assertEquals(task, restoredTask)
    }
}
