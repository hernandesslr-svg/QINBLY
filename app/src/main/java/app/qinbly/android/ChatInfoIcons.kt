package app.qinbly.android

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
private val InfoIconAccent = Color(0xFFB9A4FF)

private fun DrawScope.parsed(d: String) = PathParser().parsePathString(d).toPath()

@Composable
internal fun QinblyInfoIcon(kind: String, tint: Color, size: Dp = 24.dp, strokeWidth: Float = QINBLY_STROKE) {
    Canvas(Modifier.size(size)) {
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        scale(this.size.width / 24f, Offset.Zero) {
            when (kind) {
                "bubble" -> {
                    drawPath(parsed("M7.5 5.5h9a4.5 4.5 0 0 1 0 9H13l-3.6 3.2v-3.2H7.5a4.5 4.5 0 0 1 0-9z"), tint, style = stroke)
                    drawPath(parsed("M12 12.6s-2.7-1.6-2.7-3.6a1.5 1.5 0 0 1 2.7-.9 1.5 1.5 0 0 1 2.7.9c0 2-2.7 3.6-2.7 3.6z"), InfoIconAccent)
                }
                "wall" -> {
                    drawRoundRect(tint, topLeft = Offset(3.5f, 4.5f), size = Size(17f, 15f), cornerRadius = CornerRadius(3.5f, 3.5f), style = stroke)
                    drawPath(parsed("M3.5 16.2l5-4.8 4 3.8 2.6-2.4 5.4 4.6"), tint, style = stroke)
                    drawPath(parsed("M16.8 6.4l.7 1.6 1.6.7-1.6.7-.7 1.6-.7-1.6-1.6-.7 1.6-.7z"), InfoIconAccent)
                }
                "stories" -> {
                    drawCircle(tint, radius = 8.4f, center = Offset(12f, 12f), style = Stroke(width = strokeWidth, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 3.4f))))
                    drawCircle(InfoIconAccent, radius = 3.9f, center = Offset(12f, 12f))
                    drawPath(parsed("M4.5 4.5l15 15"), tint, style = stroke)
                }
                "clean" -> {
                    drawPath(parsed("M4.4 14.6l8.2-8.2a2 2 0 0 1 2.8 0l3.2 3.2a2 2 0 0 1 0 2.8l-6.3 6.3H8.6z"), tint, style = stroke)
                    drawPath(parsed("M9.6 10.6l5.3 5.3"), tint, style = stroke)
                    drawPath(parsed("M8.6 19.9H20"), tint, style = stroke)
                    drawPath(parsed("M18.6 3.6l.55 1.25 1.25.55-1.25.55-.55 1.25-.55-1.25-1.25-.55 1.25-.55z"), InfoIconAccent)
                }
                "share" -> drawPath(parsed("M14 4.5l6 5.5-6 5.5v-3.2c-4.6-.4-7.5 1-9.5 4.2.4-5.2 3.6-8.6 9.5-9z"), tint, style = stroke)
            }
        }
    }
}
