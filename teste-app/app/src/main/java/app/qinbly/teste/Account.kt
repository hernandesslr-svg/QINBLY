package app.qinbly.teste

import android.media.MediaMetadataRetriever
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val NeutralBrush: Brush = SolidColor(Color(0xFF26222D))

fun handleOf(name: String): String = "@" + name.lowercase().filter { it.isLetterOrDigit() }.ifEmpty { "sonora" }

// ───────────── Primeira tela: Usuário ou Artista ─────────────
@Composable
private fun TypeCard(title: String, sub: String, perks: List<String>, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(shape).background(S.CARD)
            .border(if (selected) 2.dp else 1.dp, if (selected) S.PINK else S.LN, shape).clickable { onClick() }.padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(if (selected) PinkBrush else NeutralBrush),
                contentAlignment = Alignment.Center
            ) { Ic(icon, 26.dp, Color.White) }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                T(title, 20f, true, S.TX)
                T(sub, 14f, false, S.MU)
            }
            Box(
                modifier = Modifier.size(24.dp).clip(CircleShape).border(2.dp, if (selected) S.PINK else Color(0xFF5A5565), CircleShape),
                contentAlignment = Alignment.Center
            ) { if (selected) Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(S.PINK)) }
        }
        Spacer(Modifier.height(8.dp))
        perks.forEach { p ->
            Row(modifier = Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Ic(Ico.Check, 18.dp, S.PINK)
                Spacer(Modifier.width(8.dp))
                T(p, 15f, false, Color(0xFFD8D3E2))
            }
        }
    }
}

@Composable
fun WelcomeScreen(c: Ctx) {
    var type by remember { mutableStateOf("user") }
    var name by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("Pop") }
    Page {
        Column(modifier = Modifier.fillMaxWidth().padding(top = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Logo()
            T("Como você vai usar?", 28f, true, S.TX, Modifier.padding(top = 22.dp), center = true)
            T("Escolha o tipo de perfil. Dá para mudar depois.", 15f, false, S.MU, Modifier.padding(top = 6.dp), center = true)
        }
        Spacer(Modifier.height(16.dp))
        TypeCard("Usuário", "Para quem quer ouvir", listOf("Ouvir, curtir e salvar", "Criar playlists", "Seguir artistas"), Ico.Headphones, type == "user") { type = "user" }
        TypeCard("Artista", "Para quem quer publicar", listOf("Tudo do usuário", "Publicar músicas", "Postar no Mix"), Ico.Mic, type == "artist") { type = "artist" }
        T(if (type == "artist") "Nome artístico" else "Seu nome", 14f, true, S.MU, Modifier.padding(start = 18.dp, top = 14.dp, bottom = 6.dp))
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            InputField(name, { name = it }, if (type == "artist") "Como você quer aparecer" else "Como devemos te chamar?")
        }
        if (type == "artist") {
            T("Gênero principal", 14f, true, S.MU, Modifier.padding(start = 18.dp, top = 14.dp))
            ChipRow { Catalog.genres.forEach { g -> PinkChip(g, genre == g) { genre = g } } }
        }
        Box(modifier = Modifier.padding(16.dp)) {
            PinkButton("Continuar", modifier = Modifier.fillMaxWidth()) {
                val nm = name.trim()
                if (nm.isEmpty()) {
                    c.toast("Escreva o seu nome.")
                } else {
                    c.app.name = nm
                    if (type == "artist") c.app.becomeArtist(genre) else { c.app.accountType = "user"; c.app.save() }
                }
            }
        }
        T("App de teste: nada é enviado para um servidor, tudo fica só neste aparelho.", 13f, false, S.MU, Modifier.padding(horizontal = 30.dp), center = true)
    }
}

// ───────────── Perfil ─────────────
@Composable
private fun RowScope.Stat(n: String, label: String) {
    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        T(n, 21f, true, S.TX)
        T(label, 13f, false, S.MU)
    }
}

@Composable
private fun ProfileRow(icon: ImageVector, title: String, sub: String = "", onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(NeutralBrush), contentAlignment = Alignment.Center) { Ic(icon, 22.dp, S.TX) }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            T(title, 17f, true, S.TX)
            if (sub.isNotEmpty()) T(sub, 14f, false, S.MU)
        }
        Ic(Ico.ChevR, 20.dp, S.MU)
    }
}

@Composable
fun ProfileScreen(c: Ctx) {
    val a = c.app
    Page(glow = true) {
        DetailBar(c, "Perfil") { IconBtn(Ico.Gear, onClick = { c.nav.open("settings") }) }
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Avatar(1, 104.dp)
            Row(modifier = Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                T(a.name, 26f, true, S.TX, maxLines = 1)
                if (a.isArtist) {
                    Spacer(Modifier.width(8.dp))
                    Verified(20.dp)
                }
                Box(modifier = Modifier.size(40.dp).clip(CircleShape).clickable { c.sheet("name") }, contentAlignment = Alignment.Center) { Ic(Ico.Edit, 20.dp, S.MU) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                T(handleOf(a.name), 14f, false, S.MU)
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (a.isArtist) PinkBrush else NeutralBrush).padding(horizontal = 10.dp, vertical = 2.dp)) {
                    T(if (a.isArtist) "Artista" else "Usuário", 12f, true, Color.White)
                }
            }
        }
        val statShape = RoundedCornerShape(16.dp)
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp).fillMaxWidth().clip(statShape).background(S.CARD).border(1.dp, S.LN, statShape).padding(vertical = 12.dp)) {
            if (a.isArtist) {
                Stat(a.myTracks.size.toString(), "Músicas")
                Stat(a.myPosts.size.toString(), "Publicações")
                Stat(a.playlists.size.toString(), "Playlists")
            } else {
                Stat(a.playlists.size.toString(), "Playlists")
                Stat(a.liked.size.toString(), "Curtidas")
                Stat(a.followed.size.toString(), "Seguindo")
            }
        }
        if (a.isArtist) {
            Row(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PinkButton("Publicar", Ico.Plus, Modifier.weight(1f)) { c.nav.open("publish") }
                GhostButton("Editar perfil", modifier = Modifier.weight(1f)) { c.sheet("name") }
            }
        }
        val planShape = RoundedCornerShape(16.dp)
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp).fillMaxWidth().clip(planShape).background(S.CARD).border(1.dp, S.LN, planShape)
                .clickable { c.nav.goTab(Tab.Premium) }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Ic(Ico.Crown, 26.dp, S.PINK)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                T(if (a.premium) "Plano Premium ${a.plan}" else "Plano Grátis", 16f, true, S.TX)
                T(if (a.premium) "Gerenciar assinatura" else "Conhecer o Premium", 14f, false, S.MU)
            }
            Ic(Ico.ChevR, 20.dp, S.MU)
        }
        ProfileRow(Ico.Heart, "Músicas curtidas", "${a.liked.size}") { c.openPlaylist("liked") }
        ProfileRow(Ico.Library, "Minhas playlists", "${a.playlists.size}") { c.nav.libTab = "Playlists"; c.nav.goTab(Tab.Library) }
        ProfileRow(Ico.Save, "Publicações salvas", "${a.savedPosts.size}") { c.nav.libTab = "Salvos"; c.nav.goTab(Tab.Library) }
        ProfileRow(Ico.Wave, "Qualidade do áudio", a.quality) { c.nav.open("settings") }

        if (a.isArtist) {
            Section("Suas músicas")
            if (a.myTracks.isEmpty()) {
                T("Você ainda não publicou nada. Toque em Publicar para enviar a primeira música.", 15f, false, S.MU, Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
            }
            val ids = a.myTracks.map { it.id }
            ids.forEachIndexed { i, id -> TrackRow(c, id, ids, i, onRemove = { a.removeTrack(id); c.toast("Música removida") }) }
            Section("Suas publicações")
            if (a.myPosts.isEmpty()) {
                T("Suas publicações no Mix aparecem aqui.", 15f, false, S.MU, Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
            }
            a.myPosts.toList().forEach { p ->
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        T(p.text.replace("\n", " "), 15f, false, S.TX, maxLines = 2)
                        T(p.kind + " · " + p.ago, 13f, false, S.MU)
                    }
                    Box(modifier = Modifier.size(44.dp).clip(CircleShape).clickable { a.removePost(p.id); c.toast("Publicação removida") }, contentAlignment = Alignment.Center) { Ic(Ico.Trash, 22.dp, S.MU) }
                }
            }
            Box(modifier = Modifier.padding(16.dp)) {
                GhostButton("Voltar para conta de usuário", modifier = Modifier.fillMaxWidth()) {
                    a.accountType = "user"; a.save(); c.toast("Agora você é só usuário.")
                }
            }
        } else {
            Box(modifier = Modifier.padding(16.dp)) {
                GhostButton("Quero ser artista", Ico.Upload, Modifier.fillMaxWidth()) {
                    a.becomeArtist(a.artistGenre)
                    c.toast("Pronto! Agora você pode publicar.")
                }
            }
        }
    }
}

// ───────────── Publicar (só artista) ─────────────
@Composable
private fun SwitchRow(text: String, sub: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            T(text, 16f, false, S.TX)
            if (sub.isNotEmpty()) T(sub, 13f, false, S.MU)
        }
        Switch(
            checked = on, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = S.PINK, checkedThumbColor = Color.White, uncheckedTrackColor = Color(0xFF3A3642), uncheckedThumbColor = Color.White, uncheckedBorderColor = Color(0xFF3A3642))
        )
    }
}

@Composable
private fun Label(text: String) {
    T(text, 13f, true, S.MU, Modifier.padding(start = 18.dp, top = 14.dp, bottom = 6.dp))
}

@Composable
private fun CoverPicker(selected: Int, onPick: (Int) -> Unit) {
    ChipRow {
        for (i in 0 until 7) {
            Box(
                modifier = Modifier.size(58.dp).clip(RoundedCornerShape(14.dp))
                    .border(if (selected == i) 3.dp else 0.dp, if (selected == i) Color.White else Color.Transparent, RoundedCornerShape(14.dp))
                    .clickable { onPick(i) }
            ) { Art(i, Modifier.size(58.dp), RoundedCornerShape(14.dp)) }
        }
    }
}

@Composable
fun PublishScreen(c: Ctx) {
    val ctx = LocalContext.current
    var tab by remember { mutableStateOf("Música") }
    var title by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf(c.app.artistGenre) }
    var cover by remember { mutableStateOf(1) }
    var explicit by remember { mutableStateOf(false) }
    var announce by remember { mutableStateOf(true) }
    var rights by remember { mutableStateOf(false) }
    var fileName by remember { mutableStateOf("") }
    var fileDur by remember { mutableStateOf(0) }
    var postText by remember { mutableStateOf("") }
    var postKind by remember { mutableStateOf("Novidade") }
    var postTrack by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            var nm = ""
            try {
                ctx.contentResolver.query(uri, null, null, null, null)?.use { cur ->
                    val i = cur.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (i >= 0 && cur.moveToFirst()) nm = cur.getString(i) ?: ""
                }
            } catch (_: Exception) { }
            var secs = 0
            try {
                val r = MediaMetadataRetriever()
                r.setDataSource(ctx, uri)
                secs = ((r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) / 1000L).toInt()
                r.release()
            } catch (_: Exception) { }
            fileName = if (nm.isBlank()) "áudio escolhido" else nm
            fileDur = secs
            if (title.isBlank()) title = fileName.substringBeforeLast('.')
        }
    }

    Page(glow = true) {
        DetailBar(c, "Publicar")
        if (!c.app.isArtist) {
            T("Só contas de artista podem publicar. Abra o seu perfil e toque em “Quero ser artista”.", 16f, false, S.MU, Modifier.padding(24.dp), center = true)
            return@Page
        }
        ChipRow {
            PinkChip("Música", tab == "Música", Ico.Note) { tab = "Música" }
            PinkChip("Publicação no Mix", tab == "Mix", Ico.Wave) { tab = "Mix" }
        }
        if (tab == "Música") {
            val boxShape = RoundedCornerShape(18.dp)
            Row(
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(boxShape).border(1.5.dp, if (fileName.isEmpty()) Color(0xFF5A5565) else S.PINK, boxShape)
                    .clickable { picker.launch(arrayOf("audio/*")) }.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Ic(if (fileName.isEmpty()) Ico.Upload else Ico.Note, 30.dp, if (fileName.isEmpty()) S.TX else S.PINK)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    T(if (fileName.isEmpty()) "Escolher arquivo de áudio" else fileName, 16f, true, S.TX, maxLines = 1)
                    T(if (fileName.isEmpty()) "MP3, WAV, M4A ou FLAC do seu aparelho" else if (fileDur > 0) mmss(fileDur) else "Toque para trocar", 13f, false, S.MU)
                }
            }
            Label("Capa")
            CoverPicker(cover) { cover = it }
            Label("Título")
            Box(modifier = Modifier.padding(horizontal = 16.dp)) { InputField(title, { title = it }, "Nome da música") }
            Label("Gênero")
            ChipRow { Catalog.genres.forEach { g -> PinkChip(g, genre == g) { genre = g } } }
            SwitchRow("Conteúdo explícito", "Marque se a letra tem palavrões", explicit) { explicit = it }
            SwitchRow("Avisar no Mix", "Cria uma publicação de lançamento", announce) { announce = it }
            Row(modifier = Modifier.fillMaxWidth().clickable { rights = !rights }.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = rights, onCheckedChange = { rights = it }, colors = CheckboxDefaults.colors(checkedColor = S.PINK, uncheckedColor = Color(0xFF8A8596), checkmarkColor = Color.White))
                T("Confirmo que a música é minha ou que tenho autorização para publicá-la.", 14f, false, S.TX, Modifier.weight(1f))
            }
            Box(modifier = Modifier.padding(16.dp)) {
                PinkButton("Publicar música", modifier = Modifier.fillMaxWidth()) {
                    if (title.isBlank()) c.toast("Dê um título para a música.")
                    else if (fileName.isEmpty()) c.toast("Escolha o arquivo de áudio.")
                    else if (!rights) c.toast("Confirme que você tem os direitos da música.")
                    else {
                        val t = c.app.publishTrack(title.trim(), genre, explicit, cover, if (fileDur > 0) fileDur else 180)
                        if (announce) c.app.publishPost("Lançamento", "Saiu “" + t.title + "”! Ouve aí. 🎵", t.id)
                        c.toast("Música publicada!")
                        c.nav.back()
                    }
                }
            }
            T("No app de teste o som continua sendo de exemplo; só o nome e a duração vêm do seu arquivo.", 13f, false, S.MU, Modifier.padding(horizontal = 24.dp), center = true)
        } else {
            Label("O que você quer contar?")
            val areaShape = RoundedCornerShape(14.dp)
            Box(
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().defaultMinSize(minHeight = 120.dp).clip(areaShape)
                    .background(Color(0xFF241F2B)).padding(horizontal = 14.dp, vertical = 13.dp)
            ) {
                if (postText.isEmpty()) T("Escreva sua publicação", 16f, false, S.MU)
                BasicTextField(
                    value = postText, onValueChange = { postText = it },
                    textStyle = TextStyle(color = S.TX, fontSize = 16.sp),
                    cursorBrush = SolidColor(S.TX),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Label("Tipo")
            ChipRow { listOf("Novidade", "Bastidores", "Clipe", "Lançamento").forEach { k -> PinkChip(k, postKind == k) { postKind = k } } }
            if (c.app.myTracks.isNotEmpty()) {
                Label("Anexar uma música sua (opcional)")
                ChipRow {
                    PinkChip("Nenhuma", postTrack.isEmpty()) { postTrack = "" }
                    c.app.myTracks.toList().forEach { t -> PinkChip(t.title, postTrack == t.id) { postTrack = t.id } }
                }
            }
            Box(modifier = Modifier.padding(16.dp)) {
                PinkButton("Publicar no Mix", modifier = Modifier.fillMaxWidth()) {
                    if (postText.isBlank()) c.toast("Escreva algo para publicar.")
                    else {
                        c.app.publishPost(postKind, postText.trim(), if (postTrack.isEmpty()) null else postTrack)
                        c.toast("Publicado no Mix!")
                        c.nav.goTab(Tab.Mix)
                    }
                }
            }
        }
    }
}
