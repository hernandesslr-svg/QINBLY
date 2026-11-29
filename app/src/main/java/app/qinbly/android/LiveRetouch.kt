package app.qinbly.android

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.view.View
import androidx.annotation.RequiresApi

/**
 * Retoque ao vivo na prévia da câmera (Android 13 ou mais novo): suaviza só as áreas de cor de pele,
 * preservando olhos, cabelo e bordas (filtro bilateral), e dá um leve brilho. Em Androids mais antigos não faz nada.
 */
private const val QINBLY_RETOUCH_AGSL = """
uniform shader image;
half4 main(float2 p) {
    half4 c = image.eval(p);
    half3 sum = half3(0.0);
    float wsum = 0.0;
    for (int i = -2; i <= 2; i++) {
        for (int j = -2; j <= 2; j++) {
            half4 s = image.eval(p + float2(float(i), float(j)) * 2.5);
            float d = distance(s.rgb, c.rgb);
            float w = exp(-d * d * 60.0) * exp(-float(i * i + j * j) * 0.12);
            sum += s.rgb * half(w);
            wsum += w;
        }
    }
    half3 sm = sum / half(wsum);
    float warm = c.r - c.b;
    float skin = step(c.g, c.r) * step(c.b, c.g) * smoothstep(0.03, 0.12, warm) * step(0.28, c.r);
    half3 outc = mix(c.rgb, sm, half(0.9 * skin));
    outc = outc + half3(0.03 * skin);
    return half4(outc, c.a);
}
"""

@RequiresApi(33)
private fun qinblyRetouchEffect(): RenderEffect = RenderEffect.createRuntimeShaderEffect(RuntimeShader(QINBLY_RETOUCH_AGSL), "image")

/** Liga ou desliga o retoque ao vivo na [view] da prévia. Devolve false se este Android não suporta. */
internal fun qinblyLiveRetouch(view: View?, on: Boolean): Boolean {
    if (view == null) return true
    if (Build.VERSION.SDK_INT < 33) return !on
    return try {
        view.setRenderEffect(if (on) qinblyRetouchEffect() else null)
        true
    } catch (_: Throwable) { false }
}
