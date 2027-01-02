package com.xenonware.mindcontrol.ui.res.watchfaces

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import com.xenonware.mindcontrol.SettingsManager

val LocalGlassMode = compositionLocalOf<Boolean?> { null }

// ── Einstellwerte ──────────────────────────────────────────────────────────────
// Alles hier ist fest im Shader verdrahtet, außer iSize.
// Als Einstellung nutzbar machen: `uniform float iX;` im Shader + setFloatUniform("iX", wert)
// in glassRenderEffect(). Zusätzlich den Wert in remember(size) eintragen, sonst zeichnet
// die Ebene nicht neu.
private const val GLASS_SHADER = """
uniform shader content;
uniform float2 iSize;   // Ebenengröße in Pixel

float slopeOf(float up, float down, float a) {
    return clamp((up - down) / max(a, 0.001), -1.0, 1.0);   // 0.001 = Schutz vor Division durch 0
}

float fitB(float b, float2 p, float2 lightDir, float a) {
    float m = max(content.eval(p + lightDir * b).a, content.eval(p - lightDir * b).a);
    return m < 0.5 * a ? b * 0.5 : b;   // 0.5 = wie viel Alpha eine Fläche haben muss um noch zu gelten
}

half4 main(float2 fragCoord) {
    half4 raw = content.eval(fragCoord);
    float a = raw.a;
    if (a <= 0.001) {   // Alpha-Grenze. GRÖSSER = weniger Pixel werden veredelt
        return half4(0.0);
    }

    float2 lightDir = float2(-0.70710678, -0.70710678);   // Licht oben-links. Vorzeichen tauschen = andere Richtung

    float bStart = min(iSize.x, iSize.y) * 0.005;   // Start-Breite für große Flächen. GRÖSSER = dickere Ränder, KLEINER = dünner
    float b = bStart;
    b = fitB(b, fragCoord, lightDir, a);   // 3x verkleinern bis die Breite zur Elementgröße passt
    b = fitB(b, fragCoord, lightDir, a);
    b = fitB(b, fragCoord, lightDir, a);
    b = max(b, 0.5);   // Mindestabstand px. GRÖSSER = weniger Flimmern an dünnen Strichen, KLEINER = dünnere Ränder auf kleinen Teilen

    float up = content.eval(fragCoord + lightDir * b).a;
    float down = content.eval(fragCoord - lightDir * b).a;
    float fineUp = content.eval(fragCoord + lightDir * max(b * 0.5, 0.35)).a;
    float fineDown = content.eval(fragCoord - lightDir * max(b * 0.5, 0.35)).a;
    float slope = clamp(slopeOf(fineUp, fineDown, a) + slopeOf(up, down, a), -1.0, 1.0);   // ±1 = Grenze, KLEINER = härter

    float lum = dot(unpremul(float4(raw)).rgb, float3(0.2126, 0.7152, 0.0722));   // Gewichte: nur Helligkeit, alles wird Grau

    float2 uv = fragCoord / iSize;
    float ramp = 1.0 - clamp((uv.x + uv.y) * 0.5, 0.0, 1.0);   // 0.5 = hängt an Licht oben-links

    float g = lum * mix(0.42, 1.0, ramp) + slope * 0.60;   // 0.42 = Helligkeit im Dunkeln, KLEINER = tieferer Schatten. 0.60 = Bevel-Stärke, GRÖSSER = härtere Kanten
    g = clamp(g, 0.0, 1.0);

    float base = 0.9;   // Alpha im Inneren. KLEINER = durchsichtiger, GRÖSSER = deckender
    float edgeA = 1.0;   // Alpha der Lichtkante. KLEINER = Kante durchsichtiger, GRÖSSER = Kante solider
    float glassA = max(base, abs(slope) * edgeA);   // max() = Lichtkanten bleiben deckender als das Innere
    float outA = a * glassA;   // a = schon vorhandenes Alpha wird nur mit dem Glas-Anteil multipliziert

    return half4(g * outA, g * outA, g * outA, outA);
}
"""

private fun glassRenderEffect(size: IntSize): RenderEffect? {
    if ((size.width <= 0) || (size.height <= 0)) return null
    val shader = android.graphics.RuntimeShader(GLASS_SHADER)
    shader.setFloatUniform("iSize", size.width.toFloat(), size.height.toFloat())
    return android.graphics.RenderEffect
        .createRuntimeShaderEffect(shader, "content")
        .asComposeRenderEffect()
}

@Composable
fun GlassWatch(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val override = LocalGlassMode.current
    val context = LocalContext.current
    val savedEnabled = remember(context) { SettingsManager.isGlassModeEnabled(context) }
    val enabled = override ?: savedEnabled

    if (!enabled) {
        Box(modifier = modifier) { content() }
        return
    }

    var size by remember { mutableStateOf(IntSize.Zero) }
    // Neu bauen bei Größenänderung. Neue Uniform-Werte hier mit eintragen.
    val effect = remember(size) { glassRenderEffect(size) }

    Box(
        modifier = modifier
            .onSizeChanged { size = it }
            .graphicsLayer { renderEffect = effect }
    ) {
        content()
    }
}
