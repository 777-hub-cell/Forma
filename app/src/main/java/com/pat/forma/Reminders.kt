package com.pat.forma

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/*
 * Settings > Reminders.
 *
 * What is real: the daily learning reminder is a real Android notification, sent at most once a day.
 * Push notifications must be on (and the phone's permission granted), Sound and Vibration change how
 * it arrives, quiet hours move it to the end of the quiet window, and "Pause reminders" skips it.
 * What is not yet: revision, unfinished-lesson and practice reminders are saved but nothing sends them,
 * because FORMA does not yet track revision due dates, started lessons or practice streaks.
 */
internal object ReminderPrefs {
    fun push(c: Context) = PrefStore.flag(c, "rem_push", false)
    fun daily(c: Context) = PrefStore.flag(c, "rem_daily", true)
    fun dailyMinutes(c: Context) = PrefStore.number(c, "rem_daily_min", 18 * 60)
    fun revision(c: Context) = PrefStore.flag(c, "rem_revision", true)
    fun unfinished(c: Context) = PrefStore.flag(c, "rem_unfinished", true)
    fun practice(c: Context) = PrefStore.flag(c, "rem_practice", false)
    fun sound(c: Context) = PrefStore.flag(c, "rem_sound", false)
    fun vibration(c: Context) = PrefStore.flag(c, "rem_vibration", true)
    fun quietFrom(c: Context) = PrefStore.number(c, "rem_quiet_from", 22 * 60)
    fun quietUntil(c: Context) = PrefStore.number(c, "rem_quiet_until", 7 * 60)
    fun pausedUntil(c: Context) = PrefStore.long(c, "rem_paused_until", 0L)
}

internal fun clockText(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    val h12 = if (h % 12 == 0) 12 else h % 12
    return "$h12:${m.toString().padStart(2, '0')} ${if (h < 12) "AM" else "PM"}"
}

internal object Reminders {
    private const val ACTION = "com.pat.forma.REMINDER"
    private const val NOTIFICATION_ID = 4101

    fun hasPermission(c: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun paused(c: Context): Boolean = System.currentTimeMillis() < ReminderPrefs.pausedUntil(c)

    private fun inQuietHours(minute: Int, from: Int, until: Int): Boolean = when {
        from == until -> false
        from < until -> minute in from until until
        else -> minute >= from || minute < until
    }

    /** The minute of the day the reminder really goes out: quiet hours push it to the end of the quiet window. */
    fun effectiveMinute(c: Context): Int {
        val wanted = ReminderPrefs.dailyMinutes(c)
        return if (inQuietHours(wanted, ReminderPrefs.quietFrom(c), ReminderPrefs.quietUntil(c))) ReminderPrefs.quietUntil(c) else wanted
    }

    private fun nextTrigger(c: Context, after: Long): Long {
        val minute = effectiveMinute(c)
        val cal = Calendar.getInstance().apply {
            timeInMillis = after
            set(Calendar.HOUR_OF_DAY, minute / 60)
            set(Calendar.MINUTE, minute % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= after) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    private fun alarmIntent(c: Context): PendingIntent = PendingIntent.getBroadcast(
        c, 1, Intent(c, ReminderReceiver::class.java).setAction(ACTION),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /**
     * Sets up (or cancels) tomorrow's reminder from the saved settings. Call it after any change.
     * [justSent] pushes the starting point a couple of minutes on so a reminder can never fire twice in one day.
     */
    fun reschedule(c: Context, justSent: Boolean = false) {
        val alarms = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarms.cancel(alarmIntent(c))
        if (!ReminderPrefs.push(c) || !(ReminderPrefs.daily(c) || ReminderPrefs.revision(c) || ReminderPrefs.unfinished(c) || ReminderPrefs.practice(c)) || !hasPermission(c)) return
        val from = System.currentTimeMillis() + if (justSent) 120_000L else 0L
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger(c, from), alarmIntent(c))
    }

    fun notifyNow(c: Context) {
        val sound = ReminderPrefs.sound(c)
        val vibrate = ReminderPrefs.vibration(c)
        // A notification channel's sound and vibration can't be changed after it is made, so each combination gets its own.
        val channelId = "daily_${if (sound) "sound" else "quiet"}_${if (vibrate) "vibrate" else "still"}"
        val manager = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                channelId, "Learning reminders",
                if (sound) NotificationManager.IMPORTANCE_DEFAULT else NotificationManager.IMPORTANCE_LOW
            )
            channel.description = "A gentle daily reminder to spend time learning."
            if (!sound) channel.setSound(null, null)
            channel.enableVibration(vibrate)
            manager.createNotificationChannel(channel)
        }
        val open = PendingIntent.getActivity(
            c, 2, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, channelId) else Notification.Builder(c)
        builder.setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Time to learn")
            .setContentText(StudyLog.message(c) ?: "A few quiet minutes with FORMA keeps your progress moving.")
            .setContentIntent(open)
            .setAutoCancel(true)
        if (Build.VERSION.SDK_INT < 26) {
            var defaults = 0
            if (sound) defaults = defaults or Notification.DEFAULT_SOUND
            if (vibrate) defaults = defaults or Notification.DEFAULT_VIBRATE
            builder.setDefaults(defaults)
        }
        // One fixed id: a new reminder replaces the old one instead of piling up.
        manager.notify(NOTIFICATION_ID, builder.build())
    }
}

/** Fires once a day at the reminder time. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        try {
            if (ReminderPrefs.push(context) && StudyLog.message(context) != null &&
                Reminders.hasPermission(context) && !Reminders.paused(context)
            ) Reminders.notifyNow(context)
        } finally {
            Reminders.reschedule(context, justSent = true)
        }
    }
}

/** Alarms are lost when the phone restarts or the app is updated, so set tomorrow's reminder up again. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            Reminders.reschedule(context)
        }
    }
}

@Composable
fun RemindersScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var push by remember { mutableStateOf(ReminderPrefs.push(context) && Reminders.hasPermission(context)) }
    var daily by remember { mutableStateOf(ReminderPrefs.daily(context)) }
    var minutes by remember { mutableStateOf(ReminderPrefs.dailyMinutes(context)) }
    var revision by remember { mutableStateOf(ReminderPrefs.revision(context)) }
    var unfinished by remember { mutableStateOf(ReminderPrefs.unfinished(context)) }
    var practice by remember { mutableStateOf(ReminderPrefs.practice(context)) }
    var sound by remember { mutableStateOf(ReminderPrefs.sound(context)) }
    var vibration by remember { mutableStateOf(ReminderPrefs.vibration(context)) }
    var quietFrom by remember { mutableStateOf(ReminderPrefs.quietFrom(context)) }
    var quietUntil by remember { mutableStateOf(ReminderPrefs.quietUntil(context)) }
    var pausedUntil by remember { mutableStateOf(ReminderPrefs.pausedUntil(context)) }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        push = granted
        PrefStore.setFlag(context, "rem_push", granted)
        if (!granted) Toast.makeText(context, "Notifications are blocked. Allow them in your phone's settings.", Toast.LENGTH_LONG).show()
        Reminders.reschedule(context)
    }

    fun pickTime(current: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(context, { _, h, m -> onPicked(h * 60 + m) }, current / 60, current % 60, false).show()
    }

    val isPaused = pausedUntil > System.currentTimeMillis()
    val pausedText = "Paused until " + SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(pausedUntil))
    val pauseOptions = listOf(
        PrefOption("none", "Not paused"), PrefOption("day", "For 1 day"), PrefOption("week", "For 1 week")
    )

    PrefPage("Reminders", "Stay connected to your learning without feeling pressured.", onBack) {
        PrefHeading("Learning reminders")
        PrefToggle("Daily learning reminder", "A gentle reminder to spend time learning.", daily) {
            daily = it; PrefStore.setFlag(context, "rem_daily", it); Reminders.reschedule(context)
        }
        if (daily) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(SoftTile.copy(alpha = 0.5f))
                    .clickable(role = Role.Button) {
                        pickTime(minutes) {
                            minutes = it; PrefStore.setNumber(context, "rem_daily_min", it); Reminders.reschedule(context)
                        }
                    }.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Label("REMINDER TIME", 12, Muted)
                Label(clockText(minutes), 28, weight = FontWeight.Medium)
                Label("Every day", 12, Muted)
                val actual = Reminders.effectiveMinute(context)
                if (actual != minutes) Label("Quiet hours move this to ${clockText(actual)}.", 12, CoralText)
            }
        }
        Rule()

        PrefHeading("Revision reminders")
        PrefToggle("Revision schedule", "Remind me when studied material is due for revision.", revision) {
            revision = it; PrefStore.setFlag(context, "rem_revision", it)
        }
        Rule()

        PrefHeading("Learning activity")
        PrefToggle("Unfinished lessons", "Remind me about lessons I haven't completed.", unfinished) {
            unfinished = it; PrefStore.setFlag(context, "rem_unfinished", it)
        }
        Rule()
        PrefToggle("Practice reminders", "Remind me to return to practice.", practice) {
            practice = it; PrefStore.setFlag(context, "rem_practice", it)
        }
        Rule()

        PrefHeading("Notification preferences")
        PrefToggle("Push notifications", "Allow FORMA to send reminders.", push) { on ->
            if (on && !Reminders.hasPermission(context)) {
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                push = on; PrefStore.setFlag(context, "rem_push", on); Reminders.reschedule(context)
            }
        }
        Rule()
        PrefToggle("Sound", "", sound) { sound = it; PrefStore.setFlag(context, "rem_sound", it) }
        Rule()
        PrefToggle("Vibration", "", vibration) { vibration = it; PrefStore.setFlag(context, "rem_vibration", it) }
        Rule()

        Column(
            Modifier.fillMaxWidth().background(SoftTile, RoundedCornerShape(24.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Label("Quiet hours", 17, weight = FontWeight.Medium)
            Label("Pause non-essential notifications during these hours.", 12, Muted)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(
                    Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) {
                        pickTime(quietFrom) { quietFrom = it; PrefStore.setNumber(context, "rem_quiet_from", it); Reminders.reschedule(context) }
                    }.heightIn(min = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Label("FROM", 12, Muted)
                    Label(clockText(quietFrom), 18, weight = FontWeight.Medium)
                }
                Column(
                    Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) {
                        pickTime(quietUntil) { quietUntil = it; PrefStore.setNumber(context, "rem_quiet_until", it); Reminders.reschedule(context) }
                    }.heightIn(min = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Label("UNTIL", 12, Muted)
                    Label(clockText(quietUntil), 18, weight = FontWeight.Medium)
                }
            }
        }

        PrefHeading("Pause reminders")
        PrefSelect(
            "Take a break", "Stops reminders for a while without changing your settings.",
            pauseOptions, if (isPaused) "" else "none", valueLabel = if (isPaused) pausedText else "Not paused"
        ) {
            val days = when (it) { "day" -> 1; "week" -> 7; else -> 0 }
            pausedUntil = if (days == 0) 0L else System.currentTimeMillis() + days * 86_400_000L
            PrefStore.setLong(context, "rem_paused_until", pausedUntil)
        }

        Label(
            "Reminders are gentle by design: at most one a day, never during quiet hours, and you can pause them any time. " +
                "For now only the daily learning reminder is sent. Revision, unfinished-lesson and practice reminders " +
                "will start once FORMA tracks that activity.",
            12, Muted
        )
    }
}
