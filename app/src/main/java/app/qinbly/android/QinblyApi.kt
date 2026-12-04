package app.qinbly.android

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Cliente HTTP mínimo para a API QINBLY. Nunca usa senha local como autenticação. */
/** Palavras ocultas (Configurações > Conteúdo): comentários que tiverem alguma delas não aparecem. */
object QinblyHidden {
    @Volatile private var source: android.content.SharedPreferences? = null
    /** Sempre da conta que está aberta agora (a sessão separa "hidden_words" por usuário). */
    val words: List<String>
        get() = source?.getString("hidden_words", "").orEmpty().split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
    fun load(prefs: android.content.SharedPreferences) { source = prefs }
    fun matches(text: String): Boolean {
        val w = words
        if (w.isEmpty()) return false
        val t = text.lowercase()
        return w.any { t.contains(it) }
    }
}

object QinblyApi {
    @Volatile private var applicationContext: Context? = null
    private val refreshLock = Any()

    fun initialize(context: Context) {
        applicationContext = context.applicationContext
    }

    /** Token da sessão atual. Leituras públicas o enviam sempre, para o servidor devolver curtidas/seguindo do usuário e aplicar bloqueios. */
    private fun storedAccessToken(): String? =
        applicationContext?.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE)?.byAccount()?.getString("token", null)?.takeIf { it.isNotBlank() }

    data class AuthResult(val username: String, val token: String, val refreshToken: String)

    fun authenticateWithGoogle(idToken: String): AuthResult {
        require(idToken.isNotBlank() && idToken.length <= 10000) { "Credencial Google inválida." }
        val response = request("POST", "/api/auth/google", JSONObject().put("idToken", idToken))
        val user = response.optJSONObject("user") ?: throw IllegalStateException("Resposta inválida do servidor.")
        val token = response.optString("token")
        val name = user.optString("username")
        if (token.isBlank() || name.isBlank()) throw IllegalStateException("O servidor não retornou uma sessão válida.")
        return AuthResult(name, token, response.optString("refreshToken"))
    }

    fun authenticate(register: Boolean, username: String, email: String, password: String): AuthResult {
        val typed = email.trim().lowercase()
        // Sem "@" a pessoa digitou o nome de usuário: o servidor acha o e-mail da conta (ele não volta para o app).
        val byUsername = !register && !typed.contains("@")
        val path = if (register) "/api/auth/register" else if (byUsername) "/signin/username" else "/api/auth/login"
        val payload = if (byUsername) JSONObject().put("username", typed.removePrefix("@")).put("password", password)
            else JSONObject().put("email", typed).put("password", password)
        if (register) payload.put("username", username.trim().lowercase())
        val response = request("POST", path, payload)
        val user = response.optJSONObject("user") ?: throw IllegalStateException("Resposta inválida do servidor.")
        val token = response.optString("token")
        val name = user.optString("username")
        if (token.isBlank() || name.isBlank()) throw IllegalStateException("O servidor não retornou uma sessão válida.")
        return AuthResult(name, token, response.optString("refreshToken"))
    }

    fun refreshSession(refreshToken: String): JSONObject {
        require(refreshToken.isNotBlank()) { "Sua sessão precisa ser renovada. Entre novamente na conta uma vez." }
        return request("POST", "/api/auth/refresh", JSONObject().put("refreshToken", refreshToken))
    }

    fun updateProfile(token: String, username: String, displayName: String, bio: String): JSONObject =
        request("PATCH", "/api/users/me",
            JSONObject().put("username", username.trim().lowercase())
                .put("displayName", displayName.trim()).put("bio", bio.trim()), token)

    /** true se o @usuário está livre (a rota é pública). */
    fun isUsernameAvailable(username: String): Boolean =
        request("GET", "/api/users/username-available?u=" + java.net.URLEncoder.encode(username.trim().lowercase(), "UTF-8")).optBoolean("available", false)

    /** Estado do selo: {verified, request:{status: pending|approved|rejected, review_note}}. */
    fun getVerificationStatus(token: String): JSONObject = request("GET", "/verify/status", null, token)

    fun requestVerification(token: String, reason: String): JSONObject =
        request("POST", "/verify/request", JSONObject().put("reason", reason.trim()), token)

    fun getNavigationAppearance(): JSONObject = request("GET", "/api/ui/navigation")

    fun getMyProfile(token: String): JSONObject = request("GET", "/api/auth/me", null, token)

    fun exportMyData(token: String): JSONObject = request("GET", "/api/users/me/export", null, token)

    fun uploadProfileImage(context: Context, token: String, uri: Uri, category: String): String {
        require(category == "avatar" || category == "cover" || category == "cover_original") { "Tipo de imagem de perfil inválido." }
        val contentType = (context.contentResolver.getType(uri) ?: "image/jpeg").lowercase()
        require(contentType in setOf("image/jpeg", "image/png", "image/webp")) { "Escolha uma imagem JPG, PNG ou WebP." }
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(64 * 1024)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= 25 * 1024 * 1024) { "A imagem deve ter até 25 MB." }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: throw IllegalStateException("Não foi possível ler a imagem selecionada.")
        require(bytes.isNotEmpty()) { "A imagem selecionada está vazia." }
        val prefs = context.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE).byAccount()
        val storedRefreshToken = prefs.getString("refresh_token", null).orEmpty()
        var activeToken = token
        if (storedRefreshToken.isBlank()) {
            // Nunca tenta upload com access token antigo sem credencial de renovação.
            prefs.edit().remove("token").apply()
            try {
                val currentUsername = prefs.getString("username", "").orEmpty()
                val accounts = org.json.JSONArray(prefs.getString("qinbly_accounts", "[]") ?: "[]")
                for (i in 0 until accounts.length()) {
                    val account = accounts.optJSONObject(i) ?: continue
                    if (account.optString("username").equals(currentUsername, true)) {
                        account.remove("token")
                        account.remove("refreshToken")
                    }
                }
                prefs.edit().putString("qinbly_accounts", accounts.toString()).apply()
            } catch (_: Exception) { }
            throw IllegalStateException("Esta conta não tem um token de renovação válido. Entre novamente com o Google para gerar uma sessão nova e depois salve a foto.")
        }
        if (storedRefreshToken.isNotBlank()) {
            // Aceita tanto o formato da API QINBLY (token/refreshToken) quanto
            // o formato padrão do Supabase Auth (access_token/refresh_token).
            val refreshed = try {
                refreshSession(storedRefreshToken)
            } catch (e: Exception) {
                // O refresh token foi recusado: descarta as credenciais antigas desta conta
                // para que o próximo login gere uma sessão nova, em vez de reutilizar JWT vencido.
                prefs.edit().remove("token").remove("refresh_token").apply()
                try {
                    val currentUsername = prefs.getString("username", "").orEmpty()
                    val accounts = org.json.JSONArray(prefs.getString("qinbly_accounts", "[]") ?: "[]")
                    for (i in 0 until accounts.length()) {
                        val account = accounts.optJSONObject(i) ?: continue
                        if (account.optString("username").equals(currentUsername, true)) {
                            account.remove("token")
                            account.remove("refreshToken")
                        }
                    }
                    prefs.edit().putString("qinbly_accounts", accounts.toString()).apply()
                } catch (_: Exception) { }
                throw IllegalStateException(
                    "A sessão antiga foi descartada porque o servidor recusou a renovação. Entre novamente com o Google para criar uma sessão nova antes de salvar a foto."
                )
            }
            activeToken = refreshed.optString("token")
                .ifBlank { refreshed.optString("access_token") }
                .ifBlank { refreshed.optString("accessToken") }
            if (activeToken.isBlank()) {
                throw IllegalStateException("O servidor não retornou um token válido ao renovar a sessão.")
            }
            val nextRefreshToken = refreshed.optString("refreshToken")
                .ifBlank { refreshed.optString("refresh_token") }
                .ifBlank { storedRefreshToken }
            prefs.edit().putString("token", activeToken).putString("refresh_token", nextRefreshToken).apply()
            try {
                val currentUsername = prefs.getString("username", "").orEmpty()
                val accounts = org.json.JSONArray(prefs.getString("qinbly_accounts", "[]") ?: "[]")
                for (i in 0 until accounts.length()) {
                    val account = accounts.optJSONObject(i) ?: continue
                    if (account.optString("username").equals(currentUsername, true)) {
                        account.put("token", activeToken).put("refreshToken", nextRefreshToken)
                    }
                }
                prefs.edit().putString("qinbly_accounts", accounts.toString()).apply()
            } catch (_: Exception) { }
        }
        val fileName = "profile-${category}-${System.currentTimeMillis()}." + when (contentType) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
        val upload = request("POST", "/api/files/upload-url",
            JSONObject().put("fileName", fileName).put("contentType", contentType)
                .put("sizeBytes", bytes.size).put("category", category), activeToken)
        val file = upload.optJSONObject("file") ?: throw IllegalStateException("O servidor não reservou a imagem.")
        val fileId = file.optString("id")
        val uploadUrl = upload.optString("uploadUrl")
        if (fileId.isBlank() || uploadUrl.isBlank()) throw IllegalStateException("Resposta de upload inválida.")
        val connection = (URL(uploadUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "PUT"
            connectTimeout = 20000
            readTimeout = 60000
            doOutput = true
            setRequestProperty("Content-Type", contentType)
            setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            setRequestProperty("Authorization", "Bearer $activeToken")
            setFixedLengthStreamingMode(bytes.size)
        }
        try {
            connection.outputStream.use { it.write(bytes) }
            val status = connection.responseCode
            if (status !in 200..299) {
                val detail = try {
                    (if (status >= 400) connection.errorStream else connection.inputStream)
                        ?.bufferedReader()?.use { it.readText() }.orEmpty()
                } catch (_: Exception) { "" }
                throw IllegalStateException("Upload da imagem recusado (HTTP $status): " + detail.ifBlank { connection.responseMessage ?: "sem detalhes do servidor" })
            }
        } finally {
            connection.disconnect()
        }
        request("POST", "/api/files/$fileId/complete", JSONObject(), activeToken)
        request("PATCH", "/api/users/me/$category", JSONObject().put("fileId", fileId), activeToken)
        val user = request("GET", "/api/auth/me", null, activeToken).optJSONObject("user")
        return user?.optString(when (category) { "cover" -> "coverUrl"; "cover_original" -> "originalCoverUrl"; else -> "avatarUrl" }).orEmpty()
    }

    data class PostSummary(
        val id: String, val caption: String, val mediaUrl: String, val mediaType: String,
        val username: String, val displayName: String, val likes: Int, val comments: Int,
        val avatarUrl: String = "", val likedByMe: Boolean = false, val isFollowing: Boolean = false,
        val createdAt: String = "", val mediaUrls: List<String> = emptyList(), val pollOptions: List<String> = emptyList(),
        val pollVotes: List<Int> = emptyList(), val myPollVote: Int = -1,
        val audioId: String = "", val audioTitle: String = "", val audioArtist: String = "",
        val authorId: String = "",
        val savedByMe: Boolean = false, val repostedByMe: Boolean = false, val reposts: Int = 0,
        val pinned: Boolean = false, val archived: Boolean = false,
        val taggedUsers: List<String> = emptyList(),
        val verified: Boolean = false,
        /** Música escolhida no post (vem escondida no fim da legenda e é separada aqui). */
        val musicTitle: String = "", val musicArtist: String = "", val musicUrl: String = "",
        /** Fundo colorido da publicação de texto (0 = sem fundo, 1..6 = cor da paleta). */
        val textBg: Int = 0,
        /** Só preenchido na sua própria publicação agendada ainda não publicada (data ISO). */
        val scheduledAt: String = "",
        /** Cidade de quem postou (só preenchida no Perto de mim). */
        val authorCity: String = "",
        /** Preenchido quando o post aparece no feed porque alguém que você segue repostou. */
        val repostedByUsername: String = "", val repostedByName: String = "", val repostedByAvatar: String = "", val repostedAt: String = ""
    )

    /** Converte uma publicação do JSON da API. `fallback` (dono do perfil) preenche o autor quando a lista não o traz. */
    private fun parsePost(post: JSONObject, fallback: JSONObject? = null): PostSummary {
        val author = post.optJSONObject("author") ?: JSONObject()
        val (cleanCaption, music) = qinblySplitMusic(post.optString("caption"))
        return PostSummary(
        musicTitle = music?.title.orEmpty(), musicArtist = music?.artist.orEmpty(), musicUrl = music?.url.orEmpty(),
        textBg = post.optInt("textBg", 0),
        scheduledAt = post.optString("scheduledAt"),
        verified = author.optBoolean("verified", fallback?.optBoolean("verified") ?: false),
        authorId = author.optString("id").ifBlank { fallback?.optString("id").orEmpty() },
        id = post.optString("id"),
        caption = cleanCaption,
        mediaUrl = post.optString("mediaUrl"),
        mediaType = post.optString("mediaType"),
        username = author.optString("username").ifBlank { fallback?.optString("username").orEmpty() },
        displayName = author.optString("displayName", author.optString("display_name")).ifBlank { fallback?.optString("displayName").orEmpty() },
        likes = post.optInt("likes"),
        comments = post.optInt("comments"),
        avatarUrl = author.optString("avatarUrl", author.optString("avatar_url")).ifBlank { fallback?.optString("avatarUrl").orEmpty() },
        likedByMe = post.optBoolean("likedByMe"),
        savedByMe = post.optBoolean("savedByMe"),
        repostedByMe = post.optBoolean("repostedByMe"),
        reposts = post.optInt("reposts"),
        pinned = post.optBoolean("pinned"),
        archived = post.optBoolean("archived"),
        isFollowing = post.optBoolean("isFollowing"),
        createdAt = post.optString("createdAt", post.optString("created_at")),
        audioId = post.optString("audioId", post.optString("audio_id")).ifBlank { post.optJSONObject("audio")?.optString("id").orEmpty() },
        audioTitle = post.optString("audioTitle", post.optString("audio_title")).ifBlank { post.optJSONObject("audio")?.optString("title").orEmpty() },
        audioArtist = post.optString("audioArtist", post.optString("audio_artist")).ifBlank { post.optJSONObject("audio")?.optString("artist").orEmpty() },
        mediaUrls = post.optJSONArray("mediaUrls")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList(),
        pollOptions = post.optJSONArray("pollOptions")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList(),
        pollVotes = post.optJSONArray("pollOptions")?.let { a -> List(a.length()) { i ->
            val counts = post.optJSONArray("pollVotes") ?: org.json.JSONArray()
            (0 until counts.length()).mapNotNull { counts.optJSONObject(it) }.firstOrNull { it.optInt("optionIndex") == i }?.optInt("votes") ?: 0
        } } ?: emptyList(),
        myPollVote = post.optInt("myPollVote", -1),
        taggedUsers = post.optJSONArray("taggedUsers")?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() } } ?: emptyList(),
        repostedByUsername = post.optJSONObject("repostedBy")?.optString("username").orEmpty(),
        repostedByName = post.optJSONObject("repostedBy")?.optString("displayName").orEmpty(),
        repostedByAvatar = post.optJSONObject("repostedBy")?.optString("avatarUrl").orEmpty(),
        repostedAt = post.optString("repostedAt")
            )
    }

    /** Publicações de um array JSON (feed ou perfil). */
    fun parsePosts(array: org.json.JSONArray?, fallback: JSONObject? = null): List<PostSummary> {
        val posts = array ?: org.json.JSONArray()
        return (0 until posts.length()).mapNotNull { index -> posts.optJSONObject(index)?.let { parsePost(it, fallback) } }
    }

    fun getPosts(token: String? = null): List<PostSummary> {
        // request() já renova o token vencido antes de enviar; não precisa gastar uma ida ao servidor só para confirmar a sessão.
        val active = token ?: storedAccessToken()
        val response = request("GET", "/api/posts?limit=30", null, active)
        val result = parsePosts(response.optJSONArray("posts"))
        applicationContext?.let { cachePosts(it, response.optJSONArray("posts")) }
        return result
    }

    /** Cache local para abrir o feed na hora (e offline); o servidor continua sendo a fonte oficial. Guarda o JSON completo. */
    fun getCachedPosts(context: Context): List<PostSummary> {
        return try {
            val raw = context.getSharedPreferences("qbly_local_cache", Context.MODE_PRIVATE)
                .getString("feed_posts_v2", null) ?: return emptyList()
            parsePosts(org.json.JSONArray(raw))
        } catch (_: Exception) { emptyList() }
    }

    private fun cachePosts(context: Context, posts: org.json.JSONArray?) {
        try {
            if (posts == null) return
            context.getSharedPreferences("qbly_local_cache", Context.MODE_PRIVATE)
                .edit().putString("feed_posts_v2", posts.toString()).apply()
        } catch (_: Exception) { /* Cache failure must never block the feed. */ }
    }

    fun createTextPost(token: String, caption: String, visibility: String = "public", tagged: List<String> = emptyList(), textBg: Int = 0, scheduledAt: String = ""): JSONObject {
        // 1..6 = fundos da paleta; a partir de 16777216 é cor livre (16777216 + RGB), gravada logo após criar a publicação.
        val custom = textBg >= 16777216
        val created = request("POST", "/api/posts", JSONObject().put("caption", caption.trim()).put("mediaType", "text").put("visibility", visibility).put("taggedUsernames", org.json.JSONArray(tagged)).put("textBg", if (custom) 1 else textBg)
            .also { if (scheduledAt.isNotBlank()) it.put("scheduledAt", scheduledAt) }, token)
        if (custom) {
            try {
                val postId = created.optJSONObject("post")?.optString("id").orEmpty()
                if (postId.isNotBlank()) restCall(token, "PATCH", "posts?id=eq.$postId", JSONObject().put("text_bg", textBg).toString(), "return=minimal")
            } catch (_: Exception) { /* fica com o fundo 1 da paleta se não conseguir gravar a cor */ }
        }
        return created
    }

    fun createPollPost(token: String, question: String, options: List<String>, durationHours: Int = 24, multipleAnswers: Boolean = false, showResultsAfterVote: Boolean = true): JSONObject =
        request("POST", "/api/posts", JSONObject().put("caption", question.trim())
            .put("mediaType", "poll").put("pollOptions", org.json.JSONArray(options))
            .put("durationHours", durationHours).put("multipleAnswers", multipleAnswers)
            .put("showResultsAfterVote", showResultsAfterVote), token)

    fun votePoll(token: String, postId: String, optionIndex: Int): JSONObject =
        request("POST", "/api/posts/${postId}/vote", JSONObject().put("optionIndex", optionIndex), token)

    fun createMediaPost(token: String, caption: String, fileId: String, mediaType: String, visibility: String = "public", tagged: List<String> = emptyList(), scheduledAt: String = ""): JSONObject =
        request("POST", "/api/posts", JSONObject().put("caption", caption.trim())
            .put("mediaFileId", fileId).put("mediaType", mediaType).put("visibility", visibility).put("taggedUsernames", org.json.JSONArray(tagged))
            .also { if (scheduledAt.isNotBlank()) it.put("scheduledAt", scheduledAt) }, token)

    fun createPhotoAlbum(token: String, caption: String, fileIds: List<String>, visibility: String = "public", tagged: List<String> = emptyList(), scheduledAt: String = ""): JSONObject {
        require(fileIds.size in 1..10) { "Selecione de 1 a 10 fotos." }
        return request("POST", "/api/posts", JSONObject().put("caption", caption.trim())
            .put("mediaType", "image").put("mediaFileId", fileIds.first())
            .put("mediaFileIds", org.json.JSONArray(fileIds)).put("visibility", visibility).put("taggedUsernames", org.json.JSONArray(tagged))
            .also { if (scheduledAt.isNotBlank()) it.put("scheduledAt", scheduledAt) }, token)
    }

    fun uploadPostMedia(context: Context, tokenIn: String, uri: Uri, fileName: String, contentType: String, sizeBytes: Long, category: String = "post_media"): String {
        require(sizeBytes in 1..(100L * 1024L * 1024L)) { "O arquivo está vazio ou ultrapassa 100 MB." }
        val token = freshToken(tokenIn)
        val requestBody = JSONObject().put("fileName", fileName).put("contentType", contentType)
            .put("sizeBytes", sizeBytes).put("category", category)
        val upload = request("POST", "/api/files/upload-url", requestBody, token)
        val file = upload.optJSONObject("file") ?: throw IllegalStateException("O servidor não reservou o arquivo.")
        val fileId = file.optString("id")
        val uploadUrl = upload.optString("uploadUrl")
        if (fileId.isBlank() || uploadUrl.isBlank()) throw IllegalStateException("Resposta de upload inválida.")
        val connection = (URL(uploadUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "PUT"
            connectTimeout = 20000
            readTimeout = 60000
            doOutput = true
            setRequestProperty("Content-Type", contentType)
            setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            setRequestProperty("Authorization", "Bearer $token")
            setFixedLengthStreamingMode(sizeBytes)
        }
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Não foi possível ler o arquivo selecionado.")
            input.use { source -> connection.outputStream.use { output -> source.copyTo(output, 64 * 1024) } }
            val status = connection.responseCode
            if (status !in 200..299) throw IllegalStateException("Falha no envio da mídia (HTTP $status).")
        } finally {
            connection.disconnect()
        }
        request("POST", "/api/files/" + fileId + "/complete", JSONObject(), token)
        return fileId
    }

    /** Edita a legenda de uma publicação própria. */
    fun editPost(token: String, postId: String, caption: String): String {
        val r = request("PATCH", "/api/posts/" + postId, JSONObject().put("caption", caption), token)
        return r.optString("caption", caption)
    }

    /** Edição completa: legenda e, opcionalmente, troca ou remoção da mídia. Retorna a publicação atualizada. */
    fun editPostFull(token: String, postId: String, caption: String, newMediaFileId: String? = null, newMediaType: String? = null, removeMedia: Boolean = false): PostSummary {
        val body = JSONObject().put("caption", caption)
        if (!newMediaFileId.isNullOrBlank()) body.put("mediaFileId", newMediaFileId).put("mediaType", newMediaType ?: "image")
        else if (removeMedia) body.put("removeMedia", true)
        request("PATCH", "/api/posts/" + postId, body, token)
        return getPost(postId)
    }

    fun deletePost(token: String, postId: String) {
        request("DELETE", "/api/posts/" + postId, JSONObject(), token)
        forgetCachedPost(postId)
    }

    /** Publicação apagada não pode reaparecer ao abrir o app sem internet: tira também da cópia guardada no aparelho. */
    private fun forgetCachedPost(postId: String) {
        val ctx = applicationContext ?: return
        try {
            val sp = ctx.getSharedPreferences("qbly_local_cache", Context.MODE_PRIVATE)
            val raw = sp.getString("feed_posts_v2", null) ?: return
            val arr = org.json.JSONArray(raw)
            val out = org.json.JSONArray()
            for (i in 0 until arr.length()) { if (arr.optJSONObject(i)?.optString("id") != postId) out.put(arr.get(i)) }
            sp.edit().putString("feed_posts_v2", out.toString()).apply()
        } catch (_: Exception) { }
    }

    // ---- Comunidade: bloquear, denunciar, excluir conta ----
    data class BlockedUser(val id: String, val username: String, val displayName: String)

    /** Alterna o bloqueio. Retorna true se o usuário ficou bloqueado, false se foi desbloqueado. */
    fun toggleBlock(token: String, userId: String): Boolean =
        request("POST", "/api/users/" + userId + "/block", JSONObject(), token).optBoolean("blocked")

    private fun userIdOf(username: String, token: String): String {
        val profile = getPublicProfile(username, token)
        val id = (profile.optJSONObject("user") ?: profile).optString("id")
        if (id.isBlank()) throw IllegalStateException("Não foi possível localizar este perfil.")
        return id
    }

    fun blockByUsername(token: String, username: String): Boolean = toggleBlock(token, userIdOf(username, token))

    fun muteByUsername(token: String, username: String): Boolean = toggleMute(token, userIdOf(username, token))

    fun toggleMute(token: String, userId: String): Boolean =
        request("POST", "/api/users/" + userId + "/mute", JSONObject(), token).optBoolean("muted")

    fun getMutedUsers(token: String): List<BlockedUser> {
        val list = request("GET", "/api/users/me/mutes", null, token).optJSONArray("mutes") ?: org.json.JSONArray()
        return (0 until list.length()).mapNotNull { index ->
            val b = list.optJSONObject(index) ?: return@mapNotNull null
            BlockedUser(b.optString("id"), b.optString("username"), b.optString("displayName"))
        }
    }

    fun getBlockedUsers(token: String): List<BlockedUser> {
        val blocks = request("GET", "/api/users/me/blocks", null, token).optJSONArray("blocks") ?: org.json.JSONArray()
        return (0 until blocks.length()).mapNotNull { index ->
            val b = blocks.optJSONObject(index) ?: return@mapNotNull null
            BlockedUser(b.optString("id"), b.optString("username"), b.optString("displayName"))
        }
    }

    /** targetType: post, comment, user ou message. reason: spam, harassment, hate, violence, sexual, minor_safety, self_harm, illegal ou other. */
    /** Story de texto: grava direto na tabela (a política de segurança confere que o story é de quem está logado). */
    fun createTextStory(token: String, userId: String, encodedCaption: String) {
        val exp = java.time.Instant.now().plusSeconds(24 * 3600).toString()
        restCall(token, "POST", "stories", JSONObject().put("user_id", userId).put("media_path", "text").put("media_type", "text").put("caption", encodedCaption).put("expires_at", exp).toString(), "return=minimal")
    }

    fun getStoryComments(token: String, storyId: String): List<StoryComment> {
        val arr = org.json.JSONArray(restCall(token, "GET", "story_comments?story_id=eq.$storyId&select=id,body,created_at,kind,profiles(username,display_name)&order=created_at.asc&limit=200"))
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i); val p = o.optJSONObject("profiles")
            StoryComment(o.getString("id"), o.getString("body"), p?.optString("username").orEmpty(), p?.optString("display_name").orEmpty(), o.optString("created_at"), o.optString("kind", "comment"))
        }
    }

    fun addStoryComment(token: String, storyId: String, userId: String, body: String, kind: String = "comment", audioB64: String? = null) {
        val o = JSONObject().put("story_id", storyId).put("user_id", userId).put("body", body).put("kind", kind)
        if (audioB64 != null) o.put("audio_b64", audioB64)
        restCall(token, "POST", "story_comments", o.toString(), "return=minimal")
    }

    /** Acesso direto às tabelas (PostgREST); a segurança é feita pelas políticas do banco. */
    fun rest(token: String, method: String, path: String, body: String? = null, prefer: String? = null): String = restCall(token, method, path, body, prefer)

    /** ID do usuário logado: vem do próprio token (campo "sub"), sem depender de outra tela ter salvo antes. */
    fun userIdFromToken(token: String?): String? {
        if (token.isNullOrBlank()) return null
        return try {
            val part = token.split(".").getOrNull(1) ?: return null
            val json = String(android.util.Base64.decode(part, android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP), Charsets.UTF_8)
            JSONObject(json).optString("sub").ifBlank { null }
        } catch (_: Exception) { null }
    }

    /** Usuário logado: token primeiro (sempre certo), depois o que estiver salvo. */
    fun currentUserId(prefs: android.content.SharedPreferences): String? {
        val fromToken = userIdFromToken(prefs.getString("token", null))
        if (fromToken != null) {
            if (prefs.getString("user_id", null) != fromToken) prefs.edit().putString("user_id", fromToken).apply()
            return fromToken
        }
        return prefs.getString("user_id", null)?.ifBlank { null }
    }

    // ───────── Cópia no celular das últimas respostas (leitura) ─────────
    // Quando o servidor recusa (402, 429, 5xx) ou a internet cai, as telas mostram a última cópia salva
    // em vez de ficarem vazias. Só vale para leituras (GET); publicar, curtir e seguir continuam exigindo o servidor.
    private fun cacheFile(key: String): java.io.File? {
        val ctx = applicationContext ?: return null
        val dir = java.io.File(ctx.filesDir, "qinbly_cache")
        if (!dir.exists()) dir.mkdirs()
        val sum = java.security.MessageDigest.getInstance("SHA-1").digest(key.toByteArray())
        return java.io.File(dir, sum.joinToString("") { "%02x".format(it) })
    }
    private fun cacheKey(token: String?, url: String): String = (userIdFromToken(token) ?: "anon") + "|" + url
    private fun cachePut(key: String, text: String) {
        if (text.isBlank() || text.length > 3_000_000) return
        try { cacheFile(key)?.writeText(text) } catch (_: Exception) { }
    }
    private fun cacheGet(key: String): String? = try { cacheFile(key)?.takeIf { it.exists() }?.readText() } catch (_: Exception) { null }
    private fun cacheable(status: Int) = status == 402 || status == 429 || status >= 500

    private fun restCall(token: String, method: String, pathAndQuery: String, body: String? = null, prefer: String? = null, allowRefresh: Boolean = true): String {
        if (method != "GET" && (pathAndQuery.startsWith("stories") || pathAndQuery.startsWith("story_"))) QinblyStoryRings.trayAt = 0L
        val c = (URL("https://qinbly.pages.dev/rest/v1/" + pathAndQuery).openConnection() as HttpURLConnection).apply {
            requestMethod = method; connectTimeout = 20000; readTimeout = 30000
            setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            setRequestProperty("Authorization", "Bearer $token")
            if (prefer != null) setRequestProperty("Prefer", prefer)
            if (body != null) { doOutput = true; setRequestProperty("Content-Type", "application/json") }
        }
        try {
            if (body != null) c.outputStream.use { it.write(body.toByteArray()) }
            val status = c.responseCode
            val text = (if (status >= 400) c.errorStream else c.inputStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status == 401 && allowRefresh) {
                // Sessão vencida: renova e tenta de novo uma vez.
                val fresh = renewExpiredSession(token)
                return restCall(fresh, method, pathAndQuery, body, prefer, false)
            }
            if (method == "GET") {
                val key = cacheKey(token, pathAndQuery)
                if (status in 200..299) cachePut(key, text)
                else if (cacheable(status)) cacheGet(key)?.let { return it }
            }
            if (status !in 200..299) {
                val detail = try { JSONObject(text).optString("message").ifBlank { JSONObject(text).optString("hint") } } catch (_: Exception) { "" }
                throw IllegalStateException("Não foi possível concluir (HTTP $status)." + if (detail.isNotBlank()) " $detail" else "")
            }
            return text
        } catch (e: java.io.IOException) {
            if (method == "GET") cacheGet(cacheKey(token, pathAndQuery))?.let { return it }
            throw e
        } finally { c.disconnect() }
    }

    /** Reação (emoji) a uma mensagem; emoji vazio remove a sua reação. */
    fun setReaction(token: String, messageId: String, emoji: String) {
        if (emoji.isBlank()) restCall(token, "DELETE", "message_reactions?message_id=eq." + messageId)
        else restCall(token, "POST", "message_reactions?on_conflict=message_id,user_id", JSONObject().put("message_id", messageId).put("emoji", emoji).toString(), "resolution=merge-duplicates,return=minimal")
    }

    /** message_id -> lista de (user_id, emoji). */
    fun getReactions(token: String, messageIds: List<String>): Map<String, List<Pair<String, String>>> {
        if (messageIds.isEmpty()) return emptyMap()
        val text = restCall(token, "GET", "message_reactions?select=message_id,user_id,emoji&message_id=in.(" + messageIds.joinToString(",") + ")")
        val arr = org.json.JSONArray(text)
        val out = HashMap<String, MutableList<Pair<String, String>>>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.getOrPut(o.optString("message_id")) { mutableListOf() }.add(o.optString("user_id") to o.optString("emoji"))
        }
        return out
    }

    /** Cancelar envio: apaga a mensagem de verdade (some para as duas pessoas). Só quem enviou consegue. */
    fun deleteMessage(token: String, id: String) {
        val c = (URL("https://qinbly.pages.dev/rest/v1/messages?id=eq." + java.net.URLEncoder.encode(id, "UTF-8")).openConnection() as HttpURLConnection).apply {
            requestMethod = "DELETE"; connectTimeout = 20000; readTimeout = 30000
            setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Prefer", "return=representation")
        }
        try {
            val status = c.responseCode
            val text = (if (status >= 400) c.errorStream else c.inputStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) throw IllegalStateException("Não foi possível cancelar o envio (HTTP $status).")
            if ((try { org.json.JSONArray(text).length() } catch (_: Exception) { 0 }) == 0) throw IllegalStateException("Só quem enviou pode cancelar o envio.")
        } finally { c.disconnect() }
    }

    /** "Apagar para mim" de verdade: o servidor guarda e nunca mais devolve essas mensagens a esta conta (vale em qualquer aparelho). */
    fun hideMessages(token: String, ids: List<String>) {
        val clean = ids.filter { it.isNotBlank() }.distinct()
        clean.chunked(200).forEach { part ->
            val arr = org.json.JSONArray()
            part.forEach { arr.put(JSONObject().put("message_id", it)) }
            rest(token, "POST", "message_hides?on_conflict=user_id,message_id", arr.toString(), "resolution=merge-duplicates,return=minimal")
        }
    }

    /** Limpa/apaga a conversa inteira só para esta conta. A outra pessoa continua vendo. */
    fun hideConversation(token: String, username: String) {
        repeat(20) {
            val ids = getMessages(token, username).map { it.id }
            if (ids.isEmpty()) return
            hideMessages(token, ids)
        }
    }

    fun reportContent(token: String, targetType: String, targetId: String, reason: String) {
        request("POST", "/api/reports", JSONObject().put("targetType", targetType).put("targetId", targetId).put("reason", reason), token)
    }

    fun reportUserByUsername(token: String, username: String, reason: String) =
        reportContent(token, "user", userIdOf(username, token), reason)

    fun editComment(token: String, commentId: String, body: String) {
        request("PATCH", "/api/comments/" + commentId, JSONObject().put("body", body), token)
    }

    fun deleteComment(token: String, commentId: String) {
        request("DELETE", "/api/comments/" + commentId, JSONObject(), token)
    }

    /** Exclui a conta e todos os dados. confirmUsername precisa ser o nome de usuário atual. */
    fun deleteAccount(token: String, confirmUsername: String) {
        request("POST", "/api/users/me/delete", JSONObject().put("confirmUsername", confirmUsername), token)
    }

    fun toggleLike(token: String, postId: String): Boolean =
        request("POST", "/api/posts/" + postId + "/like", JSONObject(), token).optBoolean("liked")

    /** Hashtags mais usadas nas publicações recentes. */
    /** Termos mais pesquisados na semana (vazio se o servidor ainda não tem esta rota). */
    fun getTrendingSearches(): List<String> = try {
        val arr = request("GET", "/api/search/trending", null, storedAccessToken()).optJSONArray("terms")
        if (arr == null) emptyList() else (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.optString("term")?.takeIf { it.isNotBlank() } }
    } catch (_: Exception) { emptyList() }

    /** Avisa o servidor de uma pesquisa feita (falha em silêncio). */
    fun logSearch(query: String) {
        try { request("POST", "/api/search/log", JSONObject().put("q", query), storedAccessToken()) } catch (_: Exception) { }
    }

    fun getTrendingTags(): List<Pair<String, Int>> {
        val arr = request("GET", "/api/hashtags/trending", null, storedAccessToken()).optJSONArray("tags") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val tag = o.optString("tag")
            if (tag.isBlank()) null else tag to o.optInt("posts")
        }
    }

    /** Publicações públicas que usam a hashtag. */
    fun getTagPosts(tag: String): List<PostSummary> {
        val clean = java.net.URLEncoder.encode(tag.removePrefix("#"), "UTF-8")
        return parsePosts(request("GET", "/api/hashtags/$clean", null, storedAccessToken()).optJSONArray("posts"))
    }

    /** Pessoas que a pessoa ainda não segue. */
    fun getSuggestedUsers(): List<UserSummary> {
        val arr = request("GET", "/api/users/suggested", null, storedAccessToken()).optJSONArray("users") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val u = arr.optJSONObject(i) ?: return@mapNotNull null
            val name = u.optString("username").trim()
            if (name.isBlank()) return@mapNotNull null
            UserSummary(
                id = u.optString("id").ifBlank { name }, username = name,
                displayName = u.optString("displayName").ifBlank { name }, bio = u.optString("bio"),
                avatarUrl = u.optString("avatarUrl"), verified = u.optBoolean("verified"),
                isFollowing = u.optBoolean("isFollowing")
            )
        }
    }

    /** Pede o e-mail de redefinição de senha. */
    /** Pede o link de nova senha. Sem "@" a pessoa digitou o nome de usuário: o servidor acha o e-mail da conta. */
    fun forgotPassword(emailOrUsername: String): String {
        val typed = emailOrUsername.trim().lowercase()
        val r = if (typed.contains("@")) request("POST", "/api/auth/forgot", JSONObject().put("email", typed))
            else request("POST", "/signin/username", JSONObject().put("action", "forgot").put("username", typed.removePrefix("@")))
        return r.optString("message", "Se existir uma conta com esses dados, enviamos o link para criar uma nova senha.")
    }

    data class CommunityMember(val userId: String, val username: String, val displayName: String, val avatarUrl: String, val role: String)
    data class CommunitySummary(
        val id: String, val name: String, val description: String, val emoji: String,
        val ownerUsername: String, val members: Int, val joined: Boolean, val isOwner: Boolean,
        val avatarUrl: String = "", val isAdmin: Boolean = false, val pending: Boolean = false, val invited: Boolean = false, val isPrivate: Boolean = false,
        val joinMode: String = "open", val writeMode: String = "all", val rules: String = "",
        val memberList: List<CommunityMember> = emptyList(), val lastMessage: String = "", val lastSender: String = ""
    )
    data class CommunityPost(
        val id: String, val body: String, val createdAt: String,
        val username: String, val displayName: String, val avatarUrl: String, val mine: Boolean,
        val imageUrl: String = "", val audioUrl: String = "", val audioSeconds: Int = 0,
        val fileUrl: String = "", val fileName: String = "", val poll: ChatPoll? = null,
        val stickerUrl: String = ""
    )

    private fun parseCommunity(o: JSONObject) = CommunitySummary(
        id = o.optString("id"), name = o.optString("name"), description = o.optString("description"),
        emoji = o.optString("emoji", "👥").ifBlank { "👥" }, ownerUsername = o.optString("ownerUsername"),
        members = o.optInt("members"), joined = o.optBoolean("joined"), isOwner = o.optBoolean("isOwner"),
        avatarUrl = o.optString("avatarUrl"), isAdmin = o.optBoolean("isAdmin"), pending = o.optBoolean("pending"), invited = o.optBoolean("invited"), isPrivate = o.optBoolean("isPrivate"),
        joinMode = o.optString("joinMode", "open").ifBlank { "open" }, writeMode = o.optString("writeMode", "all").ifBlank { "all" }, rules = o.optString("rules"),
        lastMessage = o.optString("lastMessage"), lastSender = o.optString("lastSender")
    )

    /** filter: "mine", "trending" ou "discover". */
    fun getCommunities(filter: String, token: String?): List<CommunitySummary> {
        val arr = request("GET", "/api/communities?filter=" + filter, null, token).optJSONArray("communities") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseCommunity) }
    }

    fun getCommunity(id: String, token: String?): Pair<CommunitySummary, List<CommunityPost>> {
        val r = request("GET", "/api/communities/" + id, null, token)
        val ml = r.optJSONArray("memberList")
        val list = if (ml == null) emptyList() else (0 until ml.length()).mapNotNull { i ->
            val o = ml.optJSONObject(i) ?: return@mapNotNull null
            CommunityMember(o.optString("userId"), o.optString("username"), o.optString("displayName"), o.optString("avatarUrl"), o.optString("role", "member"))
        }
        val community = parseCommunity(r.optJSONObject("community") ?: throw IllegalStateException("Comunidade não encontrada.")).copy(memberList = list)
        val arr = r.optJSONArray("posts")
        val posts = if (arr == null) emptyList() else (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val a = o.optJSONObject("author")
            CommunityPost(o.optString("id"), o.optString("body"), o.optString("createdAt"),
                a?.optString("username").orEmpty(), a?.optString("displayName").orEmpty(), a?.optString("avatarUrl").orEmpty(), o.optBoolean("mine"),
                o.optString("imageUrl"), o.optString("audioUrl"), o.optInt("audioSeconds"),
                o.optString("fileUrl"), o.optString("fileName"), parseChatPoll(o.optJSONObject("poll")), o.optString("stickerUrl"))
        }
        return community to posts
    }

    /** Cria a comunidade. [invite] são usernames: quem aceita ser adicionado entra direto; quem bloqueou recebe um convite. Devolve (comunidade, adicionados, convites enviados). */
    fun createCommunity(token: String, name: String, description: String, emoji: String, isPrivate: Boolean = false, invite: List<String> = emptyList()): Triple<CommunitySummary, Int, Int> {
        val body = JSONObject().put("name", name).put("description", description).put("emoji", emoji).put("isPrivate", isPrivate)
        if (invite.isNotEmpty()) body.put("invite", org.json.JSONArray(invite))
        val r = request("POST", "/api/communities", body, token)
        val c = parseCommunity(r.optJSONObject("community") ?: throw IllegalStateException("Não foi possível criar a comunidade."))
        return Triple(c, r.optInt("added"), r.optInt("requested"))
    }

    /** Aceita ou recusa um convite de comunidade recebido. */
    fun respondCommunityInvite(token: String, id: String, accept: Boolean) {
        request("POST", "/api/communities/" + id + "/invite", JSONObject().put("accept", accept), token)
    }

    /** Pessoas que eu sigo (para escolher quem convidar). */
    fun getFollowingUsers(token: String): List<UserSummary> {
        val me = userIdFromToken(token) ?: return emptyList()
        val arr = org.json.JSONArray(rest(token, "GET", "follows?follower_id=eq.$me&select=profiles!follows_following_id_fkey(id,username,display_name,bio,avatar_path,is_verified)&order=created_at.desc&limit=300"))
        return (0 until arr.length()).mapNotNull { i ->
            val p = arr.getJSONObject(i).optJSONObject("profiles") ?: return@mapNotNull null
            UserSummary(p.optString("id"), p.optString("username"), p.optString("display_name"), p.optString("bio"), pubUrl(p.optString("avatar_path")), p.optBoolean("is_verified"), true)
        }.filter { it.username.isNotBlank() }
    }

    /** Entra/sai. Retorna (participando, total de membros). */
    fun toggleCommunityJoin(token: String, id: String): Triple<Boolean, Int, Boolean> {
        val r = request("POST", "/api/communities/" + id + "/join", JSONObject(), token)
        return Triple(r.optBoolean("joined"), r.optInt("members"), r.optBoolean("pending"))
    }

    /** Dono edita a comunidade: só os campos presentes em [fields] mudam. Devolve a comunidade atualizada. */
    fun updateCommunity(token: String, id: String, fields: JSONObject): CommunitySummary {
        val r = request("PATCH", "/api/communities/" + id, fields, token)
        return parseCommunity(r.optJSONObject("community") ?: throw IllegalStateException("Não foi possível salvar a comunidade."))
    }

    /** Envia a foto da comunidade e devolve o código do arquivo para usar em [updateCommunity] (avatarFileId). */
    fun uploadCommunityPhoto(context: Context, tokenIn: String, uri: Uri): String {
        val token = freshToken(tokenIn)
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw IllegalStateException("Não foi possível ler a imagem selecionada.")
        require(bytes.isNotEmpty() && bytes.size <= 25 * 1024 * 1024) { "A imagem deve ter até 25 MB." }
        val contentType = when (context.contentResolver.getType(uri)) { "image/png" -> "image/png"; "image/webp" -> "image/webp"; else -> "image/jpeg" }
        val fileName = "community-" + System.currentTimeMillis() + "." + (if (contentType == "image/png") "png" else if (contentType == "image/webp") "webp" else "jpg")
        val upload = request("POST", "/api/files/upload-url", JSONObject().put("fileName", fileName).put("contentType", contentType).put("sizeBytes", bytes.size).put("category", "avatar"), token)
        val fileId = upload.optJSONObject("file")?.optString("id").orEmpty()
        val uploadUrl = upload.optString("uploadUrl")
        if (fileId.isBlank() || uploadUrl.isBlank()) throw IllegalStateException("Resposta de upload inválida.")
        val connection = (URL(uploadUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "PUT"; connectTimeout = 20000; readTimeout = 60000; doOutput = true
            setRequestProperty("Content-Type", contentType)
            setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            setRequestProperty("Authorization", "Bearer $token")
            setFixedLengthStreamingMode(bytes.size)
        }
        try {
            connection.outputStream.use { it.write(bytes) }
            if (connection.responseCode !in 200..299) throw IllegalStateException("Não foi possível enviar a foto (HTTP ${connection.responseCode}).")
        } finally { connection.disconnect() }
        request("POST", "/api/files/$fileId/complete", JSONObject(), token)
        return fileId
    }

    /** approve, reject, remove, admin ou member (dono/admins). */
    fun communityMemberAction(token: String, id: String, userId: String, action: String) {
        request("POST", "/api/communities/" + id + "/members/" + userId, JSONObject().put("action", action), token)
    }

    fun addCommunityPost(token: String, id: String, body: String) {
        request("POST", "/api/communities/" + id + "/posts", JSONObject().put("body", body), token)
    }

    /** Sobe um documento (PDF, Word, Excel, PowerPoint, texto, CSV, ZIP) e devolve a marca "qinbly:file:<arquivo>:<nome>". */
    private fun uploadChatFile(context: Context, token: String, uri: Uri): String {
        val resolver = context.contentResolver
        val type = (resolver.getType(uri) ?: "").lowercase()
        var name = "documento"
        var size = -1L
        resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME, android.provider.OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                c.getString(0)?.let { name = it }
                if (!c.isNull(1)) size = c.getLong(1)
            }
        }
        if (size <= 0) size = resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        require(size > 0) { "Não foi possível ler o documento." }
        require(size <= 25L * 1024 * 1024) { "O documento passa de 25 MB." }
        val allowed = setOf("application/pdf", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/vnd.ms-powerpoint",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation", "text/plain", "text/csv", "application/zip", "application/x-zip-compressed")
        require(type in allowed) { "Esse tipo de documento não é aceito. Use PDF, Word, Excel, PowerPoint, texto, CSV ou ZIP." }
        val fileId = uploadPostMedia(context, token, uri, name, type, size, "message_file")
        return "qinbly:file:" + fileId + ":" + java.net.URLEncoder.encode(name.take(100), "UTF-8")
    }

    fun sendFileMessage(context: Context, token: String, username: String, uri: Uri): JSONObject =
        sendMessage(token, username, uploadChatFile(context, token, uri))

    fun sendCommunityFile(context: Context, token: String, communityId: String, uri: Uri) {
        addCommunityPost(token, communityId, uploadChatFile(context, token, uri))
    }

    /** Cria a enquete no servidor e devolve a marca "qinbly:poll:<id>" para mandar como mensagem. */
    private fun createChatPollToken(token: String, question: String, options: List<String>): String {
        val r = request("POST", "/api/chat-polls", JSONObject().put("question", question.trim()).put("options", org.json.JSONArray(options.map { it.trim() })), token)
        val id = r.optString("id")
        require(id.isNotBlank()) { "Não foi possível criar a enquete." }
        return "qinbly:poll:" + id
    }

    fun sendPollMessage(token: String, username: String, question: String, options: List<String>): JSONObject =
        sendMessage(token, username, createChatPollToken(token, question, options))

    fun sendCommunityPoll(token: String, communityId: String, question: String, options: List<String>) {
        addCommunityPost(token, communityId, createChatPollToken(token, question, options))
    }

    fun voteChatPoll(token: String, pollId: String, optionIndex: Int): ChatPoll {
        val r = request("POST", "/api/chat-polls/" + pollId + "/vote", JSONObject().put("optionIndex", optionIndex), token)
        val counts = r.optJSONArray("votes")?.let { a -> (0 until a.length()).map { a.optInt(it) } } ?: emptyList()
        return ChatPoll(pollId, "", emptyList(), counts, r.optInt("myVote", optionIndex))
    }

    // ───────── Figurinhas próprias ─────────
    data class CustomSticker(val id: String, val path: String, val url: String)

    private fun parseSticker(o: JSONObject) = CustomSticker(o.optString("id"), o.optString("path"), o.optString("url"))

    fun getMyStickers(token: String): List<CustomSticker> {
        val arr = request("GET", "/api/stickers", null, token).optJSONArray("stickers") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseSticker) }
    }

    /** Sobe a imagem da figurinha (PNG/WebP, até 2 MB) e registra na sua coleção. */
    fun createSticker(context: Context, token: String, file: java.io.File, contentType: String): CustomSticker {
        val fileId = uploadPostMedia(context, token, Uri.fromFile(file), file.name, contentType, file.length(), "sticker")
        val r = request("POST", "/api/stickers", JSONObject().put("fileId", fileId), token)
        return parseSticker(r.optJSONObject("sticker") ?: throw IllegalStateException("Não foi possível salvar a figurinha."))
    }

    fun deleteSticker(token: String, id: String) {
        request("DELETE", "/api/stickers/" + id, null, token)
    }

    fun sendStickerMessage(token: String, username: String, sticker: CustomSticker): JSONObject =
        sendMessage(token, username, "qinbly:sticker:" + sticker.path)

    fun sendCommunitySticker(token: String, communityId: String, sticker: CustomSticker) {
        addCommunityPost(token, communityId, "qinbly:sticker:" + sticker.path)
    }

    // ───────── Stories (24 h) e notas ─────────
    /** [page]: "story" (normal), "contrib" (resposta de um story coletivo) ou "invite" (última página, com o botão Participar). */
    data class StoryItem(
        val id: String, val mediaUrl: String, val mediaType: String, val caption: String, val createdAt: String, val seen: Boolean, val views: Int,
        val contribAvatars: List<String> = emptyList(), val page: String = "story", val contribId: String = "",
        val authorName: String = "", val authorUsername: String = "", val authorAvatar: String = "", val authorMine: Boolean = false, val parentId: String = ""
    )
    data class Contribution(val id: String, val username: String, val displayName: String, val avatarUrl: String, val mediaUrl: String, val mediaType: String, val caption: String, val createdAt: String, val mine: Boolean)
    data class TrayEntry(val username: String, val displayName: String, val avatarUrl: String, val mine: Boolean, val note: String, val stories: List<StoryItem>, val hasUnseen: Boolean, val favorite: Boolean = false)
    data class StoryComment(val id: String, val body: String, val username: String, val displayName: String, val createdAt: String, val kind: String = "comment")
    data class StoryViewer(val username: String, val displayName: String, val avatarUrl: String, val viewedAt: String)

    /** Bandeja de stories e notas: você primeiro, depois quem você segue (com story novo antes). */
    private const val STORAGE_PUBLIC = "https://qinbly.pages.dev/storage/v1/object/public/post-media/"
    private fun pubUrl(path: String?): String = if (path.isNullOrBlank()) "" else if (path.startsWith("http")) path else STORAGE_PUBLIC + path
    internal fun publicMediaUrl(path: String?): String = pubUrl(path)
    internal fun isCollabCaption(caption: String) = false

    fun getStoryTray(token: String): List<TrayEntry> {
        val base = getStoryTrayBase(token)
        return base
    }

    /** Junta à bandeja os stories coletivos que chegam até você por quem você segue ter respondido, e as bolinhas de quem já respondeu. */
    private fun withCollab(token: String, base: List<TrayEntry>): List<TrayEntry> {
        val me = userIdFromToken(token) ?: return base
        val have = base.flatMap { it.stories }.map { it.id }.toSet()
        val followArr = org.json.JSONArray(restCall(token, "GET", "follows?follower_id=eq.$me&select=following_id"))
        val following = (0 until followArr.length()).map { followArr.getJSONObject(it).optString("following_id") }.filter { it.isNotBlank() }
        val extraItems = mutableListOf<Pair<TrayEntry, StoryItem>>()
        if (following.isNotEmpty()) {
            val c = org.json.JSONArray(restCall(token, "GET", "story_contributions?user_id=in.(${following.joinToString(",")})&select=story_id"))
            val ids = (0 until c.length()).map { c.getJSONObject(it).optString("story_id") }.distinct().filter { it !in have }
            if (ids.isNotEmpty()) {
                val now = java.net.URLEncoder.encode(java.time.Instant.now().toString(), "UTF-8")
                val st = org.json.JSONArray(restCall(token, "GET", "stories?id=in.(${ids.joinToString(",")})&expires_at=gt.$now&select=id,user_id,caption,created_at,media_type,media_path,profiles(username,display_name,avatar_path)"))
                val vw = org.json.JSONArray(restCall(token, "GET", "story_views?viewer_id=eq.$me&story_id=in.(${ids.joinToString(",")})&select=story_id"))
                val seen = (0 until vw.length()).map { vw.getJSONObject(it).optString("story_id") }.toSet()
                for (i in 0 until st.length()) {
                    val o = st.getJSONObject(i); val pr = o.optJSONObject("profiles") ?: continue
                    if (!isCollabCaption(o.optString("caption"))) continue
                    val item = StoryItem(o.optString("id"), pubUrl(o.optString("media_path")), o.optString("media_type"), o.optString("caption"), o.optString("created_at"), o.optString("id") in seen, 0)
                    extraItems.add(TrayEntry(pr.optString("username"), pr.optString("display_name"), pubUrl(pr.optString("avatar_path")), o.optString("user_id") == me, "", listOf(item), !(item.seen)) to item)
                }
            }
        }
        val allCollabIds = (base.flatMap { it.stories } + extraItems.map { it.second }).filter { isCollabCaption(it.caption) }.map { it.id }
        val avatars = HashMap<String, MutableList<String>>()
        if (allCollabIds.isNotEmpty()) {
            val ca = org.json.JSONArray(restCall(token, "GET", "story_contributions?story_id=in.(${allCollabIds.joinToString(",")})&select=story_id,profiles(avatar_path)&order=created_at.asc&limit=400"))
            for (i in 0 until ca.length()) {
                val o = ca.getJSONObject(i)
                val list = avatars.getOrPut(o.optString("story_id")) { mutableListOf() }
                val url = pubUrl(o.optJSONObject("profiles")?.optString("avatar_path"))
                if (list.size < 3) list.add(url)
            }
        }
        fun decorate(e: TrayEntry) = e.copy(stories = e.stories.map { if (isCollabCaption(it.caption)) it.copy(contribAvatars = avatars[it.id].orEmpty()) else it })
        val merged = base.map { decorate(it) }.toMutableList()
        for ((entry, _) in extraItems) {
            val idx = merged.indexOfFirst { it.username.equals(entry.username, true) && !it.mine }
            if (idx >= 0) merged[idx] = merged[idx].copy(stories = merged[idx].stories + decorate(entry).stories, hasUnseen = merged[idx].hasUnseen || entry.hasUnseen)
            else merged.add(decorate(entry))
        }
        return merged.sortedWith(compareBy<TrayEntry>({ !it.mine }, { !it.hasUnseen }))
    }

    fun getContributions(token: String, storyId: String): List<Contribution> {
        val me = userIdFromToken(token)
        val arr = org.json.JSONArray(restCall(token, "GET", "story_contributions?story_id=eq.$storyId&select=id,user_id,media_path,media_type,caption,created_at,profiles(username,display_name,avatar_path)&order=created_at.asc&limit=200"))
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i); val p = o.optJSONObject("profiles")
            Contribution(o.getString("id"), p?.optString("username").orEmpty(), p?.optString("display_name").orEmpty(), pubUrl(p?.optString("avatar_path")),
                pubUrl(o.optString("media_path")), o.optString("media_type"), o.optString("caption"), o.optString("created_at"), o.optString("user_id") == me)
        }
    }

    fun addContribution(token: String, storyId: String, mediaFileId: String?, mediaType: String, caption: String) {
        val uid = userIdFromToken(token) ?: throw IllegalStateException("Entre na sua conta.")
        val o = JSONObject().put("story_id", storyId).put("user_id", uid).put("media_type", mediaType).put("caption", caption.trim().take(4000))
        if (mediaFileId != null) o.put("media_path", mediaFileId)
        restCall(token, "POST", "story_contributions", o.toString(), "return=minimal")
    }

    fun deleteContribution(token: String, id: String) { restCall(token, "DELETE", "story_contributions?id=eq.$id") }

    /** Sobe a foto ou vídeo escolhido como mídia de story; devolve (id do arquivo, é vídeo). */
    fun uploadStoryMedia(context: Context, token: String, uri: Uri): Pair<String, Boolean> {
        val resolver = context.contentResolver
        val type = (resolver.getType(uri) ?: "image/jpeg").lowercase()
        val isVideo = type.startsWith("video/")
        require(isVideo || type in setOf("image/jpeg", "image/png", "image/webp")) { "Esse tipo de arquivo não é aceito. Use foto (JPG, PNG, WebP) ou vídeo." }
        val size = resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        require(size > 0) { "Não foi possível ler o arquivo." }
        require(size <= (if (isVideo) 100L else 25L) * 1024 * 1024) { if (isVideo) "O vídeo passa de 100 MB." else "A foto passa de 25 MB." }
        val ext = when (type) { "image/png" -> "png"; "image/webp" -> "webp"; "video/quicktime" -> "mov"; "video/webm" -> "webm"; "video/mp4" -> "mp4"; else -> if (isVideo) "mp4" else "jpg" }
        return uploadPostMedia(context, token, uri, "story.$ext", type, size, "story_media") to isVideo
    }

    private fun getStoryTrayBase(token: String): List<TrayEntry> {
        val arr = request("GET", "/api/stories", null, token).optJSONArray("tray") ?: return emptyList()
        applicationContext?.let { cacheStoryTray(it, token, arr) }
        return parseTray(arr)
    }

    /** Faixa de stories guardada no aparelho (por conta): ao abrir o app ela aparece na hora, antes da internet responder. */
    fun getCachedStoryTray(context: Context, token: String?): List<TrayEntry> {
        return try {
            val id = userIdFromToken(token) ?: return emptyList()
            val raw = context.getSharedPreferences("qbly_local_cache", Context.MODE_PRIVATE).getString("story_tray_v1:$id", null) ?: return emptyList()
            parseTray(org.json.JSONArray(raw))
        } catch (_: Exception) { emptyList() }
    }

    private fun cacheStoryTray(context: Context, token: String, arr: org.json.JSONArray) {
        try {
            val id = userIdFromToken(token) ?: return
            context.getSharedPreferences("qbly_local_cache", Context.MODE_PRIVATE).edit().putString("story_tray_v1:$id", arr.toString()).apply()
        } catch (_: Exception) { }
    }

    private fun parseTray(arr: org.json.JSONArray): List<TrayEntry> {
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val items = o.optJSONArray("stories")?.let { a ->
                (0 until a.length()).mapNotNull { j ->
                    a.optJSONObject(j)?.let { StoryItem(it.optString("id"), it.optString("mediaUrl"), it.optString("mediaType"), it.optString("caption"), it.optString("createdAt"), it.optBoolean("seen"), it.optInt("views")) }
                }
            } ?: emptyList()
            TrayEntry(o.optString("username"), o.optString("displayName"), o.optString("avatarUrl"), o.optBoolean("mine"),
                o.optJSONObject("note")?.optString("body").orEmpty(), items, o.optBoolean("hasUnseen"), o.optBoolean("favorite"))
        }
    }

    /** Publica um story de foto ou vídeo da galeria/câmera; sobe como categoria `story_media`. */
    fun createStoryFromFile(token: String, fileId: String, isVideo: Boolean, caption: String) {
        request("POST", "/api/stories", JSONObject().put("mediaFileId", fileId).put("mediaType", if (isVideo) "video" else "image").put("caption", caption.trim()), token)
    }

    /** Story da tela nova: duração (6/12/24 h), quem vê (all/friends/followers/near) e cidade de quem publicou. */
    fun createStoryCustom(token: String, fileId: String, isVideo: Boolean, caption: String, hours: Int, audience: String, city: String) {
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
        val expires = fmt.format(java.util.Date(System.currentTimeMillis() + hours.coerceIn(1, 24) * 3600_000L))
        val body = JSONObject().put("media_path", fileId).put("media_type", if (isVideo) "video" else "image")
            .put("caption", caption.trim()).put("audience", audience).put("city", city).put("expires_at", expires)
        rest(token, "POST", "stories", body.toString(), "return=minimal")
    }

    /** Quem pode te enviar mensagem: "all" (todos) ou "connected" (só quem tem ligação com você). */
    fun getMessagePrivacy(token: String): String = request("GET", "/api/message-privacy", null, token).optString("who", "all")
    fun setMessagePrivacy(token: String, who: String) { request("PUT", "/api/message-privacy", JSONObject().put("who", who), token) }

    /** Favoritos: pessoas escolhidas por você. Story com público "Favoritos" só elas veem (anel verde para elas). */
    fun getFavorites(token: String): List<UserSummary> {
        val arr = request("GET", "/api/favorites", null, token).optJSONArray("favorites") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { UserSummary("", it.optString("username"), it.optString("displayName"), "", it.optString("avatarUrl"), false) } }
    }
    /** Remover seguidor: a pessoa deixa de te seguir (ela não é avisada). */
    fun removeFollower(token: String, userId: String) { request("DELETE", "/api/followers/" + userId, null, token) }

    data class LikeReceived(val postId: String, val createdAt: String, val userId: String, val username: String, val displayName: String, val avatarUrl: String, val mediaUrl: String, val mediaType: String)
    /** Quem curtiu as suas publicações, da mais recente para a mais antiga. */
    fun likesReceived(token: String): List<LikeReceived> {
        val arr = request("GET", "/api/users/me/likes-received", null, token).optJSONArray("likes") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let {
            LikeReceived(it.optString("postId"), it.optString("createdAt"), it.optString("userId"), it.optString("username"), it.optString("displayName"), it.optString("avatarUrl"), it.optString("mediaUrl"), it.optString("mediaType"))
        } }
    }
    fun setFavorite(token: String, username: String, on: Boolean) {
        val name = java.net.URLEncoder.encode(username.trim().removePrefix("@").lowercase(), "UTF-8")
        request(if (on) "POST" else "DELETE", "/api/favorites/" + name, if (on) JSONObject() else null, token)
    }

    /** Muda quem pode ver um story seu já publicado (all, followers, friends, near). */
    fun setStoryAudience(token: String, storyId: String, audience: String, city: String) {
        val body = JSONObject().put("audience", audience)
        if (audience == "near") body.put("city", city)
        rest(token, "PATCH", "stories?id=eq.$storyId", body.toString(), "return=minimal")
    }

    /** Guarda a cidade da pessoa no perfil: é com ela que o servidor decide quem enxerga story "Perto de você". */
    fun syncProfileCity(token: String, userId: String, city: String) {
        if (city.isBlank() || userId.isBlank()) return
        rest(token, "PATCH", "profiles?id=eq.$userId", JSONObject().put("city", city).toString(), "return=minimal")
    }

    /** Cidade guardada no app ou, se não houver, a do Perto de mim. */
    fun myCity(prefs: android.content.SharedPreferences): String =
        (prefs.getString("market_city", null)?.takeIf { it.isNotBlank() } ?: prefs.getString("device_place", null)).orEmpty()

    /**
     * Publicações de quem mora na mesma cidade (region = false) ou no mesmo estado, as "cidades próximas" (region = true).
     * Usa profiles.city e a regra do banco: conta privada só aparece se você segue. Não mostra as suas nem as de quem você bloqueou.
     */
    fun getNearbyPosts(token: String?, place: String, region: Boolean): List<PostSummary> {
        val tk = token?.takeIf { it.isNotBlank() } ?: storedAccessToken() ?: return emptyList()
        val me = userIdFromToken(tk)
        val clean = { s: String -> s.replace(Regex("[*%,()]"), " ").trim() }
        val cityName = clean(place.substringBefore(","))
        val state = clean(place.substringAfter(",", ""))
        if (cityName.isBlank()) return emptyList()
        fun enc(v: String) = java.net.URLEncoder.encode(v, "UTF-8")
        // Estado: acha "Rondônia" e "Rondonia" em qualquer parte do texto da cidade (letras com acento viram curinga).
        val stateLike = state.replace(Regex("[^A-Za-z0-9 ]"), "*")
        val cityFilter = if (region && state.isNotBlank()) "profiles.city=ilike.*" + enc(stateLike).replace("%2A", "*") + "*" else "profiles.city=ilike." + enc(cityName) + "*"
        val blocked = try { getBlockedUsers(tk).map { it.id } } catch (_: Exception) { emptyList() }
        val skip = (blocked + listOfNotNull(me)).filter { it.isNotBlank() }
        val now = enc(java.time.Instant.now().toString())
        val path = "posts?select=id,profiles!posts_user_id_fkey!inner(city)&$cityFilter&visibility=eq.public&archived_at=is.null" +
            "&or=(publish_at.is.null,publish_at.lte.$now)" + (if (skip.isNotEmpty()) "&user_id=not.in.(" + skip.joinToString(",") + ")" else "") +
            "&order=created_at.desc&limit=24"
        val rows = org.json.JSONArray(rest(tk, "GET", path))
        val ids = (0 until rows.length()).mapNotNull { rows.optJSONObject(it)?.optString("id")?.takeIf { id -> id.isNotBlank() } }
        val cities = (0 until rows.length()).associate { rows.optJSONObject(it)?.optString("id").orEmpty() to (rows.optJSONObject(it)?.optJSONObject("profiles")?.optString("city").orEmpty()) }
        val results = arrayOfNulls<PostSummary>(ids.size)
        val threads = ids.mapIndexed { i, id -> Thread { try { results[i] = getPost(id).copy(authorCity = cities[id].orEmpty()) } catch (_: Exception) { } }.also { it.start() } }
        threads.forEach { it.join() }
        return results.filterNotNull()
    }

    /** Cidades onde há pessoas (profiles.city), as mais comuns primeiro. Para a lista do Explorar › Perto. */
    fun getCities(token: String?): List<String> {
        val tk = token?.takeIf { it.isNotBlank() } ?: storedAccessToken() ?: return emptyList()
        val rows = org.json.JSONArray(rest(tk, "GET", "profiles?select=city&city=not.is.null&limit=1000"))
        return (0 until rows.length()).mapNotNull { rows.optJSONObject(it)?.optString("city")?.trim()?.takeIf { c -> c.isNotBlank() } }
            .groupingBy { it.lowercase() }.eachCount().entries.sortedByDescending { it.value }.take(30)
            .mapNotNull { e -> (0 until rows.length()).firstNotNullOfOrNull { i -> rows.optJSONObject(i)?.optString("city")?.trim()?.takeIf { c -> c.lowercase() == e.key } } }
    }

    /** Só envia ao servidor quando a cidade mudou desde a última vez. */
    fun syncMyCity(prefs: android.content.SharedPreferences, token: String) {
        val city = myCity(prefs)
        val uid = currentUserId(prefs) ?: return
        if (city.isBlank() || prefs.getString("city_synced", "") == "$uid|$city") return
        syncProfileCity(token, uid, city)
        prefs.edit().putString("city_synced", "$uid|$city").apply()
    }

    /** Chamada ao login do Supabase (trocar senha/e-mail, sair de outros aparelhos). */
    private fun authCall(method: String, path: String, token: String, body: JSONObject? = null): String {
        val c = (URL("https://qinbly.pages.dev/auth/v1/" + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method; connectTimeout = 20000; readTimeout = 30000
            setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            setRequestProperty("Authorization", "Bearer $token")
            if (body != null) { doOutput = true; setRequestProperty("Content-Type", "application/json") }
        }
        try {
            if (body != null) c.outputStream.use { it.write(body.toString().toByteArray()) }
            val status = c.responseCode
            val text = (if (status >= 400) c.errorStream else c.inputStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status >= 400) {
                val msg = try { JSONObject(text).let { it.optString("msg").ifBlank { it.optString("message").ifBlank { it.optString("error_description") } } } } catch (_: Exception) { "" }
                throw IllegalStateException(msg.ifBlank { "Não foi possível concluir (erro $status)." })
            }
            return text
        } finally { c.disconnect() }
    }

    fun changePassword(token: String, newPassword: String) { authCall("PUT", "user", token, JSONObject().put("password", newPassword)) }
    fun changeEmail(token: String, newEmail: String) { authCall("PUT", "user", token, JSONObject().put("email", newEmail)) }
    /** Encerra a sessão em todos os outros aparelhos (este continua conectado). */
    fun signOutOtherDevices(token: String) { authCall("POST", "logout?scope=others", token) }

    /** Apaga o que o app guarda sobre onde a pessoa está: avisos do Mural dela e a cidade do perfil. */
    fun clearLocationData(token: String, userId: String) {
        rest(token, "DELETE", "neighborhood_notices?user_id=eq.$userId", null, "return=minimal")
        rest(token, "PATCH", "profiles?id=eq.$userId", JSONObject().put("city", "").toString(), "return=minimal")
    }

    fun createStory(context: Context, token: String, uri: Uri, caption: String) {
        val resolver = context.contentResolver
        val type = (resolver.getType(uri) ?: "image/jpeg").lowercase()
        val isVideo = type.startsWith("video/")
        require(isVideo || type in setOf("image/jpeg", "image/png", "image/webp")) { "Esse tipo de arquivo não é aceito. Use foto (JPG, PNG, WebP) ou vídeo." }
        val size = resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        require(size > 0) { "Não foi possível ler o arquivo." }
        require(size <= (if (isVideo) 100L else 25L) * 1024 * 1024) { if (isVideo) "O vídeo passa de 100 MB." else "A foto passa de 25 MB." }
        val ext = when (type) { "image/png" -> "png"; "image/webp" -> "webp"; "video/quicktime" -> "mov"; "video/webm" -> "webm"; "video/mp4" -> "mp4"; else -> if (isVideo) "mp4" else "jpg" }
        val fileId = uploadPostMedia(context, token, uri, "story.$ext", type, size, "story_media")
        request("POST", "/api/stories", JSONObject().put("mediaFileId", fileId).put("mediaType", if (isVideo) "video" else "image").put("caption", caption.trim()), token)
    }

    /** Story feito a partir de um arquivo já baixado (publicação de outro perfil compartilhada no story). */
    fun createStoryFromLocalFile(context: Context, token: String, file: java.io.File, mime: String, caption: String) {
        val isVideo = mime.startsWith("video/")
        val size = file.length()
        require(size > 0) { "Não foi possível ler o arquivo." }
        require(size <= (if (isVideo) 100L else 25L) * 1024 * 1024) { if (isVideo) "O vídeo passa de 100 MB." else "A foto passa de 25 MB." }
        val ext = when (mime) { "image/png" -> "png"; "image/webp" -> "webp"; "video/quicktime" -> "mov"; "video/webm" -> "webm"; "video/mp4" -> "mp4"; else -> if (isVideo) "mp4" else "jpg" }
        val fileId = uploadPostMedia(context, token, Uri.fromFile(file), "story.$ext", mime, size, "story_media")
        request("POST", "/api/stories", JSONObject().put("mediaFileId", fileId).put("mediaType", if (isVideo) "video" else "image").put("caption", caption.trim()), token)
    }

    /** Avisa o servidor que a pessoa ouviu este áudio (guarda a hora para o "Ouvido" da outra pessoa). */
    fun markAudioPlayed(token: String, messageId: String) { try { request("POST", "/api/message-played/" + messageId, JSONObject(), token) } catch (_: Exception) { } }

    fun deleteStory(token: String, id: String) { request("DELETE", "/api/stories/" + id, null, token) }

    fun markStoryViewed(token: String, id: String) { request("POST", "/api/stories/" + id + "/view", JSONObject(), token) }

    fun getStoryViewers(token: String, id: String): List<StoryViewer> {
        val arr = request("GET", "/api/stories/" + id + "/views", null, token).optJSONArray("viewers") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let { StoryViewer(it.optString("username"), it.optString("displayName"), it.optString("avatarUrl"), it.optString("viewedAt")) }
        }
    }

    fun saveNote(token: String, text: String) { request("POST", "/api/notes", JSONObject().put("body", text.trim()), token) }

    fun deleteNote(token: String) { request("DELETE", "/api/notes", null, token) }

    /** Foto na conversa da comunidade (mesma categoria `message_media` das mensagens diretas). */
    fun sendCommunityImage(context: Context, token: String, communityId: String, uri: Uri) {
        val resolver = context.contentResolver
        val type = (resolver.getType(uri) ?: "image/jpeg").lowercase()
        require(type in setOf("image/jpeg", "image/png", "image/webp", "image/gif")) { "Esse tipo de foto não é aceito. Use JPG, PNG ou WebP." }
        val size = resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        require(size > 0) { "Não foi possível ler a foto." }
        val ext = when (type) { "image/png" -> "png"; "image/webp" -> "webp"; "image/gif" -> "gif"; else -> "jpg" }
        val fileId = uploadPostMedia(context, token, uri, "foto.$ext", type, size, "message_media")
        addCommunityPost(token, communityId, "qinbly:img:" + fileId)
    }

    fun sendCommunityVoice(context: Context, token: String, communityId: String, file: java.io.File, seconds: Int) {
        val fileId = uploadPostMedia(context, token, Uri.fromFile(file), "voz.m4a", "audio/mp4", file.length(), "message_audio")
        addCommunityPost(token, communityId, "qinbly:audio:" + fileId + ":" + seconds.coerceAtLeast(1))
    }

    fun deleteCommunityPost(token: String, id: String, postId: String) {
        request("DELETE", "/api/communities/" + id + "/posts/" + postId, null, token)
    }

    fun deleteCommunity(token: String, id: String) {
        request("DELETE", "/api/communities/" + id, null, token)
    }

    /** Publicações que a pessoa salvou (mais recentes primeiro). */
    fun getSavedPosts(token: String): List<PostSummary> =
        parsePosts(request("GET", "/api/me/saved", null, token).optJSONArray("posts"))

    /** Abre uma publicação pelo id (usado por links compartilhados). */
    fun getPost(postId: String): PostSummary {
        val response = request("GET", "/api/posts/" + postId, null, storedAccessToken())
        return parsePost(response.optJSONObject("post") ?: throw IllegalStateException("Publicação não encontrada."))
    }

    /** Publicações de um perfil em ordem de curtidas, vistas ou comentários (by = likes, views ou comments), com o número de vistas. */
    fun topPosts(username: String, by: String): List<Pair<PostSummary, Int>> {
        val u = java.net.URLEncoder.encode(username.removePrefix("@"), "UTF-8")
        val response = request("GET", "/api/users/$u/top-posts?by=$by", null, storedAccessToken())
        val arr = response.optJSONArray("posts") ?: org.json.JSONArray()
        return (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { parsePost(it) to it.optInt("views") } }
    }

    fun toggleSave(token: String, postId: String): Boolean =
        request("POST", "/api/posts/" + postId + "/save", JSONObject(), token).optBoolean("saved")

    fun toggleRepost(token: String, postId: String): Boolean =
        request("POST", "/api/posts/" + postId + "/repost", JSONObject(), token).optBoolean("reposted")

    data class CommentSummary(
        val id: String, val body: String, val username: String, val displayName: String,
        val parentId: String = "", val likes: Int = 0, val likedByMe: Boolean = false, val createdAt: String = "",
        val avatarUrl: String = ""
    ) {
        /** Figurinha própria enviada como comentário: "qinbly:sticker:<caminho>". */
        val stickerUrl: String get() = if (body.startsWith("qinbly:sticker:")) "https://qinbly.pages.dev/storage/v1/object/public/post-media/" + body.removePrefix("qinbly:sticker:") else ""
    }

    fun getComments(postId: String): List<CommentSummary> {
        val response = request("GET", "/api/posts/" + postId + "/comments", null, storedAccessToken())
        saveJson("comments:$postId", response)
        return parseComments(response)
    }

    /** Comentários vistos da última vez (guardados no aparelho), para a lista abrir na hora. */
    fun getCachedComments(postId: String): List<CommentSummary> =
        savedJson("comments:$postId")?.let { runCatching { parseComments(it) }.getOrNull() } ?: emptyList()

    // ---- Última resposta de cada tela guardada no aparelho (por conta) ----
    private fun jsonKey(name: String): String = name + "|" + (userIdFromToken(storedAccessToken()) ?: "anon")
    private fun saveJson(name: String, response: JSONObject) { applicationContext?.let { QinblyJsonStore.put(it, jsonKey(name), response.toString()) } }
    private fun savedJson(name: String): JSONObject? = try {
        applicationContext?.let { c -> QinblyJsonStore.get(c, jsonKey(name))?.let { JSONObject(it) } }
    } catch (_: Exception) { null }

    private fun parseComments(response: JSONObject): List<CommentSummary> {
        val comments = response.optJSONArray("comments") ?: org.json.JSONArray()
        return (0 until comments.length()).mapNotNull { index ->
            val comment = comments.optJSONObject(index) ?: return@mapNotNull null
            if (QinblyHidden.matches(comment.optString("body"))) return@mapNotNull null
            val author = comment.optJSONObject("author") ?: org.json.JSONObject()
            CommentSummary(
                comment.optString("id"), comment.optString("body"), author.optString("username"), author.optString("displayName"),
                parentId = comment.optString("parentId"), likes = comment.optInt("likes"),
                likedByMe = comment.optBoolean("likedByMe"), createdAt = comment.optString("createdAt"),
                avatarUrl = author.optString("avatarUrl")
            )
        }
    }

    fun addComment(token: String, postId: String, body: String, parentId: String? = null): JSONObject {
        val payload = JSONObject().put("body", body.trim())
        if (!parentId.isNullOrBlank()) payload.put("parentId", parentId)
        return request("POST", "/api/posts/" + postId + "/comments", payload, token)
    }

    /** Curtir/descurtir um comentário. Retorna true se ficou curtido. */
    fun toggleCommentLike(token: String, commentId: String): Boolean =
        request("POST", "/api/comments/" + commentId + "/like", JSONObject(), token).optBoolean("liked")

    /** Fixa/desafixa no perfil (até 3). Retorna true se ficou fixada. */
    fun togglePin(token: String, postId: String): Boolean =
        request("POST", "/api/posts/" + postId + "/pin", JSONObject(), token).optBoolean("pinned")

    /** Arquiva/desarquiva. Retorna true se ficou arquivada. */
    fun toggleArchive(token: String, postId: String): Boolean =
        request("POST", "/api/posts/" + postId + "/archive", JSONObject(), token).optBoolean("archived")

    data class InboxSummary(
        val username: String,
        val displayName: String,
        val avatarUrl: String,
        val body: String,
        val createdAt: String,
        val unreadCount: Int,
        val isRequest: Boolean = false,
        val online: Boolean = false, val lastMine: Boolean = false, val seen: Boolean = false
    )

    fun getInbox(token: String): List<InboxSummary> {
        val response = request("GET", "/api/inbox", null, token)
        saveJson("inbox", response)
        return parseInbox(response)
    }

    fun getCachedInbox(): List<InboxSummary> = savedJson("inbox")?.let { runCatching { parseInbox(it) }.getOrNull() } ?: emptyList()

    private fun parseInbox(response: JSONObject): List<InboxSummary> {
        val items = response.optJSONArray("conversations") ?: org.json.JSONArray()
        return (0 until items.length()).mapNotNull { index ->
            val item = items.optJSONObject(index) ?: return@mapNotNull null
            InboxSummary(
                username = item.optString("username"),
                displayName = item.optString("displayName"),
                avatarUrl = item.optString("avatarUrl"),
                body = item.optString("body"),
                createdAt = item.optString("createdAt"),
                unreadCount = item.optInt("unreadCount"),
                isRequest = item.optBoolean("request"),
                online = item.optBoolean("online"), lastMine = item.optBoolean("lastMine"), seen = item.optBoolean("seen")
            )
        }
    }

    /** Enquete enviada numa conversa: [votes] é a contagem por opção e [myVote] a opção escolhida por você (-1 = nenhuma). */
    data class ChatPoll(val id: String, val question: String, val options: List<String>, val votes: List<Int>, val myVote: Int)

    private fun parseChatPoll(o: JSONObject?): ChatPoll? {
        if (o == null) return null
        val opts = o.optJSONArray("options")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: return null
        val counts = o.optJSONArray("votes")?.let { a -> (0 until a.length()).map { a.optInt(it) } } ?: opts.map { 0 }
        return ChatPoll(o.optString("id"), o.optString("question"), opts, counts, o.optInt("myVote", -1))
    }

    data class MessageSummary(val id: String, val body: String, val senderId: String, val createdAt: String, val audioUrl: String = "", val audioSeconds: Int = 0, val imageUrl: String = "", val fileUrl: String = "", val fileName: String = "", val poll: ChatPoll? = null, val stickerUrl: String = "", val readAt: String = "", val audioPlayedAt: String = "")

    fun getMessages(token: String, username: String, peek: Boolean = false): List<MessageSummary> {
        val name = java.net.URLEncoder.encode(username.trim().removePrefix("@").lowercase(), "UTF-8")
        val response = request("GET", "/api/messages/" + name + if (peek) "?peek=1" else "", null, token)
        saveJson("messages:$name", response)
        return parseMessages(response)
    }

    fun getCachedMessages(username: String): List<MessageSummary> {
        val name = java.net.URLEncoder.encode(username.trim().removePrefix("@").lowercase(), "UTF-8")
        return savedJson("messages:$name")?.let { runCatching { parseMessages(it) }.getOrNull() } ?: emptyList()
    }

    private fun parseMessages(response: JSONObject): List<MessageSummary> {
        val items = response.optJSONArray("messages") ?: org.json.JSONArray()
        return (0 until items.length()).mapNotNull { index ->
            val item = items.optJSONObject(index) ?: return@mapNotNull null
            MessageSummary(item.optString("id"), item.optString("body"), item.optString("senderId"), item.optString("createdAt"), item.optString("audioUrl"), item.optInt("audioSeconds"), item.optString("imageUrl"), item.optString("fileUrl"), item.optString("fileName"), parseChatPoll(item.optJSONObject("poll")), item.optString("stickerUrl"), item.optString("readAt"), item.optString("audioPlayedAt"))
        }
    }

    /** Envia uma mensagem de voz: sobe o arquivo e manda a mensagem com a marca "qinbly:audio:<arquivo>:<segundos>". */
    fun sendVoiceMessage(context: Context, token: String, username: String, file: java.io.File, seconds: Int): JSONObject {
        val fileId = uploadPostMedia(context, token, Uri.fromFile(file), "voz.m4a", "audio/mp4", file.length(), "message_audio")
        return sendMessage(token, username, "qinbly:audio:" + fileId + ":" + seconds.coerceAtLeast(1))
    }

    /** Envia uma foto numa conversa: sobe como categoria `message_media` e manda "qinbly:img:<arquivo>". */
    fun sendImageMessage(context: Context, token: String, username: String, uri: Uri): JSONObject {
        val resolver = context.contentResolver
        val type = (resolver.getType(uri) ?: "image/jpeg").lowercase()
        require(type in setOf("image/jpeg", "image/png", "image/webp", "image/gif")) { "Esse tipo de foto não é aceito. Use JPG, PNG ou WebP." }
        val size = resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        require(size > 0) { "Não foi possível ler a foto." }
        val ext = when (type) { "image/png" -> "png"; "image/webp" -> "webp"; "image/gif" -> "gif"; else -> "jpg" }
        val fileId = uploadPostMedia(context, token, uri, "foto.$ext", type, size, "message_media")
        return sendMessage(token, username, "qinbly:img:" + fileId)
    }

    fun sendMessage(token: String, username: String, body: String): JSONObject {
        val name = java.net.URLEncoder.encode(username.trim().removePrefix("@").lowercase(), "UTF-8")
        return request("POST", "/api/messages/" + name, JSONObject().put("body", body.trim()), token)
    }

    data class NotificationSummary(
        val id: String,
        val kind: String,
        val entityId: String,
        val createdAt: String,
        val readAt: String,
        val actorUsername: String,
        val actorDisplayName: String,
        val actorAvatarUrl: String
    )

    fun getNotifications(token: String): List<NotificationSummary> {
        val response = request("GET", "/api/notifications", null, token)
        saveJson("notifications", response)
        return parseNotifications(response)
    }

    fun getCachedNotifications(): List<NotificationSummary> = savedJson("notifications")?.let { runCatching { parseNotifications(it) }.getOrNull() } ?: emptyList()

    private fun parseNotifications(response: JSONObject): List<NotificationSummary> {
        val items = response.optJSONArray("notifications") ?: org.json.JSONArray()
        return (0 until items.length()).mapNotNull { index ->
            val item = items.optJSONObject(index) ?: return@mapNotNull null
            val actor = item.optJSONObject("actor") ?: org.json.JSONObject()
            NotificationSummary(
                id = item.optString("id"),
                kind = item.optString("kind"),
                entityId = item.optString("entityId"),
                createdAt = item.optString("createdAt"),
                readAt = item.optString("readAt"),
                actorUsername = actor.optString("username"),
                actorDisplayName = actor.optString("displayName"),
                actorAvatarUrl = actor.optString("avatarUrl")
            )
        }
    }

    fun markNotificationRead(token: String, notificationId: String) {
        request("POST", "/api/notifications/" + java.net.URLEncoder.encode(notificationId, "UTF-8") + "/read", JSONObject(), token)
    }

    fun markNotificationsRead(token: String) {
        request("POST", "/api/notifications/read", JSONObject(), token)
    }

    data class UserSummary(
        val id: String, val username: String, val displayName: String,
        val bio: String, val avatarUrl: String, val verified: Boolean,
        val isFollowing: Boolean = false
    )

    /** Seguir uma conta privada vira pedido (ou cancela o pedido). Não muda o estado de "seguindo". */
    class FollowRequestException(message: String) : Exception(message)

    data class FollowRequest(val userId: String, val username: String, val displayName: String, val avatarUrl: String)

    fun getFollowRequests(token: String): List<FollowRequest> {
        val me = userIdFromToken(token) ?: return emptyList()
        val arr = org.json.JSONArray(rest(token, "GET", "follow_requests?target_id=eq.$me&select=requester_id,created_at,profiles!follow_requests_requester_id_fkey(username,display_name,avatar_path)&order=created_at.desc&limit=100"))
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i); val p = o.optJSONObject("profiles")
            FollowRequest(o.optString("requester_id"), p?.optString("username").orEmpty(), p?.optString("display_name").orEmpty(), pubUrl(p?.optString("avatar_path")))
        }
    }

    fun approveFollowRequest(token: String, requesterId: String) {
        rest(token, "POST", "rpc/approve_follow_request", JSONObject().put("requester", requesterId).toString())
    }

    fun rejectFollowRequest(token: String, requesterId: String) {
        val me = userIdFromToken(token) ?: return
        rest(token, "DELETE", "follow_requests?requester_id=eq.$requesterId&target_id=eq.$me")
    }

    /** Privacidade da conta: is_private, who_can_message, who_can_comment. */
    fun getPrivacy(token: String): JSONObject? {
        val me = userIdFromToken(token) ?: return null
        val arr = org.json.JSONArray(rest(token, "GET", "profiles?id=eq.$me&select=is_private,who_can_message,who_can_comment,who_can_add_community"))
        return arr.optJSONObject(0)
    }

    /** Perfil de outra pessoa é privado? (profiles é legível; qualquer falha conta como não privado.) */
    fun isProfilePrivate(token: String?, username: String): Boolean {
        return try {
            val t = token ?: storedAccessToken() ?: return false
            val name = java.net.URLEncoder.encode(username.trim().removePrefix("@").lowercase(), "UTF-8")
            org.json.JSONArray(rest(t, "GET", "profiles?username=eq.$name&select=is_private")).optJSONObject(0)?.optBoolean("is_private", false) ?: false
        } catch (_: Exception) { false }
    }

    fun setPrivacy(token: String, field: String, value: Any) {
        require(field in setOf("is_private", "who_can_message", "who_can_comment", "who_can_add_community"))
        val me = userIdFromToken(token) ?: throw IllegalStateException("Entre na sua conta primeiro.")
        rest(token, "PATCH", "profiles?id=eq.$me", JSONObject().put(field, value).toString(), "return=minimal")
    }

    /** Balão de mensagem de uma pessoa (vazio = padrão). Falha de rede devolve null para manter o que já estava na tela. */
    fun getChatBubble(token: String, username: String): String? {
        return try {
            val name = java.net.URLEncoder.encode(username.trim().removePrefix("@").lowercase(), "UTF-8")
            val row = org.json.JSONArray(rest(token, "GET", "profiles?username=eq.$name&select=chat_bubble")).optJSONObject(0) ?: return null
            if (row.isNull("chat_bubble")) "" else row.optString("chat_bubble", "")
        } catch (_: Exception) { null }
    }

    /** Meu balão de mensagem. */
    fun getMyChatBubble(token: String): String? {
        return try {
            val me = userIdFromToken(token) ?: return null
            val row = org.json.JSONArray(rest(token, "GET", "profiles?id=eq.$me&select=chat_bubble")).optJSONObject(0) ?: return null
            if (row.isNull("chat_bubble")) "" else row.optString("chat_bubble", "")
        } catch (_: Exception) { null }
    }

    fun setMyChatBubble(token: String, key: String) {
        val me = userIdFromToken(token) ?: throw IllegalStateException("Entre na sua conta primeiro.")
        rest(token, "PATCH", "profiles?id=eq.$me", JSONObject().put("chat_bubble", key).toString(), "return=minimal")
    }

    fun toggleFollow(token: String, userId: String): Boolean {
        require(token.isNotBlank() && userId.isNotBlank()) { "Conta ou sessão inválida para seguir." }
        // Conta privada: o banco decide se vira pedido. Se a função não existir/falhar, segue o caminho antigo.
        val decision = try { rest(token, "POST", "rpc/request_follow", JSONObject().put("target", userId).toString()).trim().trim('"') } catch (_: Exception) { "" }
        if (decision == "requested") throw FollowRequestException("Pedido enviado. Você passa a seguir quando a pessoa aprovar.")
        if (decision == "cancelled") throw FollowRequestException("Pedido de seguir cancelado.")
        val response = request("POST", "/api/users/" + userId + "/follow", JSONObject(), token)
        if (!response.has("following") || response.isNull("following")) {
            throw IllegalStateException("O servidor não confirmou a alteração de seguimento.")
        }
        return response.getBoolean("following")
    }

    fun heartbeatPresence(token: String): Int =
        request("POST", "/api/presence/heartbeat", JSONObject(), token).optInt("onlineCount", -1)

    fun getPublicProfile(username: String, token: String? = null, save: Boolean = false): JSONObject {
        val name = java.net.URLEncoder.encode(username.trim().removePrefix("@").lowercase(), "UTF-8")
        val response = request("GET", "/api/users/" + name, null, token ?: storedAccessToken())
        if (save) saveJson("profile:$name", response)
        return response
    }

    /** Perfil de outra pessoa visto da última vez (guardado no aparelho): dados e publicações para abrir na hora. */
    fun getCachedPublicProfile(username: String): Pair<JSONObject, List<PostSummary>>? {
        return try {
            val name = java.net.URLEncoder.encode(username.trim().removePrefix("@").lowercase(), "UTF-8")
            val response = savedJson("profile:$name") ?: return null
            val found = response.optJSONObject("user") ?: response.optJSONObject("profile") ?: response
            if (!found.has("username")) found.put("username", username.removePrefix("@"))
            found to parsePosts(response.optJSONArray("posts"), found)
        } catch (_: Exception) { null }
    }

    fun getConnections(username: String, type: String): List<UserSummary> {
        require(type == "followers" || type == "following") { "Tipo de lista inválido." }
        val name = java.net.URLEncoder.encode(username.trim().removePrefix("@").lowercase(), "UTF-8")
        val sessionToken = applicationContext?.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE)?.byAccount()?.getString("token", null)
        val response = request("GET", "/api/users/" + name + "/" + type, null, sessionToken)
        val users = response.optJSONArray("users") ?: org.json.JSONArray()
        return (0 until users.length()).mapNotNull { index ->
            val user = users.optJSONObject(index) ?: return@mapNotNull null
            UserSummary(
                id = user.optString("id"), username = user.optString("username"),
                displayName = user.optString("displayName", user.optString("display_name")),
                bio = user.optString("bio"), avatarUrl = user.optString("avatarUrl", user.optString("avatar_url")),
                verified = user.optBoolean("verified", user.optBoolean("is_verified")),
                isFollowing = user.optBoolean("isFollowing")
            )
        }
    }

    /**
     * Busca tolerante: "anarose" também acha "ana_rose" e "Ana Rose" (o texto digitado vira letras com curinga entre elas).
     * Só roda com 4+ letras; os resultados exatos vêm primeiro.
     */
    private fun fuzzyUsers(normalized: String, token: String?): List<UserSummary> {
        val compact = normalized.replace(Regex("[\\s_.]+"), "")
        if (compact.length < 4 || compact.length > 20) return emptyList()
        val pattern = compact.toCharArray().joinToString("%")
        return try {
            val response = request("GET", "/api/users/search?q=" + java.net.URLEncoder.encode(pattern, "UTF-8") + "&limit=30", token = token ?: storedAccessToken())
            val arr = response.optJSONArray("users") ?: org.json.JSONArray()
            (0 until arr.length()).mapNotNull { i ->
                val u = arr.optJSONObject(i) ?: return@mapNotNull null
                val username = u.optString("username").trim()
                if (username.isBlank()) return@mapNotNull null
                UserSummary(
                    id = u.optString("id").ifBlank { username }, username = username,
                    displayName = u.optString("displayName", u.optString("display_name")).ifBlank { username },
                    bio = u.optString("bio"), avatarUrl = u.optString("avatarUrl", u.optString("avatar_url")),
                    verified = u.optBoolean("verified", u.optBoolean("is_verified")), isFollowing = u.optBoolean("isFollowing")
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    fun searchUsers(query: String, token: String? = null): List<UserSummary> {
        val exact = searchUsersExact(query, token)
        val normalized = query.trim().removePrefix("@").trim()
        return (exact + fuzzyUsers(normalized, token)).distinctBy { it.username.lowercase() }
    }

    private fun searchUsersExact(query: String, token: String? = null): List<UserSummary> {
        val normalized = query.trim().removePrefix("@").trim()
        if (normalized.length < 2) return emptyList()
        val q = java.net.URLEncoder.encode(normalized, "UTF-8")
        // Envia a sessão atual para permitir renovação automática caso o backend rejeite o token expirado.
        val response = request("GET", "/api/search?q=" + q + "&limit=30", token = token ?: storedAccessToken())
        val users = response.optJSONArray("users") ?: org.json.JSONArray()
        return (0 until users.length()).mapNotNull { index ->
            val user = users.optJSONObject(index) ?: return@mapNotNull null
            val username = user.optString("username").trim()
            if (username.isBlank()) return@mapNotNull null
            UserSummary(
                id = user.optString("id").ifBlank { username },
                username = username,
                displayName = user.optString("displayName", user.optString("display_name")).ifBlank { username },
                bio = user.optString("bio"),
                avatarUrl = user.optString("avatarUrl", user.optString("avatar_url")),
                verified = user.optBoolean("verified", user.optBoolean("is_verified")),
                isFollowing = user.optBoolean("isFollowing")
            )
        }.distinctBy { it.username.lowercase() }
    }

    /** Resultado da busca completa: pessoas, publicações e hashtags que combinam com o texto. */
    data class SearchAll(val users: List<UserSummary>, val posts: List<PostSummary>, val tags: List<Pair<String, Int>>)

    fun searchAll(query: String, token: String? = null): SearchAll {
        val normalized = query.trim().removePrefix("@").trim()
        if (normalized.length < 2) return SearchAll(emptyList(), emptyList(), emptyList())
        val q = java.net.URLEncoder.encode(normalized, "UTF-8")
        val response = request("GET", "/api/search?q=" + q + "&limit=30", token = token ?: storedAccessToken())
        val usersArr = response.optJSONArray("users") ?: org.json.JSONArray()
        val users = (0 until usersArr.length()).mapNotNull { i ->
            val u = usersArr.optJSONObject(i) ?: return@mapNotNull null
            val username = u.optString("username").trim()
            if (username.isBlank()) return@mapNotNull null
            UserSummary(
                id = u.optString("id").ifBlank { username }, username = username,
                displayName = u.optString("displayName", u.optString("display_name")).ifBlank { username },
                bio = u.optString("bio"), avatarUrl = u.optString("avatarUrl", u.optString("avatar_url")),
                verified = u.optBoolean("verified", u.optBoolean("is_verified")), isFollowing = u.optBoolean("isFollowing")
            )
        }.let { exact -> (exact + fuzzyUsers(normalized, token)).distinctBy { it.username.lowercase() } }
        val tagsArr = response.optJSONArray("tags") ?: org.json.JSONArray()
        val tags = (0 until tagsArr.length()).mapNotNull { i -> tagsArr.optJSONObject(i)?.let { it.optString("tag") to it.optInt("posts") } }.filter { it.first.isNotBlank() }
        return SearchAll(users, parsePosts(response.optJSONArray("posts")), tags)
    }

    /** Conta uma visualização (uma por pessoa, por publicação e por dia). Falha em silêncio. */
    fun recordPostView(token: String, postId: String) {
        try { request("POST", "/api/posts/$postId/view", JSONObject(), token) } catch (_: Exception) { }
    }

    data class PostStats(val views: Int, val viewers: Int, val likes: Int, val comments: Int, val reposts: Int, val days: List<Pair<String, Int>>)

    fun getPostStats(token: String, postId: String): PostStats {
        val r = request("GET", "/api/posts/$postId/stats", null, token)
        val d = r.optJSONArray("days") ?: org.json.JSONArray()
        return PostStats(
            r.optInt("views"), r.optInt("viewers"), r.optInt("likes"), r.optInt("comments"), r.optInt("reposts"),
            (0 until d.length()).mapNotNull { i -> d.optJSONObject(i)?.let { it.optString("day") to it.optInt("views") } }
        )
    }

    data class Highlight(val id: String, val title: String, val mediaUrl: String, val mediaType: String, val caption: String)

    private fun parseHighlight(h: JSONObject) = Highlight(h.optString("id"), h.optString("title"), h.optString("mediaUrl"), h.optString("mediaType"), h.optString("caption"))

    fun getHighlights(username: String, token: String? = null): List<Highlight> {
        val u = java.net.URLEncoder.encode(username.removePrefix("@"), "UTF-8")
        val arr = request("GET", "/api/users/$u/highlights", null, token ?: storedAccessToken()).optJSONArray("highlights") ?: org.json.JSONArray()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseHighlight) }
    }

    fun createHighlight(token: String, storyId: String, title: String): Highlight =
        parseHighlight(request("POST", "/api/highlights", JSONObject().put("storyId", storyId).put("title", title), token).optJSONObject("highlight") ?: JSONObject())

    fun deleteHighlight(token: String, id: String) { request("DELETE", "/api/highlights/$id", JSONObject(), token) }

    /** Favoritos do perfil: cria (ou aumenta) o favorito com esse nome usando fotos já enviadas. A capa é a última foto adicionada. */
    fun createFavorite(token: String, title: String, fileIds: List<String>) {
        request("POST", "/api/highlights", JSONObject().put("title", title).put("mediaFileIds", org.json.JSONArray(fileIds)), token)
    }

    fun renameFavorite(token: String, title: String, newTitle: String) {
        request("POST", "/api/highlights/rename", JSONObject().put("title", title).put("newTitle", newTitle), token)
    }

    fun deleteFavorite(token: String, title: String) {
        request("POST", "/api/highlights/remove-group", JSONObject().put("title", title), token)
    }

    /** true se o token de acesso (JWT) já venceu ou vence em menos de 30 segundos. */
    private fun tokenExpired(token: String): Boolean = try {
        val payload = String(android.util.Base64.decode(token.split(".")[1], android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING), Charsets.UTF_8)
        val exp = JSONObject(payload).optLong("exp", 0L)
        exp > 0L && exp * 1000L < System.currentTimeMillis() + 30_000L
    } catch (_: Exception) { false }

    /**
     * Toda chamada com sessão renova o token ANTES de enviar se ele já venceu. Sem isso o servidor tratava a pessoa como
     * visitante e dava "permission denied" (comentar, curtir, ver comentários, feed só de perfis públicos).
     */
    private fun request(method: String, path: String, body: JSONObject? = null, token: String? = null, allowRefresh: Boolean = true): JSONObject {
        // Postou, apagou, viu ou mudou um story: a faixa guardada em memória fica velha e é buscada de novo na próxima vez.
        if (method != "GET" && path.startsWith("/api/stories")) QinblyStoryRings.trayAt = 0L
        var sendToken = token
        if (allowRefresh && !token.isNullOrBlank() && !path.startsWith("/api/auth") && !path.startsWith("/signin/") && tokenExpired(token)) {
            sendToken = try { renewExpiredSession(token) } catch (_: Exception) { token }
        }
        return requestRaw(method, path, body, sendToken, allowRefresh)
    }

    private fun requestRaw(method: String, path: String, body: JSONObject? = null, token: String? = null, allowRefresh: Boolean = true): JSONObject {
        val configuredBase = BuildConfig.API_BASE_URL.trim().trimEnd('/')
        // Rotas "/verify/..." ficam em outra função do Supabase (qinbly-verify), irmã da qinbly-api.
        val isVerify = path.startsWith("/verify/")
        // "/signin/username" é a função qinbly-login (entrar com nome de usuário), também irmã da qinbly-api.
        val isSignin = path.startsWith("/signin/")
        val base = if (isVerify) configuredBase.replace("/qinbly-api", "/qinbly-verify") else if (isSignin) configuredBase.replace("/qinbly-api", "/qinbly-login") else configuredBase
        val path = if (isVerify) path.removePrefix("/verify") else if (isSignin) "" else path
        require(!base.contains("configure-your-qinbly-api.example") && (base.startsWith("https://") || base.startsWith("http://10.0.2.2"))) {
            "Backend ainda não configurado. Defina API_BASE_URL no app/build.gradle.kts com a URL HTTPS publicada."
        }
        val connection = (URL(base + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 12000
            readTimeout = 12000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            if (!token.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        var finished = false
        try {
            if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val json = try { JSONObject(text) } catch (_: Exception) { JSONObject() }
            val cacheOk = method == "GET" && !path.startsWith("/api/auth")
            val cKey = cacheKey(token, base + path)
            if (cacheOk && status in 200..299) cachePut(cKey, text)
            else if (cacheOk && cacheable(status)) cacheGet(cKey)?.let { saved -> try { return JSONObject(saved) } catch (_: Exception) { } }
            if (status == 401 && allowRefresh && !token.isNullOrBlank() &&
                path != "/api/auth/refresh" && path != "/api/auth/google" &&
                path != "/api/auth/login" && path != "/api/auth/register") {
                val refreshedToken = renewExpiredSession(token)
                return request(method, path, body, refreshedToken, false)
            }
            if (status !in 200..299) {
                if (path == "/api/auth/google") {
                    // Show the server's exact HTTP status and raw response for Google login debugging.
                    throw IllegalStateException("HTTP $status — resposta do servidor: ${text.ifBlank { "(corpo vazio)" }}")
                }
                val serverMessage = json.optString("error").ifBlank { json.optString("message") }
                val diagnostic = if (path == "/api/posts" || path == "/api/files/upload-url" || path.endsWith("/complete")) {
                    "Falha ao publicar [${method} ${path}, HTTP ${status}]: " +
                        serverMessage.ifBlank { text.take(350).ifBlank { "Resposta vazia do servidor" } }
                } else serverMessage.ifBlank { "Falha na comunicação com o servidor (HTTP $status)." }
                throw IllegalStateException(diagnostic)
            }
            finished = true
            return json
        } catch (e: java.io.IOException) {
            if (method == "GET" && !path.startsWith("/api/auth")) cacheGet(cacheKey(token, base + path))?.let { saved -> try { return JSONObject(saved) } catch (_: Exception) { } }
            if (e is java.net.SocketTimeoutException) throw IllegalStateException("O servidor demorou para responder. Tente novamente.")
            if (e is java.net.UnknownHostException) throw IllegalStateException("Não foi possível encontrar o backend. Verifique a URL e a conexão.")
            throw e
        } finally {
            // Resposta lida por inteiro: não fecha a conexão, assim a próxima chamada reaproveita a mesma conexão segura (sem refazer o handshake).
            if (!finished) connection.disconnect()
        }
    }
    private fun jwtExpired(t: String): Boolean = try {
        val payload = String(android.util.Base64.decode(t.split(".")[1], android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP), Charsets.UTF_8)
        val exp = JSONObject(payload).optLong("exp", 0L)
        exp > 0L && exp * 1000L < System.currentTimeMillis() + 60_000L
    } catch (_: Exception) { false }

    /** Token de acesso válido para envio de arquivos: o PUT do upload não renova sozinho, então renova antes se já venceu. */
    internal fun freshToken(token: String): String {
        val stored = storedAccessToken()
        var t = if (!stored.isNullOrBlank() && stored != token && !jwtExpired(stored)) stored else token
        if (jwtExpired(t)) t = try { renewExpiredSession(t) } catch (_: Exception) { t }
        return t
    }
    private fun renewExpiredSession(expiredToken: String): String = synchronized(refreshLock) {
        val context = applicationContext
            ?: throw IllegalStateException("A sessão expirou. Abra novamente o aplicativo e entre na sua conta.")
        val prefs = context.getSharedPreferences("qinbly_session", Context.MODE_PRIVATE).byAccount()
        val currentToken = prefs.getString("token", null).orEmpty()
        if (currentToken.isNotBlank() && currentToken != expiredToken) return@synchronized currentToken
        val refreshToken = prefs.getString("refresh_token", null).orEmpty()
        if (refreshToken.isBlank()) {
            throw IllegalStateException("Sua sessão expirou. Entre novamente com o Google para continuar.")
        }
        val result = try {
            request("POST", "/api/auth/refresh", JSONObject().put("refreshToken", refreshToken), null, false)
        } catch (e: java.io.IOException) {
            // Sem rede não é sessão vencida: mantém o login e tenta de novo depois.
            throw IllegalStateException("Sem conexão com o servidor. Tente novamente.")
        } catch (_: Exception) {
            throw IllegalStateException("Sua sessão expirou. Entre novamente com o Google para continuar.")
        }
        val newToken = result.optString("token").ifBlank { result.optString("access_token") }
        val newRefreshToken = result.optString("refreshToken").ifBlank { result.optString("refresh_token") }
        if (newToken.isBlank() || newRefreshToken.isBlank()) {
            throw IllegalStateException("O servidor não conseguiu renovar sua sessão. Entre novamente com o Google.")
        }
        prefs.edit().putString("token", newToken).putString("refresh_token", newRefreshToken).apply()
        try {
            val accounts = org.json.JSONArray(prefs.getString("qinbly_accounts", "[]") ?: "[]")
            val username = prefs.getString("username", "").orEmpty()
            for (i in 0 until accounts.length()) {
                val account = accounts.optJSONObject(i) ?: continue
                if (account.optString("username").equals(username, true)) {
                    account.put("token", newToken)
                    account.put("refreshToken", newRefreshToken)
                }
            }
            prefs.edit().putString("qinbly_accounts", accounts.toString()).apply()
        } catch (_: Exception) { }
        newToken
    }

}
