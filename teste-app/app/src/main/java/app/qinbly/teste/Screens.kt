package app.qinbly.teste

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CardShape = RoundedCornerShape(16.dp)

// Fundo com brilho roxo no alto (Início e Mix).
@Composable
private fun GlowPage(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(0f to Color(0xFF2A0B45), 0.5f to S.BG))
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        content()
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PlainPage(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(S.BG)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        content()
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun BigTitle(text: String, sub: String = "") {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        T(text, 38f, true, S.TX)
        if (sub.isNotEmpty()) T(sub, 16f, false, S.MU)
    }
}

// ───────────── Início ─────────────
@Composable
fun HomeScreen(p: PlayerState, onSearch: () -> Unit) {
    GlowPage {
        TopBar {
            IconBtn(Ico.Search, onClick = onSearch)
            Box(modifier = Modifier.padding(start = 2.dp, end = 4.dp)) { Avatar(1, 46.dp) }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(54.dp).clip(CircleShape).background(Color(0x449B4DFF)),
                contentAlignment = Alignment.Center
            ) { Ic(Ico.Moon, 28.dp, Color(0xFFD9C2FF)) }
            Spacer(Modifier.width(12.dp))
            Column {
                T("Boa noite, João", 28f, true, S.TX)
                T("Que tal uma boa música para relaxar?", 15f, false, S.MU)
            }
        }
        Section("Feito para você", onAll = {}, all = "Ver tudo")
        val made = listOf(
            Triple("Vibes da Noite", "Hits, chill e boa energia", 0),
            Triple("Seu Mix Diário", "Músicas que você mais curte", 1),
            Triple("Foco & Treino", "Batidas para manter o ritmo", 2),
            Triple("Acústico Relax", "Voz e violão para relaxar", 5)
        )
        LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(made) { (title, sub, art) ->
                Box(
                    modifier = Modifier.width(150.dp).height(215.dp).clip(CardShape).border(1.dp, S.LN, CardShape)
                        .clickable { p.play(title, "Sonora", art) }
                ) {
                    Art(art, Modifier.fillMaxSize(), CardShape)
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color(0xCC000000))))
                    PlayBadge(40.dp, Modifier.align(Alignment.Center).padding(top = 20.dp))
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                        T(title, 18f, true, S.TX, maxLines = 2)
                        T(sub, 13f, false, Color(0xFFE6E0EE), maxLines = 2)
                    }
                }
            }
        }
        Section("Ouça novamente", onAll = {}, all = "Ver tudo")
        val again = listOf(
            Triple("After Hours", "Nova Aurora", 5),
            Triple("Divisão", "Bruno Maré", 2),
            Triple("Funk Hits", "MC Hari", 1),
            Triple("Lado Escuro", "Pink Orbit", 3)
        )
        LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(again) { (title, artist, art) ->
                Column(
                    modifier = Modifier.width(108.dp).clip(RoundedCornerShape(14.dp)).background(S.CARD)
                        .border(1.dp, S.LN, RoundedCornerShape(14.dp)).clickable { p.play(title, artist, art) }
                ) {
                    Art(art, Modifier.fillMaxWidth().aspectRatio(1f), RoundedCornerShape(14.dp)) {
                        PlayBadge(30.dp, Modifier.align(Alignment.BottomEnd).padding(6.dp))
                    }
                    Column(modifier = Modifier.padding(8.dp)) {
                        T(title, 15f, true, S.TX, maxLines = 1)
                        T(artist, 13f, false, S.MU, maxLines = 1)
                    }
                }
            }
        }
        Section("Mixes para você", onAll = {}, all = "Ver tudo")
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val mixes = listOf(
                Triple("Mix Pop", "Com Luna Vega, Nova Aurora e mais", 1),
                Triple("Mix Sertanejo", "Com Duo Estrela, Rafa Costa e mais", 5),
                Triple("Mix Funk", "Com MC Hari, Bruno Maré e mais", 4)
            )
            mixes.forEach { (title, sub, art) ->
                Art(art, Modifier.weight(1f).height(130.dp).clickable { p.play(title, "Sonora", art) }, CardShape) {
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                        T(title, 19f, true, S.TX, maxLines = 1)
                        T(sub, 12f, false, Color(0xFFF0EAF7), maxLines = 3)
                    }
                    Ic(if (art == 5) Ico.Star else if (art == 4) Ico.Crown else Ico.Headphones, 34.dp, Color(0xCCFFFFFF))
                }
            }
        }
    }
}

// ───────────── Mix (publicações e clipes dos artistas) ─────────────
@Composable
private fun PostActions(likes: String, comments: String) {
    var liked by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.weight(1f).clickable { liked = !liked }, verticalAlignment = Alignment.CenterVertically) {
            Ic(if (liked) Ico.HeartF else Ico.Heart, 26.dp, if (liked) S.PINK else S.TX)
            Spacer(Modifier.width(6.dp))
            T(likes, 14f, false, S.TX, maxLines = 1)
        }
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Ic(Ico.Comment, 25.dp, S.TX)
            Spacer(Modifier.width(6.dp))
            T(comments, 14f, false, S.TX, maxLines = 1)
        }
        Row(modifier = Modifier.weight(1.5f), verticalAlignment = Alignment.CenterVertically) {
            Ic(Ico.Send, 25.dp, S.TX)
            Spacer(Modifier.width(6.dp))
            T("Compartilhar", 14f, false, S.TX, maxLines = 1)
        }
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Ic(Ico.Save, 25.dp, S.TX)
            Spacer(Modifier.width(6.dp))
            T("Salvar", 14f, false, S.TX, maxLines = 1)
        }
    }
}

@Composable
private fun PostHead(i: Int, name: String, time: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(i, 52.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                T(name, 18f, true, S.TX, maxLines = 1)
                Spacer(Modifier.width(6.dp))
                Verified(18.dp)
            }
            T(time, 14f, false, S.MU)
        }
        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) { Ic(Ico.Dots, 26.dp, S.TX) }
    }
}

@Composable
fun MixScreen() {
    var tab by remember { mutableStateOf("Para você") }
    GlowPage {
        TopBar {
            IconBtn(Ico.Bell, dot = true)
            Box(modifier = Modifier.padding(start = 2.dp, end = 4.dp)) { Avatar(1, 46.dp) }
        }
        BigTitle("Mix", "Novidades, clipes e conteúdos dos artistas")
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf("Para você", "Seguindo", "Lançamentos", "Bastidores").forEach { t ->
                PinkChip(t, tab == t) { tab = t }
            }
        }
        Column(
            modifier = Modifier.padding(horizontal = 12.dp).fillMaxWidth().clip(CardShape).background(S.CARD).border(1.dp, S.LN, CardShape)
        ) {
            PostHead(4, "Luna Vega", "Há 2 horas")
            T("Novo clipe no ar! 🎬💜\nConfira agora “Geração Funk” no Sonora! 🔥", 16f, false, S.TX, Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
            Art(2, Modifier.padding(horizontal = 10.dp).fillMaxWidth().aspectRatio(1.75f), RoundedCornerShape(12.dp)) {
                Box(
                    modifier = Modifier.align(Alignment.Center).size(64.dp).clip(CircleShape).background(Color(0x99000000)),
                    contentAlignment = Alignment.Center
                ) { Ic(Ico.Play, 32.dp, Color.White) }
                Box(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x99000000)).padding(horizontal = 8.dp, vertical = 3.dp)
                ) { T("3:24", 14f, true, Color.White) }
            }
            PostActions("12,4 mil", "1,3 mil")
        }
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier.padding(horizontal = 12.dp).fillMaxWidth().clip(CardShape).background(S.CARD).border(1.dp, S.LN, CardShape)
        ) {
            PostHead(2, "Nova Aurora", "Há 5 horas")
            T("Nos bastidores da nova turnê. 🎤\n#TurnêAurora", 16f, false, S.TX, Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
            Row(modifier = Modifier.padding(horizontal = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Art(2, Modifier.weight(1f).aspectRatio(0.9f), RoundedCornerShape(12.dp))
                Art(3, Modifier.weight(1f).aspectRatio(0.9f), RoundedCornerShape(12.dp))
                Art(6, Modifier.weight(1f).aspectRatio(0.9f), RoundedCornerShape(12.dp)) {
                    Box(
                        modifier = Modifier.align(Alignment.Center).clip(CircleShape).background(Color(0x99000000)).padding(horizontal = 12.dp, vertical = 8.dp)
                    ) { T("+3", 20f, true, Color.White) }
                }
            }
            PostActions("28,7 mil", "2,9 mil")
        }
    }
}

// ───────────── Explorar ─────────────
@Composable
fun ExploreScreen(p: PlayerState, onSearch: () -> Unit) {
    PlainPage {
        TopBar {
            IconBtn(Ico.Search, onClick = onSearch)
            Box(modifier = Modifier.padding(start = 2.dp, end = 4.dp)) { Avatar(1, 46.dp) }
        }
        BigTitle("Explorar")
        Section("Categorias")
        val cats = listOf(
            Triple("Playlists", Ico.Note, 1), Triple("Álbuns", Ico.Disc, 2), Triple("Ao Vivo", Ico.Live, 3),
            Triple("Lançamentos", Ico.Rocket, 6), Triple("Mais Ouvidas", Ico.Star, 2), Triple("Para Você", Ico.Heart, 1)
        )
        Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            cats.chunked(3).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (label, icon, art) ->
                        Art(art, Modifier.weight(1f).aspectRatio(2.1f).border(1.dp, S.LN, RoundedCornerShape(14.dp)), RoundedCornerShape(14.dp)) {
                            Column(modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)) {
                                Ic(icon, 26.dp, Color.White)
                                Spacer(Modifier.height(4.dp))
                                T(label, 15f, true, Color.White, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
        Section("Gêneros Musicais", onAll = {})
        GenreGrid(small = true)
        Section("Playlists em Destaque", onAll = {})
        val lists = listOf(
            Triple("Vibe Verão", "50 músicas", 0), Triple("Treino Total", "42 músicas", 2),
            Triple("Games Hits", "60 músicas", 3), Triple("Românticas", "45 músicas", 1)
        )
        LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(lists) { (title, sub, art) ->
                Column(
                    modifier = Modifier.width(150.dp).clip(RoundedCornerShape(14.dp)).background(S.CARD)
                        .border(1.dp, S.LN, RoundedCornerShape(14.dp)).clickable { p.play(title, "Playlist", art) }
                ) {
                    Art(art, Modifier.fillMaxWidth().aspectRatio(1.4f), RoundedCornerShape(14.dp)) {
                        PlayBadge(34.dp, Modifier.align(Alignment.BottomEnd).padding(8.dp))
                    }
                    Column(modifier = Modifier.padding(10.dp)) {
                        T(title, 17f, true, S.TX, maxLines = 1)
                        T(sub, 14f, false, S.MU, maxLines = 1)
                    }
                }
            }
        }
        Section("Álbuns em Destaque", onAll = {})
        val albums = listOf(
            Triple("Escândalo Íntimo", "Luísa Sonza", 0), Triple("Funk Geração", "Luna Vega", 1),
            Triple("Por Inteiro", "Dil Santos", 5), Triple("111", "Matuê", 2)
        )
        LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(albums) { (title, artist, art) ->
                Column(modifier = Modifier.width(150.dp).clickable { p.play(title, artist, art) }) {
                    Art(art, Modifier.fillMaxWidth().aspectRatio(1.05f), RoundedCornerShape(14.dp))
                    Row(modifier = Modifier.padding(top = 6.dp), verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            T(title, 16f, true, S.TX, maxLines = 1)
                            T(artist, 14f, false, S.MU, maxLines = 1)
                        }
                        Ic(Ico.More, 22.dp, S.TX)
                    }
                }
            }
        }
    }
}

@Composable
private fun GenreGrid(small: Boolean) {
    val genres = listOf(
        "Pop" to 1, "Sertanejo" to 5, "Funk" to 4, "Rock" to 2,
        "Trap" to 6, "Rap" to 3, "Eletrônica" to 3, "MPB" to 0
    )
    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        genres.chunked(4).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (name, art) ->
                    Art(art, Modifier.weight(1f).aspectRatio(if (small) 1.5f else 1.55f), RoundedCornerShape(12.dp)) {
                        T(name, 14.5f, true, Color.White, Modifier.align(Alignment.CenterStart).padding(start = 10.dp), maxLines = 1)
                    }
                }
            }
        }
    }
}

// ───────────── Biblioteca ─────────────
@Composable
fun LibraryScreen(p: PlayerState, onSearch: () -> Unit) {
    var tab by remember { mutableStateOf("Playlists") }
    PlainPage {
        TopBar {
            IconBtn(Ico.Search, onClick = onSearch)
            IconBtn(Ico.Plus)
        }
        BigTitle("Sua biblioteca")
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PinkChip("Playlists", tab == "Playlists", Ico.PlaylistAdd) { tab = "Playlists" }
            PinkChip("Artistas", tab == "Artistas", Ico.User) { tab = "Artistas" }
            PinkChip("Álbuns", tab == "Álbuns", Ico.Disc) { tab = "Álbuns" }
            PinkChip("Músicas", tab == "Músicas", Ico.Note) { tab = "Músicas" }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Ic(Ico.Sort, 26.dp, S.TX)
            Spacer(Modifier.width(10.dp))
            T("Recentes", 16f, false, S.TX)
            Spacer(Modifier.width(4.dp))
            Ic(Ico.ChevD, 20.dp, S.TX)
            Spacer(Modifier.weight(1f))
            Ic(Ico.Grid, 26.dp, S.TX)
        }
        val rows: List<Triple<String, String, Int>> = when (tab) {
            "Artistas" -> listOf(
                Triple("Luna Vega", "Artista", 1), Triple("Nova Aurora", "Artista", 5), Triple("Rafa Costa", "Artista", 3),
                Triple("Bruno Maré", "Artista", 2), Triple("Duo Estrela", "Artista", 6)
            )
            "Álbuns" -> listOf(
                Triple("Funk Geração", "Luna Vega", 1), Triple("After Hours", "Nova Aurora", 5), Triple("Raiz", "Rafa Costa", 2),
                Triple("Boa Sorte", "Vanessa Mata", 0), Triple("Divisão", "Bruno Maré", 3)
            )
            "Músicas" -> listOf(
                Triple("Eu, Você e o Mar", "Rafa Costa", 0), Triple("Flores no Mar", "Luan Silva", 5), Triple("Evidências", "Duo Estrela", 6),
                Triple("Geração Funk", "Luna Vega", 1), Triple("Luzes Cegas", "Nova Aurora", 2)
            )
            else -> listOf(
                Triple("Minhas favoritas", "128 músicas", 1), Triple("Relaxar", "62 músicas", 0), Triple("Treino", "78 músicas", 2),
                Triple("Festa", "105 músicas", 6), Triple("Acústicas", "54 músicas", 5), Triple("Viagem", "88 músicas", 3)
            )
        }
        rows.forEach { (title, sub, art) ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { p.play(title, sub, art) }.padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Art(art, Modifier.size(68.dp), if (tab == "Artistas") CircleShape else RoundedCornerShape(10.dp))
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (title == "Minhas favoritas") {
                            Ic(Ico.HeartF, 22.dp, S.RED)
                            Spacer(Modifier.width(6.dp))
                        }
                        T(title, 20f, true, S.TX, maxLines = 1)
                    }
                    T(sub, 16f, false, S.MU, maxLines = 1)
                }
                Ic(Ico.More, 24.dp, S.TX)
            }
        }
    }
}

// ───────────── Premium ─────────────
@Composable
private fun Perk(icon: ImageVector, title: String, sub: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) { Ic(icon, 34.dp, S.PINK) }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            T(title, 18f, true, S.TX)
            T(sub, 14f, false, Color(0xFFD9D2E3))
        }
        Box(modifier = Modifier.size(26.dp).clip(CircleShape).background(S.PINK), contentAlignment = Alignment.Center) {
            Ic(Ico.Check, 16.dp, Color.White)
        }
    }
}

@Composable
fun PremiumScreen() {
    GlowPage {
        TopBar {
            IconBtn(Ico.Bell, dot = true)
            Box(modifier = Modifier.padding(start = 2.dp, end = 4.dp)) { Avatar(1, 46.dp) }
        }
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Ic(Ico.Crown, 40.dp, Color(0xFFFFB86B))
            Row(verticalAlignment = Alignment.CenterVertically) {
                T("SONORA ", 40f, true, S.TX)
                T("Premium", 40f, true, S.PINK, italic = true)
            }
            T("Música sem limites, do seu jeito.", 18f, false, Color(0xFFE6E0EE))
            Box(
                modifier = Modifier.fillMaxWidth().height(230.dp)
                    .background(Brush.radialGradient(listOf(Color(0x55FF2E93), Color.Transparent))),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Ic(Ico.Wave, 70.dp, Color(0x66FF2E93))
                    Ic(Ico.Headphones, 150.dp, S.PINK)
                    Ic(Ico.Wave, 70.dp, Color(0x66FF2E93))
                }
            }
        }
        Column(
            modifier = Modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(Color(0xCC160C20)).border(1.dp, S.LN, RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Perk(Ico.NoAds, "Ouça sem anúncios", "Música contínua, sem interrupções.")
            Perk(Ico.Download, "Baixe suas músicas", "Ouça offline, onde e quando quiser.")
            Perk(Ico.Wave, "Áudio de alta qualidade", "Som nítido e imersivo (até 320 kbps).")
            Perk(Ico.Infinity, "Acesso ilimitado", "Milhões de músicas, playlists e rádios.")
            Perk(Ico.PlaylistAdd, "Recursos exclusivos", "Playlists personalizadas, lançamentos antecipados e mais.")
        }
        Spacer(Modifier.height(22.dp))
        Box(modifier = Modifier.padding(horizontal = 14.dp).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(18.dp))
                    .background(Color(0x33FF2E93).copy(alpha = 0.12f)).border(1.5.dp, S.PINK, RoundedCornerShape(18.dp))
                    .padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    T("Plano Mensal", 18f, true, S.TX)
                    Row(verticalAlignment = Alignment.Bottom) {
                        T("R$ 19,90", 34f, true, S.TX)
                        Spacer(Modifier.width(4.dp))
                        T("/mês", 16f, false, S.TX, Modifier.padding(bottom = 6.dp))
                    }
                }
                T("Cancele quando quiser.", 15f, false, S.TX)
            }
            Box(
                modifier = Modifier.padding(start = 16.dp).clip(RoundedCornerShape(8.dp)).background(S.PINK).padding(horizontal = 12.dp, vertical = 4.dp)
            ) { T("Mais popular", 14f, true, Color.White) }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.padding(horizontal = 14.dp).fillMaxWidth().height(58.dp).clip(RoundedCornerShape(29.dp)).background(PinkBrush).clickable { },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Ic(Ico.Crown, 28.dp, Color.White)
            Spacer(Modifier.width(12.dp))
            T("Assinar SONORA Premium", 20f, true, Color.White)
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            T("Já tem uma assinatura?  ", 16f, false, Color(0xFFE6E0EE))
            T("Restaurar compra", 16f, true, S.PINK)
        }
    }
}

// ───────────── Buscar ─────────────
@Composable
fun SearchScreen(p: PlayerState, onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val recents = remember { mutableStateListOf("Luna Vega", "Nova Aurora", "Rock Nacional") }
    val songs = listOf(
        Triple("Luzes Cegas", "Nova Aurora · 3:20", 2), Triple("Pássaro de Pena", "Bia Lis · 3:30", 3),
        Triple("Evidências", "Duo Estrela · 4:28", 5), Triple("Geração Funk", "Luna Vega · 3:24", 1)
    )
    val shown = if (query.isBlank()) songs.take(3) else songs.filter { it.first.contains(query, true) || it.second.contains(query, true) }
    PlainPage {
        Row(
            modifier = Modifier.fillMaxWidth().height(60.dp).padding(start = 6.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBtn(Ico.Back, onClick = onBack)
            Logo()
            Spacer(Modifier.weight(1f))
            IconBtn(Ico.Bell, dot = true)
            IconBtn(Ico.Gear)
        }
        BigTitle("Buscar")
        Spacer(Modifier.height(10.dp))
        val fieldShape = RoundedCornerShape(28.dp)
        Row(
            modifier = Modifier.padding(horizontal = 14.dp).fillMaxWidth().height(56.dp).clip(fieldShape)
                .background(Color(0xFF120B1C)).border(2.dp, Brush.horizontalGradient(listOf(S.VIO, S.MAG)), fieldShape)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Ic(Ico.Search, 28.dp, S.TX)
            Spacer(Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) T("Buscar músicas, artistas, álbuns ou playlists", 16f, false, S.MU, maxLines = 1)
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = S.TX, fontSize = 16.sp),
                    cursorBrush = SolidColor(S.TX),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            T("Buscas recentes", 20f, true, S.TX, Modifier.weight(1f))
            Box(modifier = Modifier.clickable { recents.clear() }) { T("Limpar tudo", 15f, false, S.PINK) }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            recents.toList().forEach { r ->
                Row(
                    modifier = Modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF1E1827))
                        .border(1.dp, S.LN, RoundedCornerShape(22.dp)).clickable { query = r }.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Ic(Ico.Clock, 22.dp, S.TX)
                    Spacer(Modifier.width(8.dp))
                    T(r, 16f, false, S.TX, maxLines = 1)
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.size(24.dp).clickable { recents.remove(r) }, contentAlignment = Alignment.Center) { Ic(Ico.Close, 20.dp, S.TX) }
                }
            }
        }
        Section("Gêneros musicais", onAll = {})
        GenreGrid(small = false)
        Spacer(Modifier.height(14.dp))
        T("Resultados da busca", 22f, true, S.TX, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Ic(Ico.Note, 24.dp, S.TX)
            Spacer(Modifier.width(10.dp))
            T("Músicas", 19f, true, S.TX, Modifier.weight(1f))
            T("Ver todos", 15f, true, S.PINK)
            Ic(Ico.ChevR, 15.dp, S.PINK)
        }
        if (shown.isEmpty()) T("Nada encontrado.", 15f, false, S.MU, Modifier.padding(16.dp))
        shown.forEach { (title, sub, art) ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { p.play(title, sub.substringBefore(" ·"), art) }.padding(horizontal = 16.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Art(art, Modifier.size(width = 62.dp, height = 48.dp), RoundedCornerShape(8.dp)) {
                    PlayBadge(22.dp, Modifier.align(Alignment.Center))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    T(title, 18f, true, S.TX, maxLines = 1)
                    T(sub, 15f, false, S.MU, maxLines = 1)
                }
                Ic(Ico.More, 24.dp, S.TX)
            }
        }
        Row(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Ic(Ico.Disc, 24.dp, S.TX)
            Spacer(Modifier.width(10.dp))
            T("Álbuns", 19f, true, S.TX, Modifier.weight(1f))
            T("Ver mais", 15f, true, S.PINK)
            Ic(Ico.ChevR, 15.dp, S.PINK)
        }
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(Triple("After Hours", "Nova Aurora", 2), Triple("Fundo do Mar", "Bia Lis", 3), Triple("Raiz", "Rafa Costa", 5), Triple("Boa Sorte", "Vanessa Mata", 1)).forEach { (t, a, art) ->
                Column(modifier = Modifier.weight(1f).clickable { p.play(t, a, art) }) {
                    Art(art, Modifier.fillMaxWidth().aspectRatio(1f), RoundedCornerShape(10.dp))
                    T(t, 14f, true, S.TX, Modifier.padding(top = 4.dp), maxLines = 1)
                    T(a, 13f, false, S.MU, maxLines = 1)
                }
            }
        }
        Row(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Ic(Ico.User, 24.dp, S.TX)
            Spacer(Modifier.width(10.dp))
            T("Artistas", 19f, true, S.TX, Modifier.weight(1f))
            T("Ver mais", 15f, true, S.PINK)
            Ic(Ico.ChevR, 15.dp, S.PINK)
        }
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("Nova Aurora", "Bia Lis", "Rafa Costa", "Vanessa Mata").forEachIndexed { i, n ->
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Avatar(i + 3, 78.dp)
                    Row(modifier = Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        T(n, 13f, false, S.TX, Modifier.weight(1f, fill = false), maxLines = 1)
                        Spacer(Modifier.width(3.dp))
                        Verified(14.dp)
                    }
                }
            }
        }
    }
}
