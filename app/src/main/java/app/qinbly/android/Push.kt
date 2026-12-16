package app.qinbly.android

import android.content.Context
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Push de verdade (FCM). O servidor manda só dados (sem texto pronto), o Google entrega no aparelho mesmo com o app fechado
 * e aqui o app monta o aviso com o mesmo visual de sempre. A consulta periódica continua como reserva.
 */
object QinblyPush {
    /** Pega o endereço do aparelho no Google e entrega ao servidor, ligado à conta que está logada. */
    fun register(ctx: Context) {
        try {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { fcm ->
                if (!fcm.isNullOrBlank()) send(ctx.applicationContext, fcm)
            }
        } catch (_: Throwable) { }
    }

    /** Ao sair da conta: o servidor para de mandar avisos dessa conta para este aparelho. */
    fun unregister(ctx: Context, accountToken: String?) {
        if (accountToken.isNullOrBlank()) return
        val app = ctx.applicationContext
        Thread {
            try {
                val fcm = app.getSharedPreferences("qinbly_push", Context.MODE_PRIVATE).getString("registered", null) ?: return@Thread
                QinblyApi.initialize(app)
                QinblyApi.unregisterPushToken(accountToken, fcm)
            } catch (_: Throwable) { }
        }.start()
    }

    internal fun send(ctx: Context, fcm: String) {
        Thread {
            try {
                val prefs = ctx.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE).byAccount()
                val token = prefs.getString("token", null)
                if (token.isNullOrBlank()) return@Thread
                QinblyApi.initialize(ctx)
                QinblyApi.registerPushToken(token, fcm)
                ctx.getSharedPreferences("qinbly_push", Context.MODE_PRIVATE).edit().putString("registered", fcm).apply()
            } catch (_: Throwable) { }
        }.start()
    }
}

class QinblyPushService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        QinblyPush.send(applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        try {
            val ctx = applicationContext
            val d = message.data
            val prefs = ctx.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE).byAccount()
            if (prefs.getString("token", null).isNullOrBlank() || !prefs.getBoolean("setting_notifications", true)) return
            // Com o app aberto quem avisa é o próprio app.
            if (QinblyNotifyWorker.isAppInForeground(ctx)) return
            val kind = d["kind"].orEmpty()
            val id = d["id"].orEmpty()
            val actor = d["actor"].orEmpty()
            val title = d["title"].orEmpty().ifBlank { "Qinbly" }
            val told = prefs.getStringSet("bg_notified", emptySet()).orEmpty().toMutableSet()
            if (kind == "message") {
                if (!prefs.getBoolean("setting_notice_messages", true)) return
                val key = "msg:" + actor + ":" + d["created_at"].orEmpty()
                if (key in told) return
                told += key
                qinblyNotify(ctx, title, d["body"].orEmpty().take(80).ifBlank { "Nova mensagem" }, key.hashCode(), "message", "", actor, d["avatar"].orEmpty())
            } else {
                if (!QinblyNotifyWorker.kindAllowed(prefs, kind)) return
                if (id.isNotBlank()) { if (id in told) return; told += id }
                qinblyNotify(ctx, title, d["body"].orEmpty().ifBlank { qinblyNotificationText(kind) }, (id.ifBlank { System.nanoTime().toString() }).hashCode(), kind, d["entity"].orEmpty(), actor, d["avatar"].orEmpty())
            }
            // Marca como já avisado para a consulta de reserva não repetir o mesmo aviso.
            prefs.edit().putStringSet("bg_notified", told.toList().takeLast(200).toSet()).apply()
        } catch (_: Throwable) { }
    }
}
