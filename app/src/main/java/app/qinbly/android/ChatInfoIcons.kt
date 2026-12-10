package app.qinbly.android

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Ícones da tela de informações da conversa, desenhados do jeito do esboço (grade 24x24, traço arredondado). */
private fun DrawScope.parsed(d: String) = PathParser().parsePathString(d).toPath()

@Composable
internal fun QinblyInfoIcon(kind: String, tint: Color, size: Dp = 24.dp, strokeWidth: Float = QINBLY_STROKE) {
    Canvas(Modifier.size(size)) {
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        scale(this.size.width / 24f, Offset.Zero) {
            when (kind) {
                "stories" -> {
                    drawCircle(tint, radius = 8.4f, center = Offset(12f, 12f), style = Stroke(width = strokeWidth, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 3.4f))))
                    drawPath(parsed("M4.5 4.5l15 15"), tint, style = stroke)
                }
                "share" -> drawPath(parsed("M14 4.5l6 5.5-6 5.5v-3.2c-4.6-.4-7.5 1-9.5 4.2.4-5.2 3.6-8.6 9.5-9z"), tint, style = stroke)
            }
        }
    }
}
