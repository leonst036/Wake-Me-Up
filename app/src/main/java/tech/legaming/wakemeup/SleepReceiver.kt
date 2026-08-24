package tech.legaming.wakemeup

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.location.SleepSegmentEvent
import java.time.ZoneId
import java.time.ZonedDateTime

class SleepReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (SleepSegmentEvent.hasEvents(intent)) {
            val events = SleepSegmentEvent.extractEvents(intent)
            Log.d("SleepReceiver", "Received ${events.size} sleep events")
            
            val latestEvent = events.last()
            
            val sharedPrefs = context.getSharedPreferences("alarm_prefs", Context.MODE_PRIVATE)
            val selectedCycles = sharedPrefs.getInt("selected_cycles", 5)
            val selectedSound = sharedPrefs.getInt("selected_sound", -1)
            
            // Use the actual start time of the sleep segment if available
            val sleepStartTimeMillis = latestEvent.startTimeMillis
            val sleepStartDateTime = ZonedDateTime.ofInstant(
                java.time.Instant.ofEpochMilli(sleepStartTimeMillis),
                ZoneId.systemDefault()
            )
            
            val alarmTime = sleepStartDateTime.plusMinutes((selectedCycles * 90).toLong())
            
            Log.d("SleepReceiver", "Sleep detected starting at $sleepStartDateTime! Scheduling alarm for ${alarmTime.toLocalTime()}")
            
            // Reschedule the alarm precisely
            AlarmUtils.scheduleAlarm(context, alarmTime.toLocalTime(), selectedSound)
            
            // Optionally stop the service if we are done
            context.stopService(Intent(context, SleepTrackingService::class.java))
        }
    }
}
