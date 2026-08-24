package tech.legaming.wakemeup.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await
import tech.legaming.wakemeup.AlarmReceiver
import tech.legaming.wakemeup.AlarmUtils
import tech.legaming.wakemeup.SleepTrackingService
import tech.legaming.wakemeup.ui.theme.*
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmScreen(
    onStartTracking: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    var connectedDevices by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedDevice by remember { mutableStateOf<String?>(null) }
    
    val alarmSounds = remember { ListAlarmSounds() }
    var selectedSound by remember { mutableIntStateOf(alarmSounds.firstOrNull() ?: 0) }

    var selectedCycles by remember { mutableIntStateOf(5) }
    
    var earliestTime by remember { mutableStateOf(LocalTime.of(7, 0)) }
    var latestTime by remember { mutableStateOf(LocalTime.of(8, 30)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val activityRecognitionGranted = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            permissions[Manifest.permission.ACTIVITY_RECOGNITION] ?: false
        } else {
            true
        }
        
        val postNotificationsGranted = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            permissions[Manifest.permission.POST_NOTIFICATIONS] ?: false
        } else {
            true
        }
        
        if (activityRecognitionGranted && postNotificationsGranted) {
            startTracking(context, selectedCycles, latestTime, selectedSound, onStartTracking)
        }
    }

    LaunchedEffect(selectedCycles) {
        val now = LocalTime.now()
        // Estimate 15 minutes to fall asleep
        val sleepOnset = now.plusMinutes(15)
        earliestTime = sleepOnset.plusMinutes((selectedCycles * 90 - 15).toLong())
        latestTime = sleepOnset.plusMinutes((selectedCycles * 90 + 15).toLong())
    }

    var showTimePicker by remember { mutableStateOf(false) }
    var editingEarliest by remember { mutableStateOf(true) }

    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }

    val suggestedTime by remember {
        derivedStateOf {
            val between = Duration.between(earliestTime, latestTime)
            val windowSize = if (between.isNegative) between.plus(Duration.ofDays(1)) else between
            earliestTime.plus(windowSize.dividedBy(2))
        }
    }

    LaunchedEffect(Unit) {
        try {
            val nodes = Wearable.getNodeClient(context).connectedNodes.await()
            connectedDevices = nodes.map { it.displayName }
            if (selectedDevice == null && connectedDevices.isNotEmpty()) {
                selectedDevice = connectedDevices.first()
            }
        } catch (e: Exception) {
            // Log or handle error
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Wake Me Up") }
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Button(
                    onClick = {
                        if (connectedDevices.isNotEmpty()) {
                            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                                val intent = Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                context.startActivity(intent)
                                return@Button
                            }

                            val permissions = mutableListOf<String>()
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                                permissions.add(Manifest.permission.ACTIVITY_RECOGNITION)
                            }
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
                            }

                            if (permissions.isNotEmpty()) {
                                permissionLauncher.launch(permissions.toTypedArray())
                            } else {
                                startTracking(context, selectedCycles, latestTime, selectedSound, onStartTracking)
                            }
                        } else {
                            Toast.makeText(context, "No smartwatch connected. Please connect one first.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Start Sleep Tracking", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Suggested wake up time",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        suggestedTime.format(timeFormatter),
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "End of 5th cycle",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Wake-up Window", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimeBox(
                        time = earliestTime.format(timeFormatter),
                        label = "Earliest",
                        onClick = {
                            editingEarliest = true
                            showTimePicker = true
                        }
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null
                    )
                    TimeBox(
                        time = latestTime.format(timeFormatter),
                        label = "Latest",
                        onClick = {
                            editingEarliest = false
                            showTimePicker = true
                        }
                    )
                }
            }

            if (showTimePicker) {
                TimeInputDialog(
                    initialTime = if (editingEarliest) earliestTime else latestTime,
                    onConfirm = { selectedTime ->
                        if (editingEarliest) earliestTime = selectedTime else latestTime = selectedTime
                        showTimePicker = false
                    },
                    onDismiss = { showTimePicker = false }
                )
            }

            SleepCycleDisplay(
                totalCycles = 10,
                selectedCycle = selectedCycles,
                onCycleSelected = { selectedCycles = it }
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Alarm Sound", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    alarmSounds.forEach { soundId ->
                        val soundName = remember(soundId) {
                            try {
                                context.resources.getResourceEntryName(soundId)
                                    .replace("alarm_", "Sound ")
                                    .replaceFirstChar { it.uppercase() }
                            } catch (e: Exception) {
                                "Unknown Sound"
                            }
                        }
                        
                        FilterChip(
                            selected = selectedSound == soundId,
                            onClick = { selectedSound = soundId },
                            label = { Text(soundName) },
                            leadingIcon = if (selectedSound == soundId) {
                                {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                                    )
                                }
                            } else null
                        )
                    }
                }
            }

            if (connectedDevices.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Connected Devices", style = MaterialTheme.typography.titleMedium)
                    connectedDevices.forEach { deviceName ->
                        val isSelected = deviceName == selectedDevice
                        Surface(
                            onClick = { selectedDevice = deviceName },
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    Icons.Default.Watch,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    deviceName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isSelected) {
                                    Spacer(Modifier.weight(1f))
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Text(
                    "No watch connected",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun startTracking(
    context: Context,
    selectedCycles: Int,
    latestTime: LocalTime,
    selectedSound: Int,
    onStartTracking: (Int) -> Unit
) {
    // Save cycles for the background service
    context.getSharedPreferences("alarm_prefs", Context.MODE_PRIVATE)
        .edit()
        .putInt("selected_cycles", selectedCycles)
        .putInt("selected_sound", selectedSound)
        .apply()

    // Initial schedule
    AlarmUtils.scheduleAlarm(context, latestTime, selectedSound)

    // Start background tracking service
    val serviceIntent = Intent(context, SleepTrackingService::class.java)
    context.startForegroundService(serviceIntent)

    onStartTracking(selectedSound)
}

@Composable
fun SleepCycleDisplay(
    totalCycles: Int,
    selectedCycle: Int,
    onCycleSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Sleep Cycles", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (i in 1..totalCycles) {
                val isSelected = i == selectedCycle
                Surface(
                    onClick = { onCycleSelected(i) },
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(width = 44.dp, height = 56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = i.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        Text(
            "Selected: $selectedCycle cycles (${selectedCycle * 90} mins)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun TimeBox(time: String, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(time, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeInputDialog(
    initialTime: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onConfirm(LocalTime.of(timePickerState.hour, timePickerState.minute))
            }) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Enter time",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                TimeInput(state = timePickerState)
            }
        }
    )
}

fun ListAlarmSounds(): List<Int> {
    return tech.legaming.wakemeup.R.raw::class.java.fields
        .filter { it.name.startsWith("alarm_") }
        .map { it.getInt(null) }
}

@Preview(showBackground = true)
@Composable
fun AlarmScreenPreview() {
    WakeMeUpTheme {
        AlarmScreen()
    }
}
