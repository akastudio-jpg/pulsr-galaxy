package com.pulsr.galaxy.engine

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class ScoreEngineTest {

    @Test
    fun `average night lands near 59 percent recovery`() {
        val profile = UserProfile(age = 30, sex = Sex.MALE, sleepGoalHours = 7.75)
        val day = LocalDate.of(2026, 12, 1)
        val sleepStart = day.minusDays(1).atTime(23, 0).toInstant(ZoneOffset.UTC)
        val sleepEnd = day.atTime(6, 45).toInstant(ZoneOffset.UTC)

        val raw = RawDay(
            date = day,
            sleep = SleepSession(listOf(SleepSegment(SleepStage.CORE, sleepStart, sleepEnd))),
            hrvSdnnMs = 45.0,
            restingHr = 60.0,
            respiratoryRate = 15.0,
        )

        val scored = ScoreEngine.score(listOf(raw), profile, ZoneOffset.UTC).single()
        val rec = scored.recovery
        assertNotNull(rec)
        // Com z = 0 para HRV/RHR/Resp e sleepPerformance = 94% (100% meta + 100% eficiência), recovery ~= 62.03%
        assertEquals(62.03, rec!!, 0.5)
        assertTrue(scored.isCalibrating)
        assertEquals(RecoveryZone.YELLOW, RecoveryZone.from(rec))

        // Com sleepPerformance = 85% (z_sleep = 0), sigmoid(0.35) ~= 58.66%
        val baselineRec = ScoreEngine.recovery(
            raw = raw,
            hrvBase = scored.hrvBaseline,
            rhrBase = scored.rhrBaseline,
            respBase = scored.respBaseline,
            sleepPerformance = 85.0,
        )
        assertEquals(58.66, baselineRec!!, 0.1)
    }

    @Test
    fun `calibration completes after 7 nights with HRV`() {
        val profile = UserProfile(age = 30, sex = Sex.MALE)
        val days = (0 until 8).map { i ->
            val d = LocalDate.of(2026, 12, 1).plusDays(i.toLong())
            RawDay(
                date = d,
                hrvSdnnMs = 50.0 + i,
                restingHr = 58.0,
            )
        }
        val scores = ScoreEngine.score(days, profile, ZoneOffset.UTC)
        assertTrue(scores[6].isCalibrating)
        assertFalse(scores[7].isCalibrating)
    }

    @Test
    fun `strain increases with sustained elevated heart rate and fills gaps up to 10 min`() {
        val profile = UserProfile(age = 30, sex = Sex.MALE) // maxHR = 187
        val baseTime = Instant.parse("2026-12-01T10:00:00Z")
        // Amostras a cada 5 minutos por 30 minutos a 150 bpm (serão interpoladas minuto a minuto)
        val points = (0..6).map { i ->
            HeartRatePoint(timestamp = baseTime.plusSeconds(i * 300L), bpm = 150.0)
        }
        val result = ScoreEngine.strain(
            heartRate = points,
            restingHr = 60.0,
            profile = profile,
            workouts = emptyList(),
        )
        assertEquals(31.0, result.zoneMinutes.sum(), 0.01)
        assertTrue(result.strain in 5.0..15.0)
    }

    @Test
    fun `hrv calculator filters invalid ibi and computes sdnn and rmssd`() {
        // Inclui 2 outliers inválidos (150ms e 2500ms) que devem ser descartados
        val ibi = listOf(150.0, 800.0, 820.0, 790.0, 810.0, 2500.0)
        val metrics = HrvCalculator.computeFromIbi(ibi)
        assertNotNull(metrics)
        assertEquals(4, metrics!!.validIntervals)
        assertTrue(metrics.sdnnMs > 10.0)
        assertTrue(metrics.rmssdMs > 15.0)

        assertNull(HrvCalculator.computeFromIbi(listOf(100.0, 800.0)))
    }

    @Test
    fun `demo data source generates 30 days and produces valid scores and body age`() {
        val profile = UserProfile(age = 30, sex = Sex.MALE)
        val rawDays = DemoDataSource.generateDays(daysCount = 30, zoneId = ZoneOffset.UTC)
        assertEquals(30, rawDays.size)

        val scores = ScoreEngine.score(rawDays, profile, ZoneOffset.UTC)
        assertEquals(30, scores.size)
        assertFalse(scores.last().isCalibrating)
        assertNotNull(scores.last().recovery)
        // Dias pares no DemoDataSource têm treino, gerando Strain > 0
        assertTrue(scores[28].strain > 0.0)

        val bodyAge = ScoreEngine.bodyAge(scores, profile)
        assertNotNull(bodyAge)
        assertTrue(bodyAge!!.factors.isNotEmpty())

        val (title, body) = Insights.headline(scores.last())
        assertTrue(title.isNotBlank() && body.isNotBlank())
    }

    @Test
    fun `journal engine computes recovery impact when at least 3 yes and 3 no samples exist`() {
        val profile = UserProfile(age = 30, sex = Sex.MALE)
        val start = LocalDate.of(2026, 12, 1)
        val rawDays = (0 until 10).map { i ->
            val prevWasAlcohol = (i - 1) in listOf(0, 2, 4)
            RawDay(
                date = start.plusDays(i.toLong()),
                hrvSdnnMs = if (prevWasAlcohol) 34.0 else 56.0,
                restingHr = if (prevWasAlcohol) 66.0 else 56.0,
            )
        }
        val scores = ScoreEngine.score(rawDays, profile, ZoneOffset.UTC)
        val entries = (0 until 8).map { i ->
            JournalEntry(
                date = start.plusDays(i.toLong()),
                behaviors = mapOf("alcool" to (i in listOf(0, 2, 4))),
            )
        }
        val impacts = JournalEngine.computeImpacts(entries, scores)
        assertEquals(1, impacts.size)
        assertEquals("alcool", impacts.first().behavior)
        assertTrue(impacts.first().percentChange < -10.0)
    }
}
