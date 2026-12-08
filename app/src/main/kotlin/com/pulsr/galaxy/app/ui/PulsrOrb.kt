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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulsr.galaxy.engine.RecoveryZone
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Shader AGSL com fitas de luz fluidas e núcleo volumétrico em degradê duplo,
 * inspirado no Orb.metal do Pulsr original.
 */
private const val LIQUID_ORB_AGSL = """
uniform float2 uResolution;
uniform float uTime;
uniform float3 uColorA;
uniform float3 uColorB;
uniform float uPulse;

half4 main(float2 fragCoord) {
    float2 uv = (fragCoord - 0.5 * uResolution) / min(uResolution.x, uResolution.y);
    float r = length(uv);
    float angle = atan(uv.y, uv.x);

    // Distorção orgânica em 3 harmônicos para efeito de fitas de energia
    float w1 = 0.032 * sin(angle * 3.0 + uTime * 1.4) + 0.016 * cos(angle * 5.0 - uTime * 1.1);
    float w2 = 0.026 * cos(angle * 4.0 - uTime * 1.7) + 0.014 * sin(angle * 2.0 + uTime * 0.9);
    float w3 = 0.018 * sin(angle * 6.0 + uTime * 2.1);

    float baseR = 0.34 + 0.026 * uPulse;
    float r1 = baseR + w1;
    float r2 = baseR * 0.94 + w2;
    float r3 = baseR * 1.05 + w3;

    float ribbon1 = exp(-28.0 * abs(r - r1)) * 0.95;
    float ribbon2 = exp(-24.0 * abs(r - r2)) * 0.75;
    float ribbon3 = exp(-34.0 * abs(r - r3)) * 0.55;

    // Núcleo suave e aura externa
    float core = smoothstep(baseR + 0.06, 0.0, r) * (0.28 + 0.14 * uPulse);
    float outerBloom = exp(-5.2 * max(r - baseR, 0.0)) * 0.32 * smoothstep(0.52, 0.25, r);

    float mixFactor = 0.5 + 0.5 * sin(angle * 2.0 + uTime * 0.8);
    float3 gradColor = mix(uColorA, uColorB, mixFactor);
    float3 highlight = float3(1.0, 1.0, 1.0) * (ribbon1 * 0.25);

    float alpha = clamp(ribbon1 * 0.65 + ribbon2 * 0.5 + ribbon3 * 0.4 + core + outerBloom, 0.0, 1.0);
    float3 finalRgb = gradColor * alpha + highlight;

    return half4(finalRgb, alpha);
}
"""

@Composable
fun PulsrOrb(
    recovery: Double?,
    restingHr: Double?,
    modifier: Modifier = Modifier,
) {
    val zone = recovery?.let { RecoveryZone.from(it) } ?: RecoveryZone.YELLOW
    val (colorA, colorB) = when (zone) {
        RecoveryZone.GREEN -> Color(0xFF19F5A5) to Color(0xFF00C2FF)
        RecoveryZone.YELLOW -> Color(0xFFFFD15C) to Color(0xFFFF7A3D)
        RecoveryZone.RED -> Color(0xFFFF4B6E) to Color(0xFFC81D77)
    }

    val beatMs = ((60.0 / (restingHr ?: 60.0)) * 1000.0).roundToInt().coerceIn(550, 1400)
    val transition = rememberInfiniteTransition(label = "liquidOrb")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = 62.8318f,
        animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing), RepeatMode.Restart),
        label = "orbTime",
    )
    // Fase normalizada 0..1 do ciclo cardíaco para gerar curva dupla (lub-dub) orgânica
    val beatPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(beatMs, easing = LinearEasing), RepeatMode.Restart),
        label = "beatPhase",
    )
    val pulse = remember(beatPhase) {
        val lub = exp(-((beatPhase - 0.18f) / 0.08f).pow(2))
        val dub = 0.55f * exp(-((beatPhase - 0.38f) / 0.10f).pow(2))
        (lub + dub).coerceIn(0f, 1f)
    }

    Box(
        modifier = modifier
            .size(252.dp)
            .clip(CircleShape)
            .border(
                width = 1.dp,
                brush = Brush.sweepGradient(
                    listOf(
                        colorA.copy(alpha = 0.35f),
                        Color.White.copy(alpha = 0.12f),
                        colorB.copy(alpha = 0.35f),
                        Color.White.copy(alpha = 0.06f),
                        colorA.copy(alpha = 0.35f),
                    ),
                ),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            AgslLiquidOrbCanvas(
                time = time,
                pulse = pulse,
                colorA = colorA,
                colorB = colorB,
            )
        } else {
            Canvas(modifier = Modifier.size(252.dp)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(colorA.copy(alpha = 0.45f), colorB.copy(alpha = 0.15f), Color.Transparent),
                    ),
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = recovery?.let { "${it.roundToInt()}%" } ?: "--",
                fontSize = 46.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1).sp,
                color = Color.White,
            )
            Text(
                text = "RECOVERY",
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 2.4.sp,
                color = Color.White.copy(alpha = 0.72f),
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun AgslLiquidOrbCanvas(
    time: Float,
    pulse: Float,
    colorA: Color,
    colorB: Color,
) {
    val shader = remember { RuntimeShader(LIQUID_ORB_AGSL) }
    Canvas(modifier = Modifier.size(252.dp)) {
        shader.setFloatUniform("uResolution", size.width, size.height)
        shader.setFloatUniform("uTime", time)
        shader.setFloatUniform("uColorA", colorA.red, colorA.green, colorA.blue)
        shader.setFloatUniform("uColorB", colorB.red, colorB.green, colorB.blue)
        shader.setFloatUniform("uPulse", pulse)
        drawRect(brush = ShaderBrush(shader))
    }
}
