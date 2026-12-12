package app.qinbly.android

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Avisos com o app fechado, SEM aviso fixo na barra: um alarme do sistema acorda o app a cada ~30 segundos, o app consulta
 * as novidades (curtida, comentário, mensagem, seguidor...) e só aparece uma notificação quando tem novidade de verdade.
 * Para parar: desligar "Notificações" nas configurações do app.
 */
object QinblyNotifyService {
    private const val OLD_CHANNEL = "qinbly_background"
    private const val OLD_NOTIFICATION_ID = 7010
    internal const val POLL_MS = 30_000L

    internal fun pollIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(context, 7004, Intent(context, QinblyPollReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    internal fun cancelNext(context: Context) {
        try { (context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager).cancel(pollIntent(context)) } catch (_: Exception) { }
    }

    /** Alarme que acorda o celular (mesmo em soneca) para a próxima consulta. */
    internal fun scheduleNext(context: Context, delayMs: Long = POLL_MS) {
        try {
            val alarms = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
            alarms.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + delayMs, pollIntent(context))
        } catch (_: Exception) { }
    }

    /**
     * Liga as consultas em segundo plano. Sem conta logada ou com "Notificações" desligado, desliga tudo.
     * Também apaga o aviso fixo da versão antiga ("Recebendo seus avisos"), que não existe mais.
     */
    fun start(context: Context) {
        try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.cancel(OLD_NOTIFICATION_ID)
            if (android.os.Build.VERSION.SDK_INT >= 26) manager.deleteNotificationChannel(OLD_CHANNEL)
            val prefs = context.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE).byAccount()
            val token = prefs.getString("token", null)
            if (token.isNullOrBlank() || !prefs.getBoolean("setting_notifications", true)) cancelNext(context)
            else scheduleNext(context)
        } catch (_: Exception) { }
    }
}

/** Recebe o alarme: faz uma consulta rápida de novidades e agenda a próxima. Não deixa nenhum aviso fixo na barra. */
class QinblyPollReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val pending = goAsync()
        Thread {
            val power = app.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            val lock = power.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "qinbly:avisos").apply { setReferenceCounted(false) }
            try {
                lock.acquire(25_000L)
                val prefs = app.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE).byAccount()
                val token = prefs.getString("token", null)
                if (token.isNullOrBlank() || !prefs.getBoolean("setting_notifications", true)) {
                    QinblyNotifyService.cancelNext(app)
                } else {
                    try { QinblyNotifyWorker.pollOnce(app) } catch (_: Exception) { }
                    QinblyNotifyService.scheduleNext(app)
                }
            } catch (_: Exception) {
                QinblyNotifyService.scheduleNext(app)
            } finally {
                if (lock.isHeld) lock.release()
                pending.finish()
            }
        }.start()
    }
}

/** Religa as consultas quando o celular liga ou o app é atualizado. */
class QinblyBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        QinblyNotifyService.start(context)
    }
}
