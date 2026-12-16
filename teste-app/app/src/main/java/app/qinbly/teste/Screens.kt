package app.qinbly.teste

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

// Todos os nomes, textos e números abaixo são EXEMPLOS (app de teste, sem servidor).

// ───────────── 1. Início (feed em tela cheia) ─────────────
data class Post(val user: String, val caption: String, val likes: String, val comments: String, val idx: Int)

private val POSTS = listOf(
    Post("usuario1", "Legenda do vídeo e texto da publicação, tudo junto no mesmo post.", "12 mil", "340", 0),
    Post("usuario2", "Outro exemplo de publicação, com vídeo e legenda.", "8,4 mil", "120", 1),
    Post("usuario3", "Mais um exemplo para você rolar o feed.", "3 mil", "58", 2),
    Post("usuario4", "Último exemplo de publicação.", "950", "12", 3)
)

@Composable
fun HomeScreen(onSearch: () -> Unit, onBell: () -> Unit) {
    var seg by remember { mutableStateOf(2) }
    var commentsOpen by remember { mutableStateOf(false) }
    val pager = rememberPagerState(pageCount = { POSTS.size })
    BackHandler(enabled = commentsOpen) { commentsOpen = false }
    Box(modifier = Modifier.fillMaxSize()) {
        VerticalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            PostPage(POSTS[page]) { commentsOpen = true }
        }
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().height(52.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Seguindo", "Novos", "Mix").forEachIndexed { i, t -> Chip(t, seg == i, true) { seg = i } }
            }
            RoundIcon(Ico.Search, onSearch)
            Spacer(Modifier.width(8.dp))
            RoundIcon(Ico.Bell, onBell)
        }
        if (commentsOpen) CommentsSheet { commentsOpen = false }
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0x59000000)).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { Ic(icon, 24.dp, Color.White) }
}

@Composable
private fun Action(icon: ImageVector, label: String, tint: Color = Color.White, onClick: () -> Unit) {
    Column(
        modifier = Modifier.padding(bottom = 16.dp).clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Ic(icon, 32.dp, tint)
        T(label, 11.5f, true, Color.White)
    }
}

@Composable
private fun PostPage(p: Post, onComments: () -> Unit) {
    var liked by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    var follow by remember { mutableStateOf(false) }
    var less by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxSize()) {
        VideoBox(p.idx, Modifier.fillMaxSize())
        Box(
            modifier = Modifier.fillMaxWidth().height(140.dp).align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(Color(0xAA000000), Color.Transparent)))
        )
        Box(
            modifier = Modifier.fillMaxWidth().height(300.dp).align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
        )
        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Action(if (liked) Ico.HeartF else Ico.Heart, p.likes, if (liked) Q.HEART else Color.White) { liked = !liked }
            Action(Ico.Comment, p.comments) { onComments() }
            Action(Ico.Send, "Enviar") { }
            Action(if (saved) Ico.SaveF else Ico.Save, "Salvar") { saved = !saved }
        }
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(start = 14.dp, end = 84.dp, bottom = 22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(p.idx, 38.dp)
                Spacer(Modifier.width(10.dp))
                T(p.user, 15f, true, Color.White)
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, if (follow) Color(0x66FFFFFF) else Color(0xCCFFFFFF), RoundedCornerShape(14.dp))
                        .clickable { follow = !follow }
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) { T(if (follow) "Seguindo" else "Seguir", 12.5f, true, Color.White) }
            }
            Spacer(Modifier.height(8.dp))
            T(p.caption, 14f, false, Color.White, Modifier, 3)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Ic(Ico.Music, 15.dp, Color.White)
                Spacer(Modifier.width(6.dp))
                T("Som original · ${p.user}", 12.5f, false, Color.White)
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x2EFFFFFF))
                    .clickable { less = true }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) { T(if (less) "Vamos mostrar menos disso" else "Ver menos disso", 12.5f, true, Color.White) }
        }
    }
}

// ───────────── 3. Comentários (folha de baixo) ─────────────
private data class Cm(val name: String, val text: String, val time: String, val idx: Int, val sub: Boolean = false, val pin: Boolean = false)

@Composable
fun CommentsSheet(onClose: () -> Unit) {
    val list = remember {
        mutableStateListOf(
            Cm("Maria", "Comentário de exemplo, bem normal.", "2 h", 1, false, true),
            Cm("usuario1", "Resposta ao comentário.", "1 h", 2, true),
            Cm("João", "Outro comentário.", "45 min", 3),
            Cm("Ana", "Mais um comentário aqui.", "30 min", 4)
        )
    }
    var text by remember { mutableStateOf("") }
    Box(modifier = Modifier.fillMaxSize().background(Color(0x99000000)).tap { onClose() }) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.72f)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(Q.BG)
                .tap { }
                .imePadding()
        ) {
            Box(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.width(40.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF555555)))
            }
            T("${340 + list.size - 4} comentários", 15f, true, Q.TX, Modifier.fillMaxWidth().padding(vertical = 14.dp), 1)
            LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
                items(list) { c -> CommentRow(c) }
            }
            Row(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Avatar(0, 36.dp)
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) { TextBox(text, { text = it }, "Adicione um comentário...", height = 46.dp) }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).clickable {
                        if (text.isNotBlank()) {
                            list.add(Cm("você", text.trim(), "agora", 0))
                            text = ""
                        }
                    },
                    contentAlignment = Alignment.Center
                ) { Ic(if (text.isBlank()) Ico.Smile else Ico.Send, 24.dp, if (text.isBlank()) Q.SOFT else Q.ACC) }
            }
        }
    }
}

@Composable
private fun CommentRow(c: Cm) {
    var liked by remember { mutableStateOf(false) }
    Row(modifier = Modifier.fillMaxWidth().padding(start = if (c.sub) 46.dp else 0.dp, bottom = 16.dp)) {
        Avatar(c.idx, if (c.sub) 28.dp else 36.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row {
                T(c.name, 13f, true)
                T("  ${c.time}${if (c.pin) " · Fixado" else ""}", 13f, false, Q.MU)
            }
            T(c.text, 14f)
            T("Responder", 12.5f, false, Q.MU, Modifier.padding(top = 4.dp))
        }
        Column(modifier = Modifier.clickable { liked = !liked }, horizontalAlignment = Alignment.CenterHorizontally) {
            Ic(if (liked) Ico.HeartF else Ico.Heart, 18.dp, if (liked) Q.HEART else Q.MU)
            T(if (liked) "13" else "12", 11f, false, Q.MU)
        }
    }
}

// ───────────── 2. Buscar ─────────────
@Composable
fun SearchScreen() {
    var q by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(0) }
    val follow = remember { mutableStateListOf(false, false) }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
        Spacer(Modifier.height(10.dp))
        TextBox(q, { q = it }, "Buscar vídeo ou @usuário", lead = Ico.Search, height = 44.dp)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Publicações", "Pessoas", "Hashtags", "Sons").forEachIndexed { i, t -> Chip(t, kind == i) { kind = i } }
        }
        Spacer(Modifier.height(16.dp))
        T("Em alta agora", 17f, true)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (i in 0 until 3) VideoBox(i, Modifier.weight(1f).height(150.dp).clip(RoundedCornerShape(6.dp)))
        }
        Spacer(Modifier.height(18.dp))
        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Q.CARD).padding(14.dp)) {
            T("DESAFIO DA SEMANA", 11f, true, Q.MU)
            T("#nomedodesafio", 16f, true)
        }
        Spacer(Modifier.height(16.dp))
        T("Sugestões de pessoas", 17f, true)
        Spacer(Modifier.height(10.dp))
        for (i in 0 until 2) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(i + 1, 44.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    T("usuario${i + 2}", 15f, true)
                    T("@usuario${i + 2}", 12.5f, false, Q.MU)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (follow[i]) Q.FIELD else Q.TX)
                        .clickable { follow[i] = !follow[i] }
                        .padding(horizontal = 18.dp, vertical = 7.dp)
                ) { T(if (follow[i]) "Seguindo" else "Seguir", 13f, true, if (follow[i]) Q.TX else Q.BG) }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

// ───────────── 4. Mensagens ─────────────
private data class Conv(val name: String, val last: String, val time: String, val idx: Int, val unread: Boolean)

private val CONVS = listOf(
    Conv("Maria", "Oi, tudo bem?", "agora", 1, true),
    Conv("João", "Viu o vídeo?", "1 h", 2, true),
    Conv("Ana", "Figurinha", "ontem", 3, false),
    Conv("Pedro", "Áudio", "2 d", 4, false),
    Conv("Lucas", "Beleza!", "3 d", 0, false)
)

@Composable
fun MessagesScreen(onOpen: (String, Int) -> Unit) {
    var q by remember { mutableStateOf("") }
    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            T("Mensagens", 28f, true)
            Spacer(Modifier.height(12.dp))
            TextBox(q, { q = it }, "Buscar", lead = Ico.Search, height = 42.dp)
            Spacer(Modifier.height(14.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier.size(62.dp).clip(CircleShape).border(1.5.dp, Color(0xFF666666), CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Ic(Ico.Plus, 26.dp) }
                        T("Criar", 11f, false, Q.TX, Modifier.padding(top = 3.dp))
                    }
                }
                items(listOf(1, 2, 3)) { i ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(modifier = Modifier.size(62.dp).clip(CircleShape).border(2.dp, Q.ACC, CircleShape), contentAlignment = Alignment.Center) {
                            Avatar(i, 54.dp)
                        }
                        T("user$i", 11f, false, Q.TX, Modifier.padding(top = 3.dp))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Q.LN))
        }
        items(CONVS) { c ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onOpen(c.name, c.idx) }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Avatar(c.idx, 54.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    T(c.name, 15f, c.unread)
                    T("${c.last} · ${c.time}", 13f, false, if (c.unread) Q.TX else Q.MU, Modifier, 1)
                }
                if (c.unread) Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Q.ACC))
            }
        }
    }
}

// ───────────── 5. Conversa ─────────────
private data class Msg(val text: String, val mine: Boolean, val video: Boolean = false)

@Composable
fun ChatScreen(name: String, idx: Int, onBack: () -> Unit) {
    val msgs = remember {
        mutableStateListOf(
            Msg("Oi, tudo bem?", false),
            Msg("Tudo! E você?", true),
            Msg("", false, true),
            Msg("Olha esse vídeo", true),
            Msg("Muito bom 😂", false)
        )
    }
    var text by remember { mutableStateOf("") }
    val state = rememberLazyListState()
    LaunchedEffect(msgs.size) { state.animateScrollToItem(msgs.size + 1) }
    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(40.dp).clip(CircleShape).clickable { onBack() }, contentAlignment = Alignment.Center) { Ic(Ico.Back, 26.dp) }
            Avatar(idx, 38.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                T(name, 15f, true)
                T("@${name.lowercase()}", 12f, false, Q.MU)
            }
            Ic(Ico.Info, 26.dp)
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Q.LN))
        LazyColumn(state = state, modifier = Modifier.weight(1f).padding(horizontal = 14.dp)) {
            item { Spacer(Modifier.height(12.dp)) }
            items(msgs) { m ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = if (m.mine) Arrangement.End else Arrangement.Start
                ) {
                    if (m.video) {
                        VideoBox(2, Modifier.size(width = 150.dp, height = 200.dp).clip(RoundedCornerShape(14.dp)))
                    } else {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 280.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (m.mine) Q.MINE else Q.FIELD)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) { T(m.text, 15f) }
                    }
                }
            }
            item { T("Visto", 11f, false, Q.MU, Modifier.fillMaxWidth().padding(bottom = 8.dp), 1) }
        }
        Row(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(Q.FIELD), contentAlignment = Alignment.Center) { Ic(Ico.Plus, 24.dp) }
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) { TextBox(text, { text = it }, "Mensagem…", height = 44.dp) }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(Q.FIELD).clickable {
                    if (text.isNotBlank()) {
                        msgs.add(Msg(text.trim(), true))
                        text = ""
                    }
                },
                contentAlignment = Alignment.Center
            ) { Ic(if (text.isBlank()) Ico.Mic else Ico.Send, 22.dp) }
        }
    }
}

// ───────────── 6. Perfil ─────────────
@Composable
fun ProfileScreen(p: ProfileData, onEdit: () -> Unit, onMenu: () -> Unit, onBell: () -> Unit) {
    var tab by remember { mutableStateOf(0) }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.End) {
            Box(modifier = Modifier.size(40.dp).clip(CircleShape).clickable { onBell() }, contentAlignment = Alignment.Center) { Ic(Ico.Bell, 26.dp) }
            Box(modifier = Modifier.size(40.dp).clip(CircleShape).clickable { onMenu() }, contentAlignment = Alignment.Center) { Ic(Ico.Menu, 26.dp) }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(90.dp).clip(CircleShape).border(3.dp, Q.ACC, CircleShape), contentAlignment = Alignment.Center) { Avatar(0, 80.dp) }
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceAround) {
                Stat("48", "Posts")
                Stat("1,2 mil", "Seguidores")
                Stat("310", "Seguindo")
            }
        }
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            T(p.name, 17f, true)
            T("@${p.user}", 13f, false, Q.MU)
            Spacer(Modifier.height(6.dp))
            T(p.bio, 14f)
        }
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(21.dp)).background(Color(0xFF2A2A2E)).clickable { onEdit() },
                contentAlignment = Alignment.Center
            ) { T("Editar perfil", 14f, true) }
            Box(
                modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(21.dp)).border(1.dp, Color(0xFF3A3A40), RoundedCornerShape(21.dp)),
                contentAlignment = Alignment.Center
            ) { T("Compartilhar", 14f, true) }
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (i in 0 until 4) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.size(58.dp).clip(CircleShape).background(Color(0xFF2A2A30)).border(2.dp, Color(0xFF333333), CircleShape))
                    T("Destaque", 11f, false, Q.TX, Modifier.padding(top = 3.dp))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            val icons = listOf(Ico.Grid, Ico.Play, Ico.Repost, Ico.Save)
            icons.forEachIndexed { i, ic ->
                Column(modifier = Modifier.weight(1f).clickable { tab = i }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.height(42.dp), contentAlignment = Alignment.Center) { Ic(ic, 24.dp, if (tab == i) Q.TX else Q.MU) }
                    Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(if (tab == i) Q.TX else Color.Transparent))
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Q.LN))
        for (r in 0 until 2) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (c in 0 until 3) VideoBox(r * 3 + c + tab, Modifier.weight(1f).height(130.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Stat(n: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        T(n, 17f, true)
        T(label, 12f, false, Q.MU)
    }
}

// ───────────── 7. Notificações ─────────────
@Composable
fun NotificationsScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Header("Notificações", onBack)
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            T("NOVAS", 12f, true, Q.MU, Modifier.padding(vertical = 4.dp))
            NotifRow("Maria", "curtiu seu vídeo", "2 min", 1)
            NotifRow("João", "comentou: muito bom!", "10 min", 2)
            T("ANTERIORES", 12f, true, Q.MU, Modifier.padding(top = 14.dp, bottom = 4.dp))
            NotifRow("Ana", "começou a seguir você", "ontem", 3)
            NotifRow("Pedro", "mencionou você", "2 d", 4)
            NotifRow("Lucas", "curtiu seu comentário", "3 d", 0)
        }
    }
}

@Composable
private fun NotifRow(name: String, what: String, time: String, idx: Int) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(idx, 46.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            T("$name $what", 14f, false)
            T(time, 12.5f, false, Q.MU)
        }
        VideoBox(idx, Modifier.size(46.dp).clip(RoundedCornerShape(6.dp)))
    }
}

// ───────────── 8. Configurações ─────────────
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    var q by remember { mutableStateOf("") }
    var logout by remember { mutableStateOf(false) }
    BackHandler(enabled = logout) { logout = false }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Header("Configurações", onBack)
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                TextBox(q, { q = it }, "Buscar configurações...", lead = Ico.Search, height = 42.dp)
                Spacer(Modifier.height(6.dp))
                SettingRow(Ico.User, "Conta", "E-mail, senha, trocar de conta")
                SettingRow(Ico.Hide, "Privacidade", "Conta privada, bloqueados, silenciados")
                SettingRow(Ico.Msg, "Mensagens", "Quem pode te enviar mensagem")
                SettingRow(Ico.Bell, "Notificações", "")
                SettingRow(Ico.Play, "Desempenho", "Cache e dados")
                SettingRow(Ico.Image, "Aparência", "Tema escuro ou claro")
                SettingRow(Ico.Info, "Ajuda", "Reportar problema, termos, privacidade")
                T("Sair", 15f, true, Q.RED, Modifier.fillMaxWidth().clickable { logout = true }.padding(vertical = 16.dp))
            }
        }
        if (logout) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0x99000000)).tap { logout = false }) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        .background(Q.CARD)
                        .tap { }
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Avatar(0, 60.dp)
                    Spacer(Modifier.height(8.dp))
                    T("Seu nome", 16f, true)
                    T("@voce", 13f, false, Q.MU)
                    Spacer(Modifier.height(12.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Q.LN))
                    T("Mudar de conta", 16f, true, Q.TX, Modifier.fillMaxWidth().clickable { logout = false }.padding(vertical = 16.dp), 1)
                    T("Sair", 16f, true, Q.RED, Modifier.fillMaxWidth().clickable { logout = false }.padding(vertical = 16.dp), 1)
                    T("Cancelar", 16f, false, Q.TX, Modifier.fillMaxWidth().clickable { logout = false }.padding(vertical = 16.dp), 1)
                    T("Deseja mesmo sair?", 12f, false, Q.MU)
                }
            }
        }
    }
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, sub: String) {
    Row(modifier = Modifier.fillMaxWidth().clickable { }.padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Ic(icon, 24.dp, Q.SOFT)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            T(title, 15f, true)
            if (sub.isNotEmpty()) T(sub, 12.5f, false, Q.MU)
        }
        Ic(Ico.Chev, 20.dp, Color(0xFF666666))
    }
}
