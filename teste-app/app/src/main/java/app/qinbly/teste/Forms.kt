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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    hint: String = "",
    tall: Boolean = false,
    right: String = ""
) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 6.dp)) {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Q.MU
            )
            Text(text = right, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Q.MU)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (tall) 90.dp else 48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Q.CD)
                .border(1.dp, Q.LN, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = if (tall) 12.dp else 0.dp),
            contentAlignment = if (tall) Alignment.TopStart else Alignment.CenterStart
        ) {
            if (value.isEmpty() && hint.isNotEmpty()) {
                Text(text = hint, fontSize = 16.sp, color = Q.MU)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, color = Q.INK),
                cursorBrush = SolidColor(Q.INK)
            )
        }
    }
}

@Composable
private fun ToggleRow(title: String, desc: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Q.CD)
            .border(1.dp, Q.LN, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = Q.INK)
            Text(text = desc, fontSize = 13.sp, lineHeight = 18.sp, color = Q.MU)
        }
        Switch(
            checked = on,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Q.INK,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Q.OFF,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
fun EditProfileScreen(start: ProfileData, onCancel: () -> Unit, onSave: (ProfileData) -> Unit) {
    var name by remember { mutableStateOf(start.name) }
    var user by remember { mutableStateOf(start.user) }
    var bio by remember { mutableStateOf(start.bio) }
    var link by remember { mutableStateOf(start.link) }
    var priv by remember { mutableStateOf(start.priv) }
    var likes by remember { mutableStateOf(start.showLikes) }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Cancelar",
                modifier = Modifier.weight(1f).clickable { onCancel() },
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = Q.INK
            )
            Text(
                text = "Editar perfil",
                modifier = Modifier.weight(2f),
                fontFamily = Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                color = Q.INK
            )
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                Pill("Salvar", true, height = 38.dp, hPad = 20.dp) {
                    onSave(ProfileData(name, user, bio, link, priv, likes))
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Avatar(name.ifEmpty { "V" }.take(1), 100.dp, ring = true)
                Spacer(Modifier.height(8.dp))
                Text(text = "Alterar foto", fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = Q.AC)
            }
            Field("Nome", name, { name = it })
            Field("Usuário", user, { user = it.replace(" ", "") })
            Field("Bio", bio, { if (it.length <= 150) bio = it }, tall = true, right = bio.length.toString() + " / 150")
            Field("Link", link, { link = it }, hint = "Adicionar link")
            Spacer(Modifier.height(6.dp))
            ToggleRow("Perfil privado", "Só quem você aprovar vê seus posts.", priv) { priv = it }
            ToggleRow("Mostrar curtidas", "Suas curtidas aparecem no seu perfil.", likes) { likes = it }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun NewPostScreen(onCancel: () -> Unit) {
    var text by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Cancelar",
                modifier = Modifier.weight(1f).clickable { onCancel() },
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = Q.INK
            )
            // Teste: não publica nada, só fecha.
            Pill("Publicar", true, height = 40.dp, hPad = 22.dp) { onCancel() }
        }
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Q.CD)
                    .border(1.dp, Q.LN, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth().heightIn(min = 130.dp)) {
                    if (text.isEmpty()) {
                        Text(text = "O que você quer compartilhar? (opcional)", fontSize = 16.sp, color = Q.MU)
                    }
                    BasicTextField(
                        value = text,
                        onValueChange = { if (it.length <= 280) text = it },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, color = Q.INK),
                        cursorBrush = SolidColor(Q.INK)
                    )
                }
                Text(
                    text = text.length.toString() + "/280",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End,
                    fontSize = 13.sp,
                    color = Q.MU
                )
            }
        }
    }
}
