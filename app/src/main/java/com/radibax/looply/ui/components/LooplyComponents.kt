package com.radibax.looply.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.radibax.looply.data.NudgeTask
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LooplyApp(
    tasks: List<NudgeTask>,
    onAddTask: (String, String, Int, Int, Int?, Int?) -> Unit,
    onEditTask: (String, NudgeTask) -> Unit,
    onAddDefaults: () -> Unit,
    onDeleteTask: (NudgeTask) -> Unit,
    onTaskStatusChange: (NudgeTask, Boolean) -> Unit,
    onRestoreTask: (NudgeTask) -> Unit = {},
    showNotificationBanner: Boolean = false,
    onRequestNotificationPermission: () -> Unit = {},
) {
    var showSheet by remember { mutableStateOf(value = false) }
    var editingTask by remember { mutableStateOf<NudgeTask?>(null) }
    val sheetState = rememberModalBottomSheetState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTask = null
                    showSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Loop")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Active Loops",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary
            )
            if (showNotificationBanner) {
                Spacer(modifier = Modifier.height(12.dp))
                NotificationPermissionBanner(onEnableClick = onRequestNotificationPermission)
            }
            Spacer(modifier = Modifier.height(16.dp))

            if (tasks.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No loops yet.", color = MaterialTheme.colorScheme.outline)
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(onClick = onAddDefaults) {
                            Text("Add Sample Loops")
                        }
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(tasks, key = { it.id }) { task ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            ListItem(
                                headlineContent = {
                                    Text(
                                        task.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Medium,
                                        textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
                                        color = if (task.isDone) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                supportingContent = {
                                    val timeStr = String.format(Locale.getDefault(), "%02d:%02d", task.hour, task.minute)
                                    val scheduleText = when (task.frequency) {
                                        "Daily" -> "daily at $timeStr"
                                        "Weekly" -> {
                                            val dayName = when (task.dayOfWeek) {
                                                Calendar.MONDAY -> "Mon"
                                                Calendar.TUESDAY -> "Tue"
                                                Calendar.WEDNESDAY -> "Wed"
                                                Calendar.THURSDAY -> "Thu"
                                                Calendar.FRIDAY -> "Fri"
                                                Calendar.SATURDAY -> "Sat"
                                                Calendar.SUNDAY -> "Sun"
                                                else -> "day"
                                            }
                                            "every $dayName at $timeStr"
                                        }
                                        "Monthly" -> "monthly on the ${formatOrdinal(task.dayOfMonth ?: 1)} at $timeStr"
                                        else -> "${task.frequency.lowercase()} on the ${formatOrdinal(task.dayOfMonth ?: 1)} at $timeStr"
                                    }
                                    
                                    Text(
                                        "Resets $scheduleText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                leadingContent = {
                                    Checkbox(
                                        checked = task.isDone,
                                        onCheckedChange = { isChecked ->
                                            onTaskStatusChange(task, isChecked)
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.secondary)
                                    )
                                },
                                trailingContent = {
                                    Row {
                                        IconButton(onClick = {
                                            editingTask = task
                                            showSheet = true
                                        }) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = "Edit",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = {
                                            onDeleteTask(task)
                                            scope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                val result = snackbarHostState.showSnackbar(
                                                    message = "${task.name} deleted",
                                                    actionLabel = "Undo",
                                                    duration = SnackbarDuration.Short
                                                )
                                                if (result == SnackbarResult.ActionPerformed) {
                                                    onRestoreTask(task)
                                                }
                                            }
                                        }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                            )
                        }
                    }
                }
            }
        }

        if (showSheet) {
            ModalBottomSheet(
                onDismissRequest = { 
                    showSheet = false
                    editingTask = null
                },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                key(editingTask?.id ?: -1) {
                    AddLoopSheetContent(
                        initialTask = editingTask,
                        onSave = { name, freq, h, m, dow, dom ->
                            if (editingTask != null) {
                                val oldName = editingTask!!.name
                                onEditTask(oldName, editingTask!!.copy(
                                    name = name,
                                    frequency = freq,
                                    hour = h,
                                    minute = m,
                                    dayOfWeek = dow,
                                    dayOfMonth = dom
                                ))
                            } else {
                                onAddTask(name, freq, h, m, dow, dom)
                            }
                            showSheet = false
                            editingTask = null
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddLoopSheetContent(
    initialTask: NudgeTask? = null,
    onSave: (String, String, Int, Int, Int?, Int?) -> Unit
) {
    var taskName by remember(initialTask) { mutableStateOf(initialTask?.name ?: "") }
    val frequencies = listOf("Daily", "Weekly", "Monthly", "Quarterly", "Semi-Annual")
    var expanded by remember { mutableStateOf(false) }
    var selectedFrequency by remember(initialTask) { mutableStateOf(initialTask?.frequency ?: frequencies[2]) }

    val calendar = Calendar.getInstance()
    val timePickerState = rememberTimePickerState(
        initialHour = initialTask?.hour ?: calendar.get(Calendar.HOUR_OF_DAY),
        initialMinute = initialTask?.minute ?: calendar.get(Calendar.MINUTE)
    )
    var showTimePicker by remember { mutableStateOf(false) }

    var selectedDayOfWeek by remember(initialTask) { mutableStateOf(initialTask?.dayOfWeek ?: Calendar.MONDAY) }
    var selectedDayOfMonth by remember(initialTask) { mutableStateOf(initialTask?.dayOfMonth ?: 1) }

    val daysOfWeek = listOf(
        "Mon" to Calendar.MONDAY,
        "Tue" to Calendar.TUESDAY,
        "Wed" to Calendar.WEDNESDAY,
        "Thu" to Calendar.THURSDAY,
        "Fri" to Calendar.FRIDAY,
        "Sat" to Calendar.SATURDAY,
        "Sun" to Calendar.SUNDAY
    )

    if (showTimePicker) {
        TimePickerDialog(
            onDismissRequest = { showTimePicker = false },
            onConfirm = { showTimePicker = false }
        ) {
            TimePicker(state = timePickerState)
        }
    }

    Column(
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .width(32.dp)
                    .height(4.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(2.dp)
            ) {}
        }

        Text(
            if (initialTask != null) "Edit Loop" else "New Loop",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        OutlinedTextField(
            value = taskName,
            onValueChange = { taskName = it },
            label = { Text("What needs to reset?") },
            placeholder = { Text("e.g. Water plants") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text("Frequency", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        
        Spacer(modifier = Modifier.height(8.dp))

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = selectedFrequency,
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                )
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                frequencies.forEach { freq ->
                    DropdownMenuItem(
                        text = { Text(freq) },
                        onClick = {
                            selectedFrequency = freq
                            expanded = false
                        }
                    )
                }
            }
        }

        if (selectedFrequency == "Weekly") {
            Spacer(modifier = Modifier.height(16.dp))
            Text("On which day?", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                daysOfWeek.forEach { (name, value) ->
                    FilterChip(
                        selected = selectedDayOfWeek == value,
                        onClick = { selectedDayOfWeek = value },
                        label = { Text(name) },
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }
        } else if (selectedFrequency in listOf("Monthly", "Quarterly", "Semi-Annual")) {
            Spacer(modifier = Modifier.height(16.dp))
            Text("Day of Month", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            var domExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = domExpanded,
                onExpandedChange = { domExpanded = !domExpanded }
            ) {
                OutlinedTextField(
                    value = selectedDayOfMonth.toString(),
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = domExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                ExposedDropdownMenu(expanded = domExpanded, onDismissRequest = { domExpanded = false }) {
                    (1..31).forEach { day ->
                        DropdownMenuItem(
                            text = { Text(day.toString()) },
                            onClick = {
                                selectedDayOfMonth = day
                                domExpanded = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        
        Text("Reset Time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        
        Spacer(modifier = Modifier.height(8.dp))
        
        OutlinedCard(
            onClick = { showTimePicker = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
            )
        ) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val timeStr = String.format(Locale.getDefault(), "%02d:%02d", timePickerState.hour, timePickerState.minute)
                Text(
                    text = timeStr,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Change",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
        
        Button(
            onClick = {
                val trimmedName = taskName.trim()
                if (trimmedName.isNotBlank()) {
                    onSave(
                        trimmedName,
                        selectedFrequency,
                        timePickerState.hour,
                        timePickerState.minute,
                        if (selectedFrequency == "Weekly") selectedDayOfWeek else null,
                        if (selectedFrequency in listOf("Monthly", "Quarterly", "Semi-Annual")) selectedDayOfMonth else null
                    )
                }
            },
            enabled = taskName.trim().isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                if (initialTask != null) "Update Loop" else "Create Loop",
                style = MaterialTheme.typography.titleMedium
            )
        }
        Spacer(modifier = Modifier.navigationBarsPadding())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp,
            modifier = Modifier
                .width(IntrinsicSize.Min)
                .height(IntrinsicSize.Min)
                .background(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    text = "Select time",
                    style = MaterialTheme.typography.labelMedium
                )
                content()
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .fillMaxWidth()
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismissRequest) { Text("Cancel") }
                    TextButton(onClick = onConfirm) { Text("OK") }
                }
            }
        }
    }
}

@Composable
private fun NotificationPermissionBanner(onEnableClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                text = "Notifications are off. Enable them to get loop reset reminders.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onEnableClick) {
                Text("Enable")
            }
        }
    }
}

internal fun formatOrdinal(day: Int): String {
    val suffix = when {
        day % 100 in 11..13 -> "th"
        day % 10 == 1 -> "st"
        day % 10 == 2 -> "nd"
        day % 10 == 3 -> "rd"
        else -> "th"
    }
    return "$day$suffix"
}
