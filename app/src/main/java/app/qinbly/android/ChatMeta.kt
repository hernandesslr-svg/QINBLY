package app.qinbly.android

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Hora local da mensagem ("14:32") a partir da data ISO; vazio se não der para ler. */
internal fun qinblyMsgTime(iso: String): String = try {
    java.time.Instant.parse(iso).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
} catch (_: Exception) { "" }

/** Hora (e vistos, nas minhas) dentro do balão, no cantinho de baixo à direita. */
@Composable
internal fun QinblyBubbleMeta(time: String, isOwn: Boolean, seen: Boolean, color: Color, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        if (time.isNotBlank()) Text(time, color = color, fontSize = 11.sp, maxLines = 1)
        if (isOwn) Icon(Icons.Default.DoneAll, contentDescription = if (seen) "Vista" else "Enviada", tint = if (seen) Color(0xFF9FE8FF) else color, modifier = Modifier.padding(start = 3.dp).size(15.dp))
    }
}

/** Ícone dos "dois tracinhos" (opções da conversa), no lugar dos três pontinhos. */
@Composable
internal fun QinblyTwoDashIcon(tint: Color, size: Dp = 26.dp) {
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val w = this.size.width
        val stroke = w * 2.6f / 24f
        val x1 = w * 5.5f / 24f
        val x2 = w * 18.5f / 24f
        drawLine(tint, Offset(x1, w * 9f / 24f), Offset(x2, w * 9f / 24f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(x1, w * 15f / 24f), Offset(x2, w * 15f / 24f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}
