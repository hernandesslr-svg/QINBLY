package app.qinbly.android

import android.content.Context
import java.io.File

/**
 * Guarda no aparelho a última resposta do servidor de cada tela (conversas, mensagens, notificações, comentários, perfis):
 * ao abrir a tela, o que já foi visto aparece na hora e a atualização chega por trás. Fica por conta e some ao sair da conta.
 */
internal object QinblyJsonStore {
    private const val MAX_CHARS = 600_000
    private const val MAX_FILES = 300

    private fun dir(context: Context): File = File(context.applicationContext.filesDir, "qinbly_json").also { it.mkdirs() }

    private fun file(context: Context, key: String): File {
        val name = java.security.MessageDigest.getInstance("SHA-1").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(dir(context), "$name.json")
    }

    fun put(context: Context, key: String, text: String) {
        try {
            if (text.length > MAX_CHARS) return
            val target = file(context, key)
            val tmp = File(target.path + ".tmp")
            tmp.writeText(text)
            tmp.renameTo(target)
            val all = dir(context).listFiles()?.filter { it.name.endsWith(".json") } ?: return
            if (all.size > MAX_FILES) all.sortedBy { it.lastModified() }.take(all.size - MAX_FILES).forEach { it.delete() }
        } catch (_: Exception) { }
    }

    fun get(context: Context, key: String): String? = try {
        file(context, key).takeIf { it.exists() }?.readText()
    } catch (_: Exception) { null }

    fun clear(context: Context) {
        try { dir(context).listFiles()?.forEach { it.delete() } } catch (_: Exception) { }
    }
}
