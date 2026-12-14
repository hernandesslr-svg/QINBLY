package app.qinbly.teste

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Todos os nomes, textos e números abaixo são EXEMPLOS (app de teste, sem servidor).

// ───────────── Início ─────────────
@Composable
fun HomeScreen(onBell: () -> Unit) {
    var seg by remember { mutableStateOf(1) }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "qinbly",
                modifier = Modifier.weight(1f),
                fontFamily = Serif,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = Q.INK
            )
            // Sino = Atividade (abre a tela Atividade, com seta de voltar)
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).clickable { onBell() },
                contentAlignment = Alignment.Center
            ) {
                Ic(Icons.Outlined.Notifications, 26.dp)
                CountBadge("3", Modifier.align(Alignment.TopEnd).offset(x = (-2).dp, y = 4.dp))
            }
        }
        Seg(listOf("Seguindo", "Para você", "Vídeos"), seg) { seg = it }
        if (seg == 2) {
            VideoExample()
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                item { PhotoCard("ana", "@ana · 2 h", "Legenda da publicação, escrita do jeito que a pessoa quiser.") }
                item { TextCard("bruno", "@bruno · 3 h", "Frase de exemplo para um post só de texto.") }
                item { PhotoCard("carla", "@carla · 5 h", "Outro exemplo de legenda.") }
            }
        }
    }
}

@Composable
private fun PhotoCard(name: String, sub: String, caption: String) {
    var liked by remember { mutableStateOf(false) }
    var following by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            .height(500.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Q.PH, Q.PH2)))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xF0FAF6EF))
                    .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Avatar(name, 34.dp)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(text = name, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = Q.INK)
                    Text(text = sub, fontSize = 12.sp, color = Q.MU)
                }
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(Color(0xF0FAF6EF))
                    .clickable { following = !following }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (following) "Seguindo" else "Seguir",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = Q.INK
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xB8140E08))))
                .padding(start = 16.dp, end = 16.dp, top = 70.dp, bottom = 76.dp)
        ) {
            Text(text = caption, color = Color.White, fontSize = 15.5.sp, lineHeight = 22.sp)
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(10.dp)
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(27.dp))
                .background(Color(0xF5FAF6EF))
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.clickable { liked = !liked },
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (liked) Ic(Icons.Filled.Favorite, 22.dp, Q.AC) else Ic(Icons.Outlined.FavoriteBorder, 22.dp)
                Spacer(Modifier.width(6.dp))
                Text(text = if (liked) "1,2 mil" else "1,2 mil", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Q.INK)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Ic(Icons.Outlined.ChatBubbleOutline, 22.dp)
                Spacer(Modifier.width(6.dp))
                Text(text = "84", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Q.INK)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Ic(Icons.Outlined.Repeat, 22.dp)
                Spacer(Modifier.width(6.dp))
                Text(text = "31", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Q.INK)
            }
            Ic(Icons.Outlined.Send, 22.dp)
            Spacer(Modifier.weight(1f))
            Ic(Icons.Outlined.BookmarkBorder, 22.dp)
        }
    }
}

@Composable
private fun TextCard(name: String, sub: String, text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Q.SAND)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(name, 34.dp)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = name, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = Q.INK)
                Text(text = sub, fontSize = 12.sp, color = Q.MU)
            }
            Pill("Seguir", true, height = 34.dp, hPad = 16.dp, fontSize = 13.5f)
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = text,
            fontFamily = Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 25.sp,
            lineHeight = 31.sp,
            color = Q.INK
        )
    }
}

@Composable
private fun VideoExample() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF6A5A48), Color(0xFF1D1710)))),
        contentAlignment = Alignment.BottomStart
    ) {
        Text(
            text = "@bruno\nLegenda do vídeo com um assunto. (exemplo)",
            color = Color.White,
            fontSize = 15.sp,
            modifier = Modifier.padding(16.dp)
        )
    }
}

// ───────────── Explorar ─────────────
@Composable
fun ExploreScreen() {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 6.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .background(Q.CD)
                    .border(1.dp, Q.LN, RoundedCornerShape(23.dp))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Ic(Icons.Outlined.Search, 21.dp, Q.MU)
                Spacer(Modifier.width(10.dp))
                Text(text = "Buscar pessoas e assuntos", color = Q.MU, fontSize = 15.sp)
            }
        }
        item { SectionTitle("Em alta agora", 18.sp) }
        val trends = listOf(
            Triple("1", "Assunto de exemplo", "12,4 mil posts"),
            Triple("2", "Outro assunto", "8,1 mil posts"),
            Triple("3", "Mais um assunto", "5,6 mil posts"),
            Triple("4", "Quarto assunto", "3,2 mil posts")
        )
        items(trends) { t ->
            Row(
                modifier = Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = t.first,
                    modifier = Modifier.width(30.dp),
                    fontFamily = Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = Color(0xFFBDB1A0)
                )
                Column {
                    Text(text = t.second, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Q.INK)
                    Text(text = t.third, fontSize = 13.sp, color = Q.MU)
                }
            }
        }
        item { SectionTitle("Pessoas para seguir", 22.sp) }
        item {
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(listOf("carla" to "Seguida por ana", "davi" to "Seguido por bruno", "eva" to "Seguida por ana")) { p ->
                    var following by remember { mutableStateOf(false) }
                    Column(
                        modifier = Modifier
                            .width(150.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Q.CD)
                            .border(1.dp, Q.LN, RoundedCornerShape(24.dp))
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Avatar(p.first, 64.dp)
                        Spacer(Modifier.height(8.dp))
                        Text(text = p.first, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Q.INK)
                        Text(text = "@" + p.first, fontSize = 13.sp, color = Q.MU)
                        Text(text = p.second, fontSize = 12.sp, color = Q.MU, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(10.dp))
                        Pill(
                            text = if (following) "Seguindo" else "Seguir",
                            filled = !following,
                            modifier = Modifier.fillMaxWidth(),
                            height = 36.dp,
                            fontSize = 14f
                        ) { following = !following }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(t: String, size: androidx.compose.ui.unit.TextUnit) {
    Text(
        text = t,
        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 8.dp),
        fontFamily = Serif,
        fontWeight = FontWeight.Bold,
        fontSize = size,
        color = Q.INK
    )
}

// ───────────── Mensagens (aba da barra) ─────────────
@Composable
fun MessagesScreen() {
    Column(modifier = Modifier.fillMaxSize()) {
        Header("Mensagens", null) { Ic(Icons.Outlined.Edit, 24.dp) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = 8.dp)
                .height(42.dp)
                .clip(RoundedCornerShape(21.dp))
                .background(Q.CD)
                .border(1.dp, Q.LN, RoundedCornerShape(21.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Ic(Icons.Outlined.Search, 19.dp, Q.MU)
            Spacer(Modifier.width(10.dp))
            Text(text = "Buscar", color = Q.MU, fontSize = 15.sp)
        }
        val rows = listOf(
            listOf("ana", "Vamos nessa então!", "agora", "2"),
            listOf("bruno", "Você: te mando o link já já", "12 min", ""),
            listOf("carla", "Foto", "1 h", "1"),
            listOf("davi", "Você: fechado", "ontem", ""),
            listOf("eva", "Ahaha verdade", "ontem", ""),
            listOf("fabio", "Mandou um áudio", "seg", ""),
            listOf("gabi", "Boa noite!", "dom", "")
        )
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(rows) { r ->
                val unread = r[3].isNotEmpty()
                Row(
                    modifier = Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(r[0], 52.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = r[0],
                            fontSize = 16.sp,
                            fontWeight = if (unread) FontWeight.Bold else FontWeight.SemiBold,
                            color = Q.INK
                        )
                        Text(
                            text = r[1],
                            fontSize = 14.sp,
                            maxLines = 1,
                            fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (unread) Q.INK else Q.MU
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = r[2], fontSize = 12.sp, color = Q.MU)
                        if (unread) {
                            Spacer(Modifier.height(6.dp))
                            CountBadge(r[3])
                        }
                    }
                }
            }
        }
    }
}

// ───────────── Atividade (aberta pelo sino do Início) ─────────────
@Composable
fun ActivityScreen(onBack: () -> Unit) {
    var tab by remember { mutableStateOf(0) }
    Column(modifier = Modifier.fillMaxSize()) {
        Header("Atividade", onBack)
        UnderTabs(listOf("Tudo", "Menções", "Seguidores"), tab) { tab = it }
        val rows = listOf(
            Triple("ana", "ana começou a seguir você.  2 h", true),
            Triple("bruno", "bruno curtiu seu post.  3 h", true),
            Triple("carla", "carla e mais 12 pessoas repassaram seu post.  5 h", true),
            Triple("davi", "davi respondeu: “Resposta de exemplo”  2 d", false),
            Triple("eva", "eva mencionou você em um post.  3 d", false),
            Triple("fabio", "fabio começou a seguir você.  4 d", false)
        )
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(rows) { r ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(70.dp).padding(start = 8.dp, end = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (r.third) Q.AC else Color.Transparent)
                    )
                    Spacer(Modifier.width(10.dp))
                    Avatar(r.first, 46.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(text = r.second, fontSize = 14.5.sp, lineHeight = 20.sp, color = Q.INK)
                }
            }
        }
    }
}

// ───────────── Meu perfil ─────────────
class ProfileData(
    val name: String,
    val user: String,
    val bio: String,
    val link: String,
    val priv: Boolean,
    val showLikes: Boolean
)

@Composable
fun ProfileScreen(p: ProfileData, onEdit: () -> Unit) {
    var tab by remember { mutableStateOf(0) }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(
            modifier = Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "@" + p.user,
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = Q.INK
            )
            Ic(Icons.Outlined.Menu, 26.dp)
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(p.name.ifEmpty { "V" }.take(1), 88.dp, ring = true)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    text = p.name,
                    fontFamily = Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    color = Q.INK
                )
                Text(text = "@" + p.user, fontSize = 14.5.sp, color = Q.MU)
            }
        }
        Text(
            text = p.bio,
            modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 6.dp),
            fontSize = 15.sp,
            lineHeight = 21.sp,
            color = Q.INK
        )
        if (p.link.isNotEmpty()) {
            Text(
                text = p.link,
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Q.AC
            )
        }
        Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
            Stat("24", "posts", Modifier.weight(1f))
            Stat("1,2 mil", "seguidores", Modifier.weight(1f))
            Stat("318", "seguindo", Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Pill("Editar perfil", true, Modifier.weight(1f), 42.dp, 0.dp, 15f) { onEdit() }
            Pill("Compartilhar perfil", false, Modifier.weight(1f), 42.dp, 0.dp, 15f)
        }
        // Só o dono vê este cartão
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 12.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Q.CD)
                .border(1.dp, Q.LN, RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Esta semana",
                    modifier = Modifier.weight(1f),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = Q.MU
                )
                Text(text = "Ver tudo", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Q.INK)
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                WeekItem("+24", "seguidores", Q.AC, Modifier.weight(1f))
                WeekItem("3,4 mil", "visitas ao perfil", Q.INK, Modifier.weight(1f))
                WeekItem("186", "curtidas", Q.INK, Modifier.weight(1f))
            }
        }
        UnderTabs(listOf("Posts", "Respostas", "Mídia", "Salvos"), tab) { tab = it }
        if (tab == 3) {
            Row(
                modifier = Modifier.padding(start = 18.dp, top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Ic(Icons.Outlined.Lock, 15.dp, Q.MU)
                Spacer(Modifier.width(6.dp))
                Text(text = "Só você vê os posts salvos.", fontSize = 13.sp, color = Q.MU)
            }
        } else {
            Text(
                text = "Fixado",
                modifier = Modifier.padding(start = 18.dp, top = 10.dp, bottom = 6.dp),
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                color = Q.MU
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Q.SAND)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "Texto do seu post fixado.",
                    fontFamily = Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Q.INK
                )
            }
        }
    }
}

@Composable
private fun Stat(n: String, label: String, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = n, fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Q.INK)
        Text(text = label, fontSize = 12.5.sp, color = Q.MU)
    }
}

@Composable
private fun WeekItem(n: String, label: String, c: Color, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(text = n, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = c)
        Text(text = label, fontSize = 12.5.sp, color = Q.MU)
    }
}
