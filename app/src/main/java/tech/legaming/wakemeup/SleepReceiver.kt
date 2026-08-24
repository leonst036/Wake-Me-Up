package tech.legaming.wakemeup

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.location.SleepSegmentEvent
import java.time.LocalTime
import java.time.ZonedDateTime

class SleepReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (SleepSegmentEvent.hasEvents(intent)) {
            val events = SleepSegmentEvent.extractEvents(intent)
            Log.d("SleepReceiver", "Received ${events.size} sleep events")
            
            // We take the latest sleep event as the point where we are "sure" the user is sleeping
            val latestEvent = events.last()
            
            // In a real app, you'd check if this event indicates the START of a sleep segment
            // For this implementation, we'll use the detection time to trigger the cycle calculation
            val sharedPrefs = context.getSharedPreferences("alarm_prefs", Context.MODE_PRIVATE)
            val selectedCycles = sharedPrefs.getInt("selected_cycles", 5)
            val selectedSound = sharedPrefs.getInt("selected_sound", -1)
            
            val sleepStartTime = ZonedDateTime.now()
            val alarmTime = sleepStartTime.plusMinutes((selectedCycles * 90).toLong())
            
            Log.d("SleepReceiver", "Sleep detected! Scheduling alarm for ${alarmTime.toLocalTime()}")
            
            // Reschedule the alarm precisely
            AlarmUtils.scheduleAlarm(context, alarmTime.toLocalTime(), selectedSound)
            
            // Optionally stop the service if we are done
            context.stopService(Intent(context, SleepTrackingService::class.java))
        }
    }
}
