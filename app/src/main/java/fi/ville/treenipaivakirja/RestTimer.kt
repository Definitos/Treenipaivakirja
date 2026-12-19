package fi.ville.treenipaivakirja

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Lepoajastin. Tila jaetaan käyttöliittymän ja palvelun kesken tämän olion kautta.
 * Varsinainen ajastus tapahtuu etualapalvelussa, jotta hälytys tulee myös näytön ollessa
 * pois päältä tai sovelluksen ollessa taustalla.
 */
object RestTimer {
    /** Lepoajan päättymishetki (System.currentTimeMillis), null = ei käynnissä. */
    val endAt = MutableStateFlow<Long?>(null)

    /** Lepoajan kokonaispituus millisekunteina (edistymispalkkia varten). */
    val total = MutableStateFlow(0L)

    fun start(context: Context, seconds: Int) {
        if (seconds <= 0) return
        val total = seconds * 1000L
        val end = System.currentTimeMillis() + total
        endAt.value = end
        this.total.value = total
        val i = Intent(context, RestTimerService::class.java)
            .setAction(RestTimerService.ACTION_START)
            .putExtra(RestTimerService.EXTRA_END, end)
            .putExtra(RestTimerService.EXTRA_TOTAL, total)
        ContextCompat.startForegroundService(context, i)
    }

    fun adjust(context: Context, deltaSeconds: Int) {
        if (endAt.value == null) return
        context.startService(
            Intent(context, RestTimerService::class.java)
                .setAction(RestTimerService.ACTION_ADD)
                .putExtra(RestTimerService.EXTRA_DELTA, deltaSeconds)
        )
    }

    fun stop(context: Context) {
        if (endAt.value == null) return
        endAt.value = null
        context.startService(Intent(context, RestTimerService::class.java).setAction(RestTimerService.ACTION_STOP))
    }
}

class RestTimerService : Service() {

    companion object {
        const val ACTION_START = "fi.ville.treenipaivakirja.rest.START"
        const val ACTION_ADD = "fi.ville.treenipaivakirja.rest.ADD"
        const val ACTION_STOP = "fi.ville.treenipaivakirja.rest.STOP"
        const val EXTRA_END = "end"
        const val EXTRA_TOTAL = "total"
        const val EXTRA_DELTA = "delta"

        private const val CHANNEL_TIMER = "rest_timer"
        private const val CHANNEL_DONE = "rest_done"
        private const val ID_TIMER = 41
        private const val ID_DONE = 42
    }

    private val handler = Handler(Looper.getMainLooper())
    private val finish = Runnable { onFinished() }
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_TIMER, getString(R.string.rest_channel_timer), NotificationManager.IMPORTANCE_LOW)
                .apply { setShowBadge(false) }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_DONE, getString(R.string.rest_channel_done), NotificationManager.IMPORTANCE_HIGH)
                .apply {
                    enableVibration(false) // värinä tehdään itse, jotta se toimii ilman ilmoituslupaakin
                    setShowBadge(false)
                }
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val end = intent.getLongExtra(EXTRA_END, 0L)
                val total = intent.getLongExtra(EXTRA_TOTAL, 0L)
                if (end <= System.currentTimeMillis()) {
                    // startForegroundService vaatii startForegroundin joka tapauksessa
                    goForeground(System.currentTimeMillis())
                    stopTimer()
                    return START_NOT_STICKY
                }
                RestTimer.endAt.value = end
                RestTimer.total.value = total
                goForeground(end)
                schedule(end)
            }
            ACTION_ADD -> {
                val end = RestTimer.endAt.value
                if (end == null) {
                    stopTimer()
                    return START_NOT_STICKY
                }
                val now = System.currentTimeMillis()
                val delta = intent.getIntExtra(EXTRA_DELTA, 15) * 1000L
                val newEnd = maxOf(now + 1000L, end + delta)
                RestTimer.total.value = maxOf(RestTimer.total.value + delta, newEnd - now)
                RestTimer.endAt.value = newEnd
                goForeground(newEnd)
                schedule(newEnd)
            }
            else -> stopTimer()
        }
        return START_NOT_STICKY
    }

    private fun goForeground(end: Long) {
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, ID_TIMER, timerNotification(end), type)
    }

    private fun schedule(end: Long) {
        handler.removeCallbacks(finish)
        val delay = (end - System.currentTimeMillis()).coerceAtLeast(0L)
        handler.postDelayed(finish, delay)
        // Pidä prosessori hereillä lepoajan loppuun asti, jotta hälytys ei viivästy näytön ollessa pois
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "treenipaivakirja:rest")
            .apply {
                setReferenceCounted(false)
                acquire(delay + 30_000L)
            }
    }

    private fun onFinished() {
        RestTimer.endAt.value = null
        alert()
        stopTimer()
    }

    private fun stopTimer() {
        handler.removeCallbacks(finish)
        RestTimer.endAt.value = null
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(finish)
        wakeLock?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }

    private fun alert() {
        getSystemService(Vibrator::class.java)?.takeIf { it.hasVibrator() }?.vibrate(
            VibrationEffect.createWaveform(longArrayOf(0, 400, 200, 400, 200, 700), -1)
        )
        val nmc = NotificationManagerCompat.from(this)
        if (nmc.areNotificationsEnabled()) {
            val n = NotificationCompat.Builder(this, CHANNEL_DONE)
                .setSmallIcon(R.drawable.ic_timer)
                .setContentTitle(getString(R.string.rest_done_title))
                .setContentText(getString(R.string.rest_done_body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setContentIntent(openAppIntent())
                .setAutoCancel(true)
                .setTimeoutAfter(20_000L)
                .build()
            runCatching { nmc.notify(ID_DONE, n) }
        } else {
            // Ei ilmoituslupaa: soita ilmoitusääni suoraan
            runCatching {
                RingtoneManager.getRingtone(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))?.play()
            }
        }
    }

    private fun timerNotification(end: Long): Notification =
        NotificationCompat.Builder(this, CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_timer)
            .setContentTitle(getString(R.string.rest))
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(end)
            .setShowWhen(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setContentIntent(openAppIntent())
            .addAction(0, getString(R.string.rest_plus15), serviceIntent(ACTION_ADD, 1) { putExtra(EXTRA_DELTA, 15) })
            .addAction(0, getString(R.string.rest_skip), serviceIntent(ACTION_STOP, 2) {})
            .build()

    private fun serviceIntent(action: String, code: Int, extras: Intent.() -> Unit): PendingIntent =
        PendingIntent.getService(
            this, code,
            Intent(this, RestTimerService::class.java).setAction(action).apply(extras),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    private fun openAppIntent(): PendingIntent {
        val launch = packageManager.getLaunchIntentForPackage(packageName)!!
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}
