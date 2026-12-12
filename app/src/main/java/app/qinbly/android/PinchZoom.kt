package app.qinbly.android

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged

/**
 * Zoom de pinça (dois dedos) em fotos. Um dedo só continua rolando a tela normalmente.
 * [snapBack] = true (feed): ao soltar, a foto volta ao tamanho normal. false (visualizador): fica onde parou e,
 * com zoom, um dedo arrasta a foto.
 */
internal fun Modifier.qinblyPinchZoom(snapBack: Boolean, maxScale: Float = 5f): Modifier = composed {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var released by remember { mutableIntStateOf(0) }
    LaunchedEffect(released) {
        if (snapBack && released > 0 && (scale > 1.001f || offset != Offset.Zero)) {
            val s0 = scale; val o0 = offset
            animate(0f, 1f, animationSpec = tween(220)) { v, _ ->
                scale = s0 + (1f - s0) * v
                offset = o0 * (1f - v)
            }
        }
    }
    this
        .pointerInput(snapBack) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                var touched = false
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val pressed = event.changes.count { it.pressed }
                    val zooming = pressed >= 2
                    val panning = pressed == 1 && scale > 1.01f && !snapBack
                    if (zooming || panning) {
                        touched = true
                        val zoom = if (zooming) event.calculateZoom() else 1f
                        val pan = event.calculatePan()
                        val ns = (scale * zoom).coerceIn(1f, maxScale)
                        val centroid = event.calculateCentroid(useCurrent = true)
                        val c = if (centroid.isSpecified()) centroid - Offset(size.width / 2f, size.height / 2f) else Offset.Zero
                        val ratio = if (scale > 0f) ns / scale else 1f
                        val maxX = size.width * (ns - 1f) / 2f
                        val maxY = size.height * (ns - 1f) / 2f
                        val raw = c + pan + (offset - c) * ratio
                        offset = Offset(raw.x.coerceIn(-maxX, maxX), raw.y.coerceIn(-maxY, maxY))
                        scale = ns
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    }
                } while (event.changes.any { it.pressed })
                if (touched) released++
            }
        }
        .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y }
}

private fun Offset.isSpecified(): Boolean = x.isFinite() && y.isFinite()
