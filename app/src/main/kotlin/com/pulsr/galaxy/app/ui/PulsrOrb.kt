package com.pulsr.galaxy.app.ui

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulsr.galaxy.engine.RecoveryZone
import kotlin.math.roundToInt

private const val ORB_AGSL = """
uniform float2 uResolution;
uniform float uTime;
uniform float3 uColor;
uniform float uPulse;

half4 main(float2 fragCoord) {
    float2 uv = (fragCoord - 0.5 * uResolution) / min(uResolution.x, uResolution.y);
    float r = length(uv);
    float angle = atan(uv.y, uv.x);

    float wave = 0.035 * sin(angle * 3.0 + uTime * 2.1) + 0.02 * cos(angle * 5.0 - uTime * 1.6);
    float radius = 0.36 + 0.025 * uPulse + wave;

    float ring = smoothstep(0.06, 0.0, abs(r - radius));
    float core = smoothstep(radius, 0.0, r) * 0.42;
    float glow = exp(-6.5 * abs(r - radius)) * 0.65;

    float intensity = clamp(ring + core + glow, 0.0, 1.0);
    return half4(uColor * intensity, intensity);
}
"""

/**
 * Equivalente em AGSL (Android 13+/S25) ao Orb.metal do Pulsr original:
 * pulsa no ritmo da FC de repouso e muda de cor conforme a zona de Recovery.
 */
@Composable
fun PulsrOrb(
    recovery: Double?,
    restingHr: Double?,
    modifier: Modifier = Modifier,
) {
    val zone = recovery?.let { RecoveryZone.from(it) } ?: RecoveryZone.YELLOW
    val baseColor = when (zone) {
        RecoveryZone.GREEN -> Color(0xFF2EE58B)
        RecoveryZone.YELLOW -> Color(0xFFFFC845)
        RecoveryZone.RED -> Color(0xFFFF4D5E)
    }

    val beatMs = ((60.0 / (restingHr ?: 60.0)) * 1000.0).roundToInt().coerceIn(500, 1400)
    val transition = rememberInfiniteTransition(label = "orb")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = 62.8318f,
        animationSpec = infiniteRepeatable(tween(20_000, easing = LinearEasing), RepeatMode.Restart),
        label = "orbTime",
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(beatMs / 2), RepeatMode.Reverse),
        label = "orbPulse",
    )

    Box(
        modifier = modifier.size(220.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            AgslOrbCanvas(time = time, pulse = pulse, color = baseColor)
        } else {
            Canvas(modifier = Modifier.size(220.dp)) {
                drawCircle(color = baseColor.copy(alpha = 0.25f + 0.15f * pulse))
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = recovery?.let { "${it.roundToInt()}%" } ?: "--",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                text = "RECOVERY",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.72f),
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun AgslOrbCanvas(
    time: Float,
    pulse: Float,
    color: Color,
) {
    val shader = remember { RuntimeShader(ORB_AGSL) }
    Canvas(modifier = Modifier.size(220.dp)) {
        shader.setFloatUniform("uResolution", size.width, size.height)
        shader.setFloatUniform("uTime", time)
        shader.setFloatUniform("uColor", color.red, color.green, color.blue)
        shader.setFloatUniform("uPulse", pulse)
        drawRect(brush = ShaderBrush(shader))
    }
}
