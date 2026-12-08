package com.pulsr.galaxy.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulsr.galaxy.engine.BodyAgeResult
import com.pulsr.galaxy.engine.DayScores
import com.pulsr.galaxy.engine.Insights
import com.pulsr.galaxy.engine.RecoveryZone
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TodayScreen(
    today: DayScores,
    recentScores: List<DayScores>,
    bodyAge: BodyAgeResult?,
    isDemoMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val (headlineTitle, headlineBody) = Insights.headline(today)
    val zone = today.recovery?.let { RecoveryZone.from(it) } ?: RecoveryZone.YELLOW
    val accentColor = when (zone) {
        RecoveryZone.GREEN -> Color(0xFF19F5A5)
        RecoveryZone.YELLOW -> Color(0xFFFFD15C)
        RecoveryZone.RED -> Color(0xFFFF4B6E)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF060913),
                        Color(0xFF0C1324),
                        Color(0xFF070A11),
                    ),
                ),
            ),
    ) {
        // Aura sutil no topo acompanhando a zona de Recovery
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.16f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Pill de cabeçalho translúcido
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.07f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
                Text(
                    text = if (isDemoMode) "Pulsr Galaxy · Modo Demo" else "Pulsr Galaxy · Watch 7",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }

            Spacer(Modifier.height(18.dp))

            PulsrOrb(
                recovery = today.recovery,
                restingHr = today.raw.restingHr,
            )

            Spacer(Modifier.height(18.dp))

            // Card principal de insight em glassmorphism
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 28,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = headlineTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = headlineBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.76f),
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricGlassCard(
                    title = "Strain",
                    value = String.format(Locale.US, "%.1f", today.strain),
                    subtitle = "Escala 0–21",
                    progress = (today.strain / 21.0).toFloat().coerceIn(0f, 1f),
                    accent = Color(0xFF4CC9F0),
                    modifier = Modifier.weight(1f),
                )
                MetricGlassCard(
                    title = "Sono",
                    value = today.sleepPerformance?.let { "${it.roundToInt()}%" } ?: "--",
                    subtitle = today.raw.sleep?.let {
                        String.format(
                            Locale.US,
                            "%.1fh / %.1fh",
                            it.asleepSeconds / 3600.0,
                            today.sleepNeedSeconds / 3600.0,
                        )
                    } ?: "Sem registro",
                    progress = ((today.sleepPerformance ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f),
                    accent = Color(0xFF9B7BFF),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricGlassCard(
                    title = "HRV (SDNN)",
                    value = today.raw.hrvSdnnMs?.let { "${it.roundToInt()} ms" } ?: "--",
                    subtitle = "FC Repouso ${today.raw.restingHr?.roundToInt() ?: "--"} bpm",
                    progress = ((today.raw.hrvSdnnMs ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f),
                    accent = Color(0xFF19F5A5),
                    modifier = Modifier.weight(1f),
                )
                MetricGlassCard(
                    title = "Body Age",
                    value = bodyAge?.let { String.format(Locale.US, "%.1f", it.bodyAge) } ?: "--",
                    subtitle = bodyAge?.let { "Cronológica ${it.chronological.toInt()} anos" } ?: "Calibrando (7d)",
                    progress = bodyAge?.let {
                        (1f - ((it.bodyAge - 15.0) / 60.0).toFloat()).coerceIn(0.15f, 1f)
                    } ?: 0f,
                    accent = Color(0xFFFFB703),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(14.dp))

            // Tendência dos últimos 7 dias em barras translúcidas
            val last7 = recentScores.takeLast(7)
            if (last7.isNotEmpty()) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26,
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Recovery · Últimos 7 dias",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                            Text(
                                text = "${today.raw.steps.roundToInt()} passos hoje",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.55f),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            last7.forEach { day ->
                                val rec = (day.recovery ?: 0.0).toFloat().coerceIn(8f, 100f)
                                val barColor = when (day.recovery?.let { RecoveryZone.from(it) }) {
                                    RecoveryZone.GREEN -> Color(0xFF19F5A5)
                                    RecoveryZone.YELLOW -> Color(0xFFFFD15C)
                                    RecoveryZone.RED -> Color(0xFFFF4B6E)
                                    null -> Color.White.copy(alpha = 0.2f)
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((rec * 0.44f).dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        barColor.copy(alpha = 0.9f),
                                                        barColor.copy(alpha = 0.25f),
                                                    ),
                                                ),
                                            ),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${day.date.dayOfMonth}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.5f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Int = 26,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.10f),
                        Color.White.copy(alpha = 0.04f),
                    ),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color.White.copy(alpha = 0.05f),
                    ),
                ),
                shape = shape,
            )
            .padding(18.dp),
    ) {
        content()
    }
}

@Composable
private fun MetricGlassCard(
    title: String,
    value: String,
    subtitle: String,
    progress: Float,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier, cornerRadius = 26) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.65f),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Spacer(Modifier.height(10.dp))
            // Barra de progresso em degradê
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(accent.copy(alpha = 0.55f), accent),
                            ),
                        ),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.60f),
            )
        }
    }
}
