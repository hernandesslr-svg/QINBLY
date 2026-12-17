package app.qinbly.teste

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

class UserPlaylist(val id: String, name: String, ids: List<String>) {
    var name by mutableStateOf(name)
    val tracks = mutableStateListOf<String>().apply { addAll(ids) }
}

// Tudo que o usuário faz no app (curtir, seguir, criar playlist...) fica salvo no aparelho.
class AppState(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("sonora", Context.MODE_PRIVATE)

    var name by mutableStateOf("João")
    var premium by mutableStateOf(false)
    var hadPremium by mutableStateOf(false)
    var plan by mutableStateOf("Mensal")
    var quality by mutableStateOf("Normal")
    var unread by mutableStateOf(3)

    val liked = mutableStateListOf<String>()
    val recents = mutableStateListOf<String>()
    val playlists = mutableStateListOf<UserPlaylist>()
    val savedPlaylists = mutableStateListOf<String>()
    val savedAlbums = mutableStateListOf<String>()
    val followed = mutableStateListOf<String>()
    val downloads = mutableStateListOf<String>()
    val searches = mutableStateListOf<String>()
    val likedPosts = mutableStateListOf<String>()
    val savedPosts = mutableStateListOf<String>()
    val comments = mutableStateMapOf<String, List<String>>()

    init { load() }

    private fun strings(a: JSONArray?): List<String> {
        val out = ArrayList<String>()
        if (a != null) for (i in 0 until a.length()) out.add(a.getString(i))
        return out
    }

    private fun load() {
        val raw = prefs.getString("data", null) ?: run {
            // Primeira vez: já começa seguindo dois artistas e com algumas músicas curtidas.
            followed.addAll(listOf("luna", "rafa"))
            liked.addAll(listOf("t0", "t28", "t24"))
            return
        }
        try {
            val o = JSONObject(raw)
            name = o.optString("name", "João")
            premium = o.optBoolean("premium")
            hadPremium = o.optBoolean("hadPremium")
            plan = o.optString("plan", "Mensal")
            quality = o.optString("quality", "Normal")
            unread = o.optInt("unread", 3)
            liked.addAll(strings(o.optJSONArray("liked")))
            recents.addAll(strings(o.optJSONArray("recents")))
            savedPlaylists.addAll(strings(o.optJSONArray("savedPlaylists")))
            savedAlbums.addAll(strings(o.optJSONArray("savedAlbums")))
            followed.addAll(strings(o.optJSONArray("followed")))
            downloads.addAll(strings(o.optJSONArray("downloads")))
            searches.addAll(strings(o.optJSONArray("searches")))
            likedPosts.addAll(strings(o.optJSONArray("likedPosts")))
            savedPosts.addAll(strings(o.optJSONArray("savedPosts")))
            val pls = o.optJSONArray("playlists")
            if (pls != null) for (i in 0 until pls.length()) {
                val p = pls.getJSONObject(i)
                playlists.add(UserPlaylist(p.getString("id"), p.getString("name"), strings(p.optJSONArray("tracks"))))
            }
            val cm = o.optJSONObject("comments")
            if (cm != null) for (k in cm.keys()) comments[k] = strings(cm.optJSONArray(k))
        } catch (_: Exception) { }
    }

    fun save() {
        val o = JSONObject()
        o.put("name", name)
        o.put("premium", premium)
        o.put("hadPremium", hadPremium)
        o.put("plan", plan)
        o.put("quality", quality)
        o.put("unread", unread)
        o.put("liked", JSONArray(liked.toList()))
        o.put("recents", JSONArray(recents.toList()))
        o.put("savedPlaylists", JSONArray(savedPlaylists.toList()))
        o.put("savedAlbums", JSONArray(savedAlbums.toList()))
        o.put("followed", JSONArray(followed.toList()))
        o.put("downloads", JSONArray(downloads.toList()))
        o.put("searches", JSONArray(searches.toList()))
        o.put("likedPosts", JSONArray(likedPosts.toList()))
        o.put("savedPosts", JSONArray(savedPosts.toList()))
        val pls = JSONArray()
        playlists.forEach { p ->
            val po = JSONObject()
            po.put("id", p.id)
            po.put("name", p.name)
            po.put("tracks", JSONArray(p.tracks.toList()))
            pls.put(po)
        }
        o.put("playlists", pls)
        val cm = JSONObject()
        comments.forEach { (k, v) -> cm.put(k, JSONArray(v)) }
        o.put("comments", cm)
        prefs.edit().putString("data", o.toString()).apply()
    }

    fun reset() {
        name = "João"; premium = false; plan = "Mensal"; quality = "Normal"; unread = 3
        liked.clear(); recents.clear(); playlists.clear(); savedPlaylists.clear(); savedAlbums.clear()
        followed.clear(); downloads.clear(); searches.clear(); likedPosts.clear(); savedPosts.clear(); comments.clear()
        followed.addAll(listOf("luna", "rafa"))
        liked.addAll(listOf("t0", "t28", "t24"))
        save()
    }

    // Liga/desliga um item de uma lista e salva. Devolve true se ficou ligado.
    fun toggle(list: MutableList<String>, id: String, front: Boolean = true): Boolean {
        val on: Boolean
        if (list.contains(id)) { list.remove(id); on = false } else { if (front) list.add(0, id) else list.add(id); on = true }
        save()
        return on
    }

    fun isLiked(id: String) = liked.contains(id)

    fun addRecent(id: String) {
        recents.remove(id)
        recents.add(0, id)
        while (recents.size > 20) recents.removeAt(recents.lastIndex)
        save()
    }

    fun addSearch(q: String) {
        val t = q.trim()
        if (t.length < 2) return
        searches.remove(t)
        searches.add(0, t)
        while (searches.size > 8) searches.removeAt(searches.lastIndex)
        save()
    }

    fun newPlaylist(name: String, first: String? = null): UserPlaylist {
        val p = UserPlaylist("u" + System.currentTimeMillis(), name.trim().ifBlank { "Minha playlist" }, if (first != null) listOf(first) else emptyList())
        playlists.add(0, p)
        save()
        return p
    }

    fun userPlaylist(id: String): UserPlaylist? = playlists.firstOrNull { it.id == id }
}

// Controle de reprodução: fila, embaralhar, repetir, anúncios do plano grátis.
class Player(private val app: AppState) {
    val queue = androidx.compose.runtime.mutableStateListOf<String>()
    var index by mutableStateOf(-1)
    var playing by mutableStateOf(false)
    var pos by mutableStateOf(0f)
    var shuffle by mutableStateOf(false)
    var repeat by mutableStateOf(0)
    var adLeft by mutableStateOf(0f)
    private var changes = 0
    private val engine = AudioEngine()

    val current: Track? get() = queue.getOrNull(index)?.let { Catalog.track(it) }

    fun playList(ids: List<String>, start: Int = 0, shuffleOn: Boolean = false) {
        val list = ids.filter { Catalog.track(it) != null }
        if (list.isEmpty()) return
        queue.clear()
        if (shuffleOn) {
            queue.addAll(list.shuffled())
            shuffle = true
            startAt(0)
        } else {
            queue.addAll(list)
            startAt(start.coerceIn(0, list.size - 1))
        }
    }

    private fun startAt(i: Int) {
        index = i
        pos = 0f
        val t = current ?: return
        engine.load(t.seed, 0f)
        if (!t.live) app.addRecent(t.id)
        changes++
        if (!app.premium && !t.live && changes % 4 == 0) {
            adLeft = 5f
            playing = true
            engine.setPlaying(false)
        } else {
            adLeft = 0f
            playing = true
            engine.setPlaying(true)
        }
    }

    fun toggle() {
        if (current == null) return
        playing = !playing
        engine.setPlaying(playing && adLeft <= 0f)
    }

    fun next(auto: Boolean = false) {
        if (queue.isEmpty()) return
        if (auto && repeat == 2) { startAt(index); return }
        var n = if (shuffle && queue.size > 1) {
            var r = (0 until queue.size).random()
            while (r == index) r = (0 until queue.size).random()
            r
        } else index + 1
        if (n >= queue.size) {
            if (repeat == 1 || !auto) n = 0 else {
                playing = false
                pos = 0f
                engine.setPlaying(false)
                engine.seekTo(0f)
                return
            }
        }
        startAt(n)
    }

    fun prev() {
        if (queue.isEmpty()) return
        if (pos > 3f) { seek(0f); return }
        startAt(if (index > 0) index - 1 else 0)
    }

    fun seek(sec: Float) {
        pos = sec
        engine.seekTo(sec)
    }

    fun addNext(id: String) {
        if (queue.isEmpty()) { playList(listOf(id)); return }
        queue.add(index + 1, id)
    }

    fun addToQueue(id: String) {
        if (queue.isEmpty()) { playList(listOf(id)); return }
        queue.add(id)
    }

    // Deixa uma música pronta no mini player, sem tocar.
    fun preload(id: String) {
        val t = Catalog.track(id) ?: return
        if (queue.isNotEmpty()) return
        queue.add(id)
        index = 0
        pos = 0f
        playing = false
        engine.load(t.seed, 0f)
    }

    fun playAt(i: Int) { if (i in 0 until queue.size) startAt(i) }

    fun removeAt(i: Int) {
        if (i !in 0 until queue.size || i == index) return
        queue.removeAt(i)
        if (i < index) index--
    }

    fun skipAd() {
        if (adLeft > 0f) {
            adLeft = 0f
            engine.setPlaying(playing)
        }
    }

    // Chamado a cada 250 ms pela tela principal.
    fun tick(dt: Float) {
        if (adLeft > 0f) {
            adLeft -= dt
            if (adLeft <= 0f) { adLeft = 0f; engine.setPlaying(playing) }
            return
        }
        if (!playing) return
        pos = engine.positionSec()
        val t = current ?: return
        if (!t.live && pos >= t.dur) next(true)
    }

    fun release() = engine.release()
}
