package com.pulsr.galaxy.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.pulsr.galaxy.engine.DayScores
import com.pulsr.galaxy.engine.DemoDataSource
import com.pulsr.galaxy.engine.RecoveryZone
import com.pulsr.galaxy.engine.ScoreEngine
import com.pulsr.galaxy.engine.UserProfile
import java.util.Locale
import kotlin.math.roundToInt

class WearTodayActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val profile = UserProfile(age = 30)
        val today = ScoreEngine.score(DemoDataSource.generateDays(30), profile).last()

        setContent {
            MaterialTheme {
                WearTodayScreen(today = today)
            }
        }
    }
}

@Composable
fun WearTodayScreen(today: DayScores) {
    val zoneColor = when (today.recovery?.let { RecoveryZone.from(it) }) {
        RecoveryZone.GREEN -> Color(0xFF2EE58B)
        RecoveryZone.YELLOW -> Color(0xFFFFC845)
        RecoveryZone.RED -> Color(0xFFFF4D5E)
        null -> Color.Gray
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "RECOVERY",
            style = MaterialTheme.typography.caption2,
            color = Color.White.copy(alpha = 0.65f),
        )
        Text(
            text = today.recovery?.let { "${it.roundToInt()}%" } ?: "--",
            style = MaterialTheme.typography.display2,
            fontWeight = FontWeight.Bold,
            color = zoneColor,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = String.format(Locale.US, "Strain %.1f · Sono %d%%", today.strain, (today.sleepPerformance ?: 0.0).roundToInt()),
            style = MaterialTheme.typography.caption1,
            color = Color.White,
        )
    }
}
