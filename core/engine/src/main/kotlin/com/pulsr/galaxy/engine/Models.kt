package com.pulsr.galaxy.engine

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/**
 * Estágios de sono suportados pelo motor de cálculo.
 * Mapeia tanto os estágios do Pulsr original quanto os do Android Health Connect.
 */
enum class SleepStage(val title: String, val depth: Int) {
    AWAKE("Awake", 0),
    REM("REM", 1),
    CORE("Light", 2),
    DEEP("Deep", 3),
    ASLEEP("Asleep", 2);
}

data class SleepSegment(
    val stage: SleepStage,
    val start: Instant,
    val end: Instant,
) {
    val durationSeconds: Double
        get() = Duration.between(start, end).toMillis() / 1000.0
}

data class SleepSession(
    val segments: List<SleepSegment>,
) {
    val start: Instant
        get() = segments.minOfOrNull { it.start } ?: Instant.EPOCH

    val end: Instant
        get() = segments.maxOfOrNull { it.end } ?: Instant.EPOCH

    val inBedSeconds: Double
        get() = if (segments.isEmpty()) 0.0 else Duration.between(start, end).toMillis() / 1000.0

    val asleepSeconds: Double
        get() = segments.filter { it.stage != SleepStage.AWAKE }.sumOf { it.durationSeconds }

    val hasStages: Boolean
        get() = segments.any {
            it.stage == SleepStage.REM || it.stage == SleepStage.CORE || it.stage == SleepStage.DEEP
        }

    fun durationOf(stage: SleepStage): Double =
        segments.filter { it.stage == stage }.sumOf { it.durationSeconds }

    /** Proporção de sono restaurador (Deep + REM) sobre o tempo total dormido. */
    val restorativeShare: Double?
        get() {
            val totalAsleep = asleepSeconds
            if (!hasStages || totalAsleep <= 0.0) return null
            return (durationOf(SleepStage.DEEP) + durationOf(SleepStage.REM)) / totalAsleep
        }
}

data class HeartRatePoint(
    val timestamp: Instant,
    val bpm: Double,
)

data class WorkoutSummary(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val start: Instant,
    val end: Instant,
    val isStrength: Boolean = false,
    val energyKcal: Double? = null,
) {
    val durationSeconds: Double
        get() = Duration.between(start, end).toMillis() / 1000.0
}

/**
 * Dados brutos de um dia coletados via Health Connect (S25) + Samsung Health Sensor SDK (Watch 7).
 */
data class RawDay(
    val date: LocalDate,
    val sleep: SleepSession? = null,
    val hrvSdnnMs: Double? = null,
    val restingHr: Double? = null,
    val respiratoryRate: Double? = null,
    val skinTemperatureCelsius: Double? = null,
    val spo2: Double? = null, // 0.0..1.0
    val heartRate: List<HeartRatePoint> = emptyList(),
    val steps: Double = 0.0,
    val activeEnergyKcal: Double = 0.0,
    val workouts: List<WorkoutSummary> = emptyList(),
    val vo2Max: Double? = null,
)

enum class RecoveryZone {
    RED, YELLOW, GREEN;

    companion object {
        fun from(recovery: Double): RecoveryZone = when {
            recovery >= 67.0 -> GREEN
            recovery >= 34.0 -> YELLOW
            else -> RED
        }
    }
}

data class StressPoint(
    val timestamp: Instant,
    val level: Double, // 0.0..3.0
)

enum class StressLevel(val title: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun from(value: Double): StressLevel = when {
            value < 1.0 -> LOW
            value < 2.0 -> MEDIUM
            else -> HIGH
        }
    }
}

data class Baseline(
    val mean: Double,
    val sd: Double,
    val samples: Int,
) {
    fun z(value: Double): Double = (value - mean) / maxOf(sd, 0.0001)
}

data class DayScores(
    val raw: RawDay,
    val recovery: Double? = null,
    val hrvBaseline: Baseline? = null,
    val rhrBaseline: Baseline? = null,
    val respBaseline: Baseline? = null,
    val tempBaseline: Baseline? = null,
    val isCalibrating: Boolean = true,
    val sleepPerformance: Double? = null,
    val sleepNeedSeconds: Double = 8.0 * 3600.0,
    val hoursVsNeeded: Double? = null,
    val sleepConsistency: Double? = null,
    val sleepEfficiency: Double? = null,
    val strain: Double = 0.0,
    val zoneMinutes: List<Double> = List(6) { 0.0 },
    val strengthMinutes: Double = 0.0,
    val workoutStrain: Map<UUID, Double> = emptyMap(),
    val stress: List<StressPoint> = emptyList(),
) {
    val date: LocalDate get() = raw.date
    val latestStress: Double? get() = stress.lastOrNull()?.level
}

data class BodyAgeFactor(
    val name: String,
    val value: String,
    val years: Double, // negativo = mais jovem
)

data class BodyAgeResult(
    val chronological: Double,
    val bodyAge: Double,
    val factors: List<BodyAgeFactor>,
) {
    val difference: Double get() = bodyAge - chronological
}

enum class Sex {
    MALE, FEMALE, OTHER
}

data class UserProfile(
    val name: String = "",
    val age: Int = 30,
    val sex: Sex = Sex.MALE,
    val sleepGoalHours: Double = 7.75,
    val maxHeartRateOverride: Int? = null,
) {
    /** Tanaka et al. (2001): 208 - 0.7 * idade, salvo override manual. */
    val maxHeartRate: Double
        get() = maxHeartRateOverride?.toDouble() ?: (208.0 - 0.7 * age)
}
