package tech.legaming.wakemeup

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.LocalTime
import java.time.ZonedDateTime

object AlarmUtils {
    fun scheduleAlarm(context: Context, alarmTime: LocalTime, soundId: Int = -1) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("soundId", soundId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val now = ZonedDateTime.now()
        var alarmDateTime = ZonedDateTime.of(now.toLocalDate(), alarmTime, now.zone)

        if (alarmDateTime.isBefore(now)) {
            alarmDateTime = alarmDateTime.plusDays(1)
        }

        val alarmInfo = AlarmManager.AlarmClockInfo(
            alarmDateTime.toInstant().toEpochMilli(),
            pendingIntent
        )

        alarmManager.setAlarmClock(alarmInfo, pendingIntent)
    }
}
