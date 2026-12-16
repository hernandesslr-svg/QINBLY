package app.qinbly.teste

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Cores do esboço: fundo escuro, texto claro, roxo como destaque.
object Q {
    val BG = Color(0xFF101010)
    val TX = Color(0xFFF3F5F7)
    val MU = Color(0xFF888890)
    val SOFT = Color(0xFFCFCFD4)
    val CARD = Color(0xFF1C1C20)
    val FIELD = Color(0xFF222226)
    val LN = Color(0xFF262626)
    val ACC = Color(0xFF8B5CF6)
    val MINE = Color(0xFF7C4DFF)
    val RED = Color(0xFFF26D6D)
    val HEART = Color(0xFFFF4D6D)
}

// ───────────── Ícones (mesma grade 24x24 e traço fino do app) ─────────────
private fun line(name: String, path: String, stroke: Float = 1.6f): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = stroke,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }.build()

private fun solid(name: String, path: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            fill = SolidColor(Color.Black),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }.build()

private const val P_HOME = "M12 3.2a1.6 1.6 0 0 1 1 .35l6.5 5.4a2 2 0 0 1 .7 1.55V19a1.5 1.5 0 0 1-1.5 1.5H15v-5.2a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v5.2H5.3A1.5 1.5 0 0 1 3.8 19v-8.5a2 2 0 0 1 .7-1.55l6.5-5.4A1.6 1.6 0 0 1 12 3.2z"
private const val P_USER = "M15.8 7.5a3.8 3.8 0 1 1-7.6 0a3.8 3.8 0 1 1 7.6 0zM5 20.5v-.5a4.8 4.8 0 0 1 4.8-4.8h4.4A4.8 4.8 0 0 1 19 20v.5z"
private const val P_MSG = "M15.5 4.5h-7a6.5 6.5 0 0 0 0 13h3.1L15.5 21v-3.5a6.5 6.5 0 0 0 0-13z"
private const val P_HEART = "M12 20.5s-7.5-4.6-7.5-10.2A4.3 4.3 0 0 1 12 7.8a4.3 4.3 0 0 1 7.5 2.5c0 5.6-7.5 10.2-7.5 10.2z"
private const val P_SAVE = "M6.5 3.5h11a1 1 0 0 1 1 1V21L12 16.5 5.5 21V4.5a1 1 0 0 1 1-1z"

object Ico {
    val Home: ImageVector by lazy { line("home", P_HOME, 1.5f) }
    val HomeF: ImageVector by lazy { solid("home_f", P_HOME) }
    val Search: ImageVector by lazy { line("search", "M18 10.5a7.5 7.5 0 1 1-15 0a7.5 7.5 0 1 1 15 0zM16.2 16.2L21 21", 1.5f) }
    val Plus: ImageVector by lazy { line("plus", "M12 5.5v13M5.5 12h13", 1.6f) }
    val Msg: ImageVector by lazy { line("msg", P_MSG, 1.5f) }
    val MsgF: ImageVector by lazy { solid("msg_f", P_MSG) }
    val User: ImageVector by lazy { line("user", P_USER, 1.5f) }
    val UserF: ImageVector by lazy { solid("user_f", P_USER) }
    val Bell: ImageVector by lazy { line("bell", "M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15zM10 20.5a2 2 0 0 0 4 0", 1.7f) }
    val Heart: ImageVector by lazy { line("heart", P_HEART, 1.6f) }
    val HeartF: ImageVector by lazy { solid("heart_f", P_HEART) }
    val Comment: ImageVector by lazy { line("comment", "M12 3.5a8.5 8.5 0 1 0 4.4 15.8L21 20.5l-1.4-4.4A8.5 8.5 0 0 0 12 3.5z", 1.6f) }
    val Send: ImageVector by lazy { line("send", "M19.6 3.9c1.1-.4 2.1.6 1.7 1.7l-4.2 12.3c-.5 1.3-2.2 1.4-2.8.2l-2.2-4.6-4.6-2.2c-1.2-.6-1.1-2.3.2-2.8zM13.6 12.6l1.6-1.6", 1.6f) }
    val Save: ImageVector by lazy { line("save", P_SAVE, 1.6f) }
    val SaveF: ImageVector by lazy { solid("save_f", P_SAVE) }
    val Music: ImageVector by lazy { line("music", "M9 18V5l11-2v13M9 18a3 3 0 1 1-6 0a3 3 0 0 1 6 0zM20 16a3 3 0 1 1-6 0a3 3 0 0 1 6 0z", 1.6f) }
    val Mic: ImageVector by lazy { line("mic", "M12 3a3 3 0 0 1 3 3v6a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5.5 11a6.5 6.5 0 0 0 13 0M12 17.5V21", 1.6f) }
    val Back: ImageVector by lazy { line("back", "M15 5l-7 7 7 7", 1.8f) }
    val Chev: ImageVector by lazy { line("chev", "M9 5l7 7-7 7", 1.8f) }
    val Menu: ImageVector by lazy { line("menu", "M4 7h16M4 12h16M4 17h16", 1.7f) }
    val Scissors: ImageVector by lazy { line("scissors", "M6 9a3 3 0 1 0 0-6a3 3 0 0 0 0 6zM6 21a3 3 0 1 0 0-6a3 3 0 0 0 0 6zM20 4L8.1 15.9M14.5 14.5L20 20M8.1 8.1L12 12", 1.6f) }
    val Text: ImageVector by lazy { line("text", "M4 7V5h16v2M12 5v14M9 19h6", 1.7f) }
    val Smile: ImageVector by lazy { line("smile", "M12 21a9 9 0 1 0 0-18a9 9 0 0 0 0 18zM8 14c1 1.6 2.4 2.4 4 2.4s3-.8 4-2.4M9 9.5h.01M15 9.5h.01", 1.6f) }
    val Info: ImageVector by lazy { line("info", "M12 21a9 9 0 1 0 0-18a9 9 0 0 0 0 18zM12 11v6M12 7.5h.01", 1.6f) }
    val Image: ImageVector by lazy { line("image", "M5 4h14a1 1 0 0 1 1 1v14a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1zM4 16l5-5 4 4 3-3 4 4M9 8.5h.01", 1.6f) }
    val Play: ImageVector by lazy { line("play", "M8 5v14l11-7z", 1.6f) }
    val Grid: ImageVector by lazy { line("grid", "M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z", 1.6f) }
    val Repost: ImageVector by lazy { line("repost", "M17 3l3 3-3 3M4 11V9a3 3 0 0 1 3-3h13M7 21l-3-3 3-3M20 13v2a3 3 0 0 1-3 3H4", 1.6f) }
    val More: ImageVector by lazy { line("more", "M12 6h.01M12 12h.01M12 18h.01", 2.4f) }
    val Hide: ImageVector by lazy { line("hide", "M3 3l18 18M10.6 10.6a2 2 0 0 0 2.8 2.8M9.9 5.1A9.8 9.8 0 0 1 12 5c5 0 9 4.5 10 7-.4 1-1.2 2.2-2.3 3.3M6.6 6.6C4.5 8 3 10 2 12c1 2.5 5 7 10 7 1.6 0 3-.4 4.3-1.1", 1.6f) }
    val Globe: ImageVector by lazy { line("globe", "M12 21a9 9 0 1 0 0-18a9 9 0 0 0 0 18zM3 12h18M12 3c2.5 2.4 3.8 5.4 3.8 9S14.5 18.6 12 21M12 3C9.5 5.4 8.2 8.4 8.2 12S9.5 18.6 12 21", 1.6f) }
}

// ───────────── Peças de tela ─────────────
@Composable
fun Ic(v: ImageVector, size: Dp = 24.dp, tint: Color = Q.TX) {
    Icon(imageVector = v, contentDescription = null, modifier = Modifier.size(size), tint = tint)
}

@Composable
fun T(
    text: String,
    size: Float = 15f,
    bold: Boolean = false,
    color: Color = Q.TX,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = size.sp,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        lineHeight = (size * 1.3f).sp,
        maxLines = maxLines
    )
}

// Toque sem o efeito de onda (usado nos fundos escuros das folhas de baixo).
@Composable
fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

private val GRADS = listOf(
    Color(0xFF3B2F6E) to Color(0xFF0F172A),
    Color(0xFF0C4A6E) to Color(0xFF172554),
    Color(0xFF7C2D12) to Color(0xFF1F1235),
    Color(0xFF064E3B) to Color(0xFF0F172A),
    Color(0xFF831843) to Color(0xFF1E1B4B)
)

private val AVS = listOf(
    Color(0xFF7A5AF8) to Color(0xFFD946EF),
    Color(0xFF0EA5E9) to Color(0xFF6366F1),
    Color(0xFFF97316) to Color(0xFFEF4444),
    Color(0xFF10B981) to Color(0xFF0EA5E9),
    Color(0xFFF59E0B) to Color(0xFFEC4899)
)

@Composable
fun VideoBox(i: Int, modifier: Modifier = Modifier) {
    val g = GRADS[((i % GRADS.size) + GRADS.size) % GRADS.size]
    Box(modifier = modifier.background(Brush.linearGradient(listOf(g.first, g.second)))) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.5f)
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(Color(0x22FFFFFF))
        )
    }
}

@Composable
fun Avatar(i: Int, size: Dp, ring: Boolean = false) {
    val g = AVS[((i % AVS.size) + AVS.size) % AVS.size]
    val base = Modifier.size(size).clip(CircleShape).background(Brush.linearGradient(listOf(g.first, g.second)))
    val m = if (ring) base.border(2.dp, Q.ACC, CircleShape) else base
    Box(modifier = m) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = size * 0.2f)
                .size(size * 0.32f)
                .clip(CircleShape)
                .background(Color(0x8CFFFFFF))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = size * 0.22f)
                .size(width = size * 0.64f, height = size * 0.5f)
                .clip(CircleShape)
                .background(Color(0x8CFFFFFF))
        )
    }
}

@Composable
fun Chip(text: String, selected: Boolean, dark: Boolean = false, onClick: () -> Unit) {
    val bg = if (selected) Q.TX else if (dark) Color(0x59000000) else Q.FIELD
    val fg = if (selected) Q.BG else if (dark) Color.White else Q.SOFT
    Box(
        modifier = Modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(bg).clickable { onClick() }.padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) { T(text, 14f, true, fg) }
}

@Composable
fun Btn(text: String, solid: Boolean = true, modifier: Modifier = Modifier, color: Color = Q.TX, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    val base = modifier.fillMaxWidth().height(48.dp).clip(shape)
    val styled = if (solid) base.background(Q.TX) else base.border(1.dp, Color(0xFF3A3A40), shape)
    Box(modifier = styled.clickable { onClick() }, contentAlignment = Alignment.Center) {
        T(text, 15f, true, if (solid) Q.BG else color)
    }
}

@Composable
fun Header(title: String, onBack: (() -> Unit)?, right: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).clickable { onBack() },
                contentAlignment = Alignment.Center
            ) { Ic(Ico.Back, 26.dp) }
            Spacer(Modifier.width(6.dp))
        }
        T(title, 22f, true, Q.TX, Modifier.weight(1f))
        right()
    }
}

@Composable
fun TextBox(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    lead: ImageVector? = null,
    height: Dp = 44.dp,
    radius: Dp = 22.dp,
    singleLine: Boolean = true
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = height)
            .clip(RoundedCornerShape(radius))
            .background(Q.FIELD)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (lead != null) {
            Ic(lead, 21.dp, Q.MU)
            Spacer(Modifier.width(10.dp))
        }
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) T(hint, 15f, false, Q.MU)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = singleLine,
                textStyle = TextStyle(color = Q.TX, fontSize = 15.sp),
                cursorBrush = SolidColor(Q.TX),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

enum class Tab { Home, Search, Messages, Profile }

@Composable
private fun NavItem(label: String, icon: ImageVector, on: Boolean, badge: String, onClick: () -> Unit) {
    val c = if (on) Q.TX else Q.MU
    Column(
        modifier = Modifier.width(66.dp).clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Ic(icon, 27.dp, c)
            if (badge.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (-3).dp)
                        .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                        .clip(CircleShape)
                        .background(Q.ACC)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) { T(badge, 10f, true, Color.White) }
            }
        }
        T(label, 10.5f, on, c)
    }
}

// Início · Buscar · Criar · Mensagens · Perfil
@Composable
fun BottomNav(active: Tab?, onTab: (Tab) -> Unit, onPlus: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().background(Q.BG)) {
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Q.LN))
        Row(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().height(66.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem("Início", if (active == Tab.Home) Ico.HomeF else Ico.Home, active == Tab.Home, "") { onTab(Tab.Home) }
            NavItem("Buscar", Ico.Search, active == Tab.Search, "") { onTab(Tab.Search) }
            NavItem("Criar", Ico.Plus, false, "") { onPlus() }
            NavItem("Mensagens", if (active == Tab.Messages) Ico.MsgF else Ico.Msg, active == Tab.Messages, "2") { onTab(Tab.Messages) }
            NavItem("Perfil", if (active == Tab.Profile) Ico.UserF else Ico.User, active == Tab.Profile, "") { onTab(Tab.Profile) }
        }
    }
}
