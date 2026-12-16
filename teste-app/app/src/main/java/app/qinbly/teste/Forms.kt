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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

data class ProfileData(val name: String, val user: String, val bio: String)

// ───────────── Editar perfil ─────────────
@Composable
fun EditProfileScreen(start: ProfileData, onCancel: () -> Unit, onSave: (ProfileData) -> Unit) {
    var name by remember { mutableStateOf(start.name) }
    var user by remember { mutableStateOf(start.user) }
    var bio by remember { mutableStateOf(start.bio) }
    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        Header("Editar perfil", onCancel)
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Avatar(0, 90.dp) }
            T("Nome", 13f, true, Q.MU, Modifier.padding(start = 4.dp, bottom = 6.dp))
            TextBox(name, { name = it }, "Nome", radius = 14.dp)
            Spacer(Modifier.height(14.dp))
            T("Usuário", 13f, true, Q.MU, Modifier.padding(start = 4.dp, bottom = 6.dp))
            TextBox(user, { user = it }, "usuario", radius = 14.dp)
            Spacer(Modifier.height(14.dp))
            T("Descrição", 13f, true, Q.MU, Modifier.padding(start = 4.dp, bottom = 6.dp))
            TextBox(bio, { bio = it }, "Escreva algo sobre você...", height = 90.dp, radius = 14.dp, singleLine = false)
        }
        Column(modifier = Modifier.navigationBarsPadding().padding(16.dp)) {
            Btn("Salvar") { onSave(ProfileData(name.trim(), user.trim(), bio.trim())) }
        }
    }
}

// ───────────── 9. Criar ─────────────
private val WHO = listOf(
    Triple("Todos", "Qualquer pessoa no QINBLY", 0),
    Triple("Seguidores", "Só quem te segue", 1),
    Triple("Amigos próximos", "Só a lista que você escolher", 2),
    Triple("Só eu", "Fica salvo, ninguém vê", 3)
)

private fun whoIcon(i: Int): ImageVector = when (i) {
    0 -> Ico.Globe
    1 -> Ico.User
    2 -> Ico.Heart
    else -> Ico.Hide
}

@Composable
fun CreateScreen(onCancel: () -> Unit) {
    var caption by remember { mutableStateOf("") }
    var who by remember { mutableStateOf(0) }
    var sheet by remember { mutableStateOf(false) }
    val on = remember { mutableStateListOf(false, false, false, false) }
    BackHandler(enabled = sheet) { sheet = false }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().imePadding()) {
            Header("Nova publicação", onCancel)
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Box(modifier = Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(14.dp))) {
                    VideoBox(3, Modifier.fillMaxSize())
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(10.dp)
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x73000000))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (i in 0 until 7) VideoBox(i, Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(3.dp)))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    val tools = listOf(Ico.Scissors to "Cortar", Ico.Music to "Música", Ico.Text to "Texto", Ico.Smile to "Figurinha")
                    tools.forEachIndexed { i, t ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { on[i] = !on[i] }) {
                            Box(
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(if (on[i]) Q.ACC else Q.FIELD),
                                contentAlignment = Alignment.Center
                            ) { Ic(t.first, 26.dp) }
                            T(t.second, 12f, true, Q.TX, Modifier.padding(top = 5.dp))
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                TextBox(caption, { caption = it }, "Escreva uma legenda...", height = 70.dp, radius = 12.dp, singleLine = false)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { sheet = true }.padding(vertical = 14.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    T("Quem pode ver", 14f, true, Q.TX, Modifier.weight(1f))
                    T(WHO[who].first, 14f, false, Q.SOFT)
                    Ic(Ico.Chev, 18.dp, Q.SOFT)
                }
            }
            Column(modifier = Modifier.navigationBarsPadding().padding(16.dp)) {
                Btn("Publicar") { onCancel() }
            }
        }
        if (sheet) PrivacySheet(who, { who = it }) { sheet = false }
    }
}

// ───────────── 10. Privacidade do post (folha de baixo) ─────────────
@Composable
fun PrivacySheet(selected: Int, onSelect: (Int) -> Unit, onClose: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0x99000000)).tap { onClose() }) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(Q.CARD)
                .tap { }
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp), contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.width(40.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF555555)))
            }
            T("Quem pode ver este post", 17f, true, Q.TX, Modifier.padding(bottom = 8.dp))
            WHO.forEach { w ->
                val sel = selected == w.third
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF2A2A2E)))
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onSelect(w.third) }.padding(vertical = 13.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Ic(whoIcon(w.third), 24.dp, Q.SOFT)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        T(w.first, 15f, true)
                        T(w.second, 12.5f, false, Q.MU)
                    }
                    Box(
                        modifier = Modifier.size(22.dp).clip(CircleShape).border(2.dp, if (sel) Q.TX else Color(0xFF555555), CircleShape),
                        contentAlignment = Alignment.Center
                    ) { if (sel) Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Q.TX)) }
                }
            }
            Spacer(Modifier.height(12.dp))
            Btn("Pronto") { onClose() }
            Spacer(Modifier.height(10.dp))
        }
    }
}
