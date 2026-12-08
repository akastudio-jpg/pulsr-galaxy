package com.pulsr.galaxy.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pulsr.galaxy.engine.BodyAgeResult
import com.pulsr.galaxy.engine.DayScores
import com.pulsr.galaxy.engine.Insights
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TodayScreen(
    today: DayScores,
    bodyAge: BodyAgeResult?,
    isDemoMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val (headlineTitle, headlineBody) = Insights.headline(today)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0D12))
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (isDemoMode) "Pulsr Galaxy · Demo" else "Pulsr Galaxy",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White.copy(alpha = 0.7f),
        )

        Spacer(Modifier.height(16.dp))

        PulsrOrb(
            recovery = today.recovery,
            restingHr = today.raw.restingHr,
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = headlineTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = headlineBody,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.78f),
        )

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricCard(
                title = "Strain",
                value = String.format(Locale.US, "%.1f", today.strain),
                subtitle = "Meta 0–21",
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                title = "Sono",
                value = today.sleepPerformance?.let { "${it.roundToInt()}%" } ?: "--",
                subtitle = today.raw.sleep?.let {
                    String.format(Locale.US, "%.1fh / %.1fh", it.asleepSeconds / 3600.0, today.sleepNeedSeconds / 3600.0)
                } ?: "Sem registro",
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricCard(
                title = "HRV (SDNN)",
                value = today.raw.hrvSdnnMs?.let { "${it.roundToInt()} ms" } ?: "--",
                subtitle = "FC Repouso ${today.raw.restingHr?.roundToInt() ?: "--"} bpm",
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                title = "Body Age",
                value = bodyAge?.let { String.format(Locale.US, "%.1f anos", it.bodyAge) } ?: "--",
                subtitle = bodyAge?.let { "Cronológica ${it.chronological.toInt()}" } ?: "Calibrando (7d)",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141923)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.65f))
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
        }
    }
}
