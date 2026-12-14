package app.qinbly.teste

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Cores do esboço "rede social com seguidores": papel quente, preto quente e UM destaque (coral).
object Q {
    val BG = Color(0xFFFAF6EF)
    val CD = Color(0xFFFFFFFF)
    val S2 = Color(0xFFF2ECE2)
    val LN = Color(0xFFE7DFD2)
    val INK = Color(0xFF1E1A16)
    val MU = Color(0xFF6F655A)
    val AC = Color(0xFFD9461F)
    val SAND = Color(0xFFF4E3D3)
    val OFF = Color(0xFFD8CFC0)
    val PH = Color(0xFFE4D8C6)
    val PH2 = Color(0xFFBFAF98)
    val OUTLINE = Color(0xFFCFC4B2)
}

val Serif = FontFamily.Serif

enum class Tab { Home, Explore, Messages, Profile }

@Composable
fun Ic(v: ImageVector, size: Dp = 24.dp, tint: Color = Q.INK) {
    Icon(imageVector = v, contentDescription = null, modifier = Modifier.size(size), tint = tint)
}

@Composable
fun Avatar(letter: String, size: Dp, ring: Boolean = false) {
    val base = Modifier.size(size).clip(CircleShape).background(Q.S2)
    val m = if (ring) base.border(2.dp, Q.INK, CircleShape) else base
    Box(modifier = m, contentAlignment = Alignment.Center) {
        Text(
            text = letter.uppercase(),
            color = Q.MU,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.38f).sp
        )
    }
}

@Composable
fun Pill(
    text: String,
    filled: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
    hPad: Dp = 18.dp,
    fontSize: Float = 15f,
    onClick: () -> Unit = {}
) {
    val shape = RoundedCornerShape(height / 2)
    val base = modifier.height(height).clip(shape)
    val styled = if (filled) base.background(Q.INK) else base.border(BorderStroke(1.5.dp, Q.OUTLINE), shape)
    Box(
        modifier = styled.clickable { onClick() }.padding(horizontal = hPad),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (filled) Color.White else Q.INK,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize.sp,
            maxLines = 1
        )
    }
}

@Composable
fun CountBadge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
            .clip(CircleShape)
            .background(Q.AC)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
    }
}

@Composable
fun Header(title: String, onBack: (() -> Unit)?, right: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).clickable { onBack() },
                contentAlignment = Alignment.Center
            ) { Ic(Icons.Filled.ArrowBack, 26.dp) }
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            fontFamily = Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
            color = Q.INK
        )
        right()
    }
}

@Composable
fun Seg(items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEachIndexed { i, t ->
            val on = i == selected
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (on) Q.INK else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = t,
                    color = if (on) Color.White else Q.MU,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                )
            }
        }
    }
}

@Composable
fun UnderTabs(items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { i, t ->
                val on = i == selected
                Column(
                    modifier = Modifier.weight(1f).clickable { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(40.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = t,
                            color = if (on) Q.INK else Q.MU,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(if (on) Q.INK else Color.Transparent))
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Q.LN))
    }
}

@Composable
private fun NavItem(label: String, icon: ImageVector, on: Boolean, dot: Boolean, onClick: () -> Unit) {
    val c = if (on) Q.INK else Q.MU
    Column(
        modifier = Modifier.width(66.dp).clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(58.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(if (on) Q.S2 else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Box {
                Ic(icon, 25.dp, c)
                if (dot) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = (-1).dp)
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(Q.AC)
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            color = c,
            fontSize = 11.sp,
            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium
        )
    }
}

// Início · Explorar · [+] · Mensagens · Perfil
@Composable
fun BottomNav(active: Tab?, onTab: (Tab) -> Unit, onPlus: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().background(Q.BG)) {
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Q.LN))
        Row(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().height(74.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem("Início", Icons.Outlined.Home, active == Tab.Home, false) { onTab(Tab.Home) }
            NavItem("Explorar", Icons.Outlined.Search, active == Tab.Explore, false) { onTab(Tab.Explore) }
            Box(
                modifier = Modifier
                    .width(54.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Q.INK)
                    .clickable { onPlus() },
                contentAlignment = Alignment.Center
            ) { Ic(Icons.Filled.Add, 24.dp, Color.White) }
            NavItem("Mensagens", Icons.Outlined.Send, active == Tab.Messages, true) { onTab(Tab.Messages) }
            NavItem("Perfil", Icons.Outlined.Person, active == Tab.Profile, false) { onTab(Tab.Profile) }
        }
    }
}
