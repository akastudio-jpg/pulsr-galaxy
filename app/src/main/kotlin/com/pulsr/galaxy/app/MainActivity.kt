package com.pulsr.galaxy.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import com.pulsr.galaxy.app.ui.TodayScreen
import com.pulsr.galaxy.engine.DemoDataSource
import com.pulsr.galaxy.engine.ScoreEngine
import com.pulsr.galaxy.engine.UserProfile

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        val profile = UserProfile(age = 30)
        val rawDays = DemoDataSource.generateDays(daysCount = 30)
        val scores = ScoreEngine.score(rawDays, profile)
        val bodyAge = ScoreEngine.bodyAge(scores, profile)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                TodayScreen(
                    today = scores.last(),
                    recentScores = scores,
                    bodyAge = bodyAge,
                    isDemoMode = true,
                )
            }
        }
    }
}
