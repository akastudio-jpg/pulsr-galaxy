package com.pulsr.galaxy.engine

import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Motor de cálculo do Pulsr portado 1:1 de `Shared/ScoreEngine.swift` para Kotlin puro.
 * Todas as fórmulas seguem `docs/ALGORITHMS.md` do repositório original `0xCodez/pulsr`.
 */
object ScoreEngine {
    const val BASELINE_WINDOW = 30
    const val CALIBRATION_NIGHTS = 7

    /**
     * `days` deve estar ordenado do mais antigo para o mais recente.
     * Cada dia é calculado usando apenas os dias anteriores como linha de base.
     */
    fun score(
        days: List<RawDay>,
        profile: UserProfile,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<DayScores> {
        val result = mutableListOf<DayScores>()

        for ((i, raw) in days.withIndex()) {
            val history = days.subList(maxOf(0, i - BASELINE_WINDOW), i)

            val hrvBase = baseline(
                values = history.mapNotNull { it.hrvSdnnMs?.takeIf { v -> v > 0 }?.let(::ln) },
                prior = Baseline(mean = ln(45.0), sd = 0.30, samples = 0),
            )
            val rhrBase = baseline(
                values = history.mapNotNull { it.restingHr },
                prior = Baseline(mean = 60.0, sd = 5.0, samples = 0),
            )
            val respBase = baseline(
                values = history.mapNotNull { it.respiratoryRate },
                prior = Baseline(mean = 15.0, sd = 1.0, samples = 0),
            )
            val tempBase = baseline(
                values = history.mapNotNull { it.skinTemperatureCelsius },
                prior = null,
            )
            val isCalibrating = history.count { it.hrvSdnnMs != null } < CALIBRATION_NIGHTS

            val effectiveRhr = raw.restingHr ?: rhrBase?.mean ?: 60.0
            val strainResult = strain(
                heartRate = raw.heartRate,
                restingHr = effectiveRhr,
                profile = profile,
                workouts = raw.workouts,
            )
            val strengthMinutes = raw.workouts.filter { it.isStrength }.sumOf { it.durationSeconds } / 60.0

            val previous = result.lastOrNull()
            val sleepNeedSec = sleepNeed(
                profile = profile,
                previousStrain = previous?.strain,
                recent = result.takeLast(3),
            )

            var hoursVsNeeded: Double? = null
            var sleepEfficiency: Double? = null
            var sleepConsistency: Double? = null
            var sleepPerformance: Double? = null

            raw.sleep?.let { sleep ->
                val priorSleeps = history.takeLast(4).mapNotNull { it.sleep }
                hoursVsNeeded = minOf(1.0, sleep.asleepSeconds / sleepNeedSec)
                sleepEfficiency = if (sleep.inBedSeconds > 0.0) sleep.asleepSeconds / sleep.inBedSeconds else null
                sleepConsistency = consistency(sleep, priorSleeps, zoneId)
                sleepPerformance = 100.0 * (
                    0.6 * (hoursVsNeeded ?: 0.0) +
                        0.2 * (sleepConsistency ?: 0.7) +
                        0.2 * (sleepEfficiency ?: 0.85)
                    )
            }

            val recoveryScore = recovery(
                raw = raw,
                hrvBase = hrvBase,
                rhrBase = rhrBase,
                respBase = respBase,
                sleepPerformance = sleepPerformance,
            )

            val stressPoints = stress(
                heartRate = raw.heartRate,
                restingHr = effectiveRhr,
                maxHr = profile.maxHeartRate,
                sleep = raw.sleep,
                workouts = raw.workouts,
            )

            result.add(
                DayScores(
                    raw = raw,
                    recovery = recoveryScore,
                    hrvBaseline = hrvBase,
                    rhrBaseline = rhrBase,
                    respBaseline = respBase,
                    tempBaseline = tempBase,
                    isCalibrating = isCalibrating,
                    sleepPerformance = sleepPerformance,
                    sleepNeedSeconds = sleepNeedSec,
                    hoursVsNeeded = hoursVsNeeded,
                    sleepConsistency = sleepConsistency,
                    sleepEfficiency = sleepEfficiency,
                    strain = strainResult.strain,
                    zoneMinutes = strainResult.zoneMinutes,
                    strengthMinutes = strengthMinutes,
                    workoutStrain = strainResult.perWorkout,
                    stress = stressPoints,
                ),
            )
        }
        return result
    }

    /**
     * Média e desvio-padrão das amostras recentes, com shrinkage em direção a um prior
     * populacional com peso de 4 noites enquanto há poucos dados.
     */
    fun baseline(values: List<Double>, prior: Baseline?): Baseline? {
        val n = values.size.toDouble()
        if (n <= 0.0 && prior == null) return null

        val k = 4.0
        val sampleMean = if (n > 0.0) values.sum() / n else 0.0
        val sampleVar = if (n > 1.0) values.sumOf { (it - sampleMean).pow(2) } / (n - 1.0) else 0.0

        if (prior == null) {
            if (values.size < 3) return null
            return Baseline(
                mean = sampleMean,
                sd = maxOf(sqrt(sampleVar), 0.1),
                samples = values.size,
            )
        }

        val mean = (n * sampleMean + k * prior.mean) / (n + k)
        val effectiveNMinus1 = maxOf(n - 1.0, 0.0)
        val variance = (effectiveNMinus1 * sampleVar + k * prior.sd * prior.sd) / (effectiveNMinus1 + k)
        return Baseline(
            mean = mean,
            sd = maxOf(sqrt(variance), prior.sd * 0.35),
            samples = values.size,
        )
    }

    fun recovery(
        raw: RawDay,
        hrvBase: Baseline?,
        rhrBase: Baseline?,
        respBase: Baseline?,
        sleepPerformance: Double?,
    ): Double? {
        val hrv = raw.hrvSdnnMs?.takeIf { it > 0 } ?: return null
        if (hrvBase == null) return null

        var composite = 0.55 * hrvBase.z(ln(hrv)).coerceIn(-3.0, 3.0)
        var weight = 0.55

        raw.restingHr?.let { rhr ->
            if (rhrBase != null) {
                composite += 0.25 * (-rhrBase.z(rhr)).coerceIn(-3.0, 3.0)
                weight += 0.25
            }
        }
        raw.respiratoryRate?.let { resp ->
            if (respBase != null) {
                composite += 0.05 * (-abs(respBase.z(resp))).coerceIn(-3.0, 0.0)
                weight += 0.05
            }
        }
        sleepPerformance?.let { sp ->
            composite += 0.15 * ((sp / 100.0 - 0.85) / 0.12).coerceIn(-3.0, 2.0)
            weight += 0.15
        }

        composite /= weight
        return (100.0 / (1.0 + exp(-(1.25 * composite + 0.35)))).coerceIn(1.0, 99.0)
    }

    data class StrainResult(
        val strain: Double,
        val zoneMinutes: List<Double>,
        val perWorkout: Map<UUID, Double>,
    )

    /** Banister TRIMP (1991) acumulado por minuto e mapeado em escala logarítmica 0–21. */
    fun strain(
        heartRate: List<HeartRatePoint>,
        restingHr: Double,
        profile: UserProfile,
        workouts: List<WorkoutSummary>,
    ): StrainResult {
        val minutes = fillGaps(heartRate)
        val maxHr = profile.maxHeartRate
        val denom = maxOf(maxHr - restingHr, 1.0)
        val (a, b) = if (profile.sex == Sex.FEMALE) 0.86 to 1.67 else 0.64 to 1.92

        var trimp = 0.0
        val zones = DoubleArray(6)
        val perWorkoutTrimp = mutableMapOf<UUID, Double>()

        for (p in minutes) {
            val zone = zoneIndex(bpm = p.bpm, maxHr = maxHr)
            zones[zone] += 1.0

            val hrr = ((p.bpm - restingHr) / denom).coerceIn(0.0, 1.0)
            if (hrr < 0.25) continue

            val load = hrr * a * exp(b * hrr)
            trimp += load

            val workout = workouts.firstOrNull { !p.timestamp.isBefore(it.start) && !p.timestamp.isAfter(it.end) }
            if (workout != null) {
                perWorkoutTrimp[workout.id] = (perWorkoutTrimp[workout.id] ?: 0.0) + load
            }
        }

        return StrainResult(
            strain = strainScale(trimp),
            zoneMinutes = zones.toList(),
            perWorkout = perWorkoutTrimp.mapValues { strainScale(it.value) },
        )
    }

    fun strainScale(trimp: Double): Double = 21.0 * (1.0 - exp(-trimp / 125.0))

    fun zoneIndex(bpm: Double, maxHr: Double): Int {
        val pct = bpm / maxHr
        return when {
            pct < 0.5 -> 0
            pct < 0.6 -> 1
            pct < 0.7 -> 2
            pct < 0.8 -> 3
            pct < 0.9 -> 4
            else -> 5
        }
    }

    /** Interpola linearmente lacunas de até 10 minutos entre amostras de frequência cardíaca. */
    fun fillGaps(points: List<HeartRatePoint>): List<HeartRatePoint> {
        if (points.size <= 1) return points
        val out = mutableListOf<HeartRatePoint>()
        for (i in 0 until points.size - 1) {
            val p = points[i]
            val next = points[i + 1]
            out.add(p)
            val gap = (Duration.between(p.timestamp, next.timestamp).seconds / 60).toInt()
            if (gap in 2..10) {
                for (m in 1 until gap) {
                    val t = m.toDouble() / gap.toDouble()
                    out.add(
                        HeartRatePoint(
                            timestamp = p.timestamp.plusSeconds(m * 60L),
                            bpm = p.bpm + (next.bpm - p.bpm) * t,
                        ),
                    )
                }
            }
        }
        out.add(points.last())
        return out
    }

    fun strainTarget(recovery: Double?): ClosedFloatingPointRange<Double> {
        if (recovery == null) return 10.0..14.0
        return when (RecoveryZone.from(recovery)) {
            RecoveryZone.GREEN -> 14.0..18.0
            RecoveryZone.YELLOW -> 10.0..14.0
            RecoveryZone.RED -> 4.0..10.0
        }
    }

    fun sleepNeed(
        profile: UserProfile,
        previousStrain: Double?,
        recent: List<DayScores>,
    ): Double {
        var hours = profile.sleepGoalHours
        if (previousStrain != null && previousStrain > 10.0) {
            hours += (previousStrain - 10.0) * 0.06
        }
        val debt = recent.mapNotNull { d ->
            val slept = d.raw.sleep?.asleepSeconds ?: return@mapNotNull null
            maxOf(0.0, profile.sleepGoalHours * 3600.0 - slept) / 3600.0
        }.sum()
        hours += minOf(debt * 0.25, 1.5)
        return hours * 3600.0
    }

    fun consistency(
        sleep: SleepSession,
        previous: List<SleepSession>,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Double? {
        if (previous.isEmpty()) return null

        fun bedMinute(instant: Instant): Double {
            val lt = LocalTime.ofInstant(instant, zoneId)
            var m = lt.hour * 60.0 + lt.minute
            if (m < 12.0 * 60.0) m += 24.0 * 60.0
            return m
        }

        fun wakeMinute(instant: Instant): Double {
            val lt = LocalTime.ofInstant(instant, zoneId)
            return lt.hour * 60.0 + lt.minute
        }

        val bedDev = previous.sumOf { abs(bedMinute(it.start) - bedMinute(sleep.start)) } / previous.size
        val wakeDev = previous.sumOf { abs(wakeMinute(it.end) - wakeMinute(sleep.end)) } / previous.size
        return (1.0 - (bedDev + wakeDev) / 2.0 / 120.0).coerceIn(0.0, 1.0)
    }

    fun stress(
        heartRate: List<HeartRatePoint>,
        restingHr: Double,
        maxHr: Double,
        sleep: SleepSession?,
        workouts: List<WorkoutSummary>,
    ): List<StressPoint> {
        if (heartRate.isEmpty()) return emptyList()
        val span = maxOf(0.35 * (maxHr - restingHr), 1.0)
        val buckets = mutableMapOf<Long, MutableList<Double>>()

        for (p in heartRate) {
            val inSleep = sleep != null && !p.timestamp.isBefore(sleep.start) && !p.timestamp.isAfter(sleep.end)
            val inWorkout = workouts.any { !p.timestamp.isBefore(it.start) && !p.timestamp.isAfter(it.end) }

            val level = when {
                inSleep -> (0.6 * (p.bpm - restingHr) / span).coerceIn(0.0, 1.0)
                inWorkout -> continue
                else -> 3.0 * ((p.bpm - restingHr - 5.0) / span).coerceIn(0.0, 1.0)
            }

            val bucketEpoch = floor(p.timestamp.epochSecond / 900.0).toLong() * 900L
            buckets.getOrPut(bucketEpoch) { mutableListOf() }.add(level)
        }

        return buckets.entries
            .sortedBy { it.key }
            .map { (epoch, values) ->
                StressPoint(timestamp = Instant.ofEpochSecond(epoch), level = values.average())
            }
    }

    fun bodyAge(days: List<DayScores>, profile: UserProfile): BodyAgeResult? {
        val recent = days.takeLast(30)
        if (recent.size < 7) return null

        val age = profile.age.toDouble()
        val factors = mutableListOf<BodyAgeFactor>()

        recent.mapNotNull { it.raw.vo2Max }.lastOrNull()?.let { vo2 ->
            val norm = (if (profile.sex == Sex.FEMALE) 43.0 else 50.0) - 0.32 * maxOf(age - 20.0, 0.0)
            factors.add(
                BodyAgeFactor(
                    name = "VO₂ Max",
                    value = String.format(Locale.US, "%.1f", vo2),
                    years = (-(vo2 - norm) * 0.45).coerceIn(-6.0, 6.0),
                ),
            )
        }

        val rhrs = recent.mapNotNull { it.raw.restingHr }
        if (rhrs.isNotEmpty()) {
            val rhr = rhrs.average()
            factors.add(
                BodyAgeFactor(
                    name = "Resting Heart Rate",
                    value = "${rhr.roundToInt()} bpm",
                    years = ((rhr - 62.0) * 0.15).coerceIn(-3.0, 4.0),
                ),
            )
        }

        val hrvs = recent.mapNotNull { it.raw.hrvSdnnMs }
        if (hrvs.isNotEmpty()) {
            val hrv = hrvs.average()
            val norm = maxOf(55.0 - 0.6 * (age - 20.0), 20.0)
            factors.add(
                BodyAgeFactor(
                    name = "Heart Rate Variability",
                    value = "${hrv.roundToInt()} ms",
                    years = (-(hrv - norm) * 0.06).coerceIn(-3.0, 3.0),
                ),
            )
        }

        val sleeps = recent.mapNotNull { it.raw.sleep?.asleepSeconds }.map { it / 3600.0 }
        if (sleeps.isNotEmpty()) {
            val avg = sleeps.average()
            factors.add(
                BodyAgeFactor(
                    name = "Sleep Duration",
                    value = String.format(Locale.US, "%.1f h", avg),
                    years = if (avg < 7.0) (7.0 - avg) * 1.2 else -0.5,
                ),
            )
        }

        val consistencies = recent.mapNotNull { it.sleepConsistency }
        if (consistencies.isNotEmpty()) {
            val c = consistencies.average()
            factors.add(
                BodyAgeFactor(
                    name = "Sleep Consistency",
                    value = "${(c * 100.0).toInt()} %",
                    years = (0.8 - c) * 4.0,
                ),
            )
        }

        val avgSteps = recent.map { it.raw.steps }.average()
        factors.add(
            BodyAgeFactor(
                name = "Daily Steps",
                value = avgSteps.roundToInt().toString(),
                years = (-(avgSteps - 7000.0) / 1000.0 * 0.25).coerceIn(-1.5, 2.0),
            ),
        )

        val zone2 = recent.sumOf { it.zoneMinutes[2] + it.zoneMinutes[3] } / recent.size * 7.0
        factors.add(
            BodyAgeFactor(
                name = "Zone 2–3 per week",
                value = "${zone2.toInt()} min",
                years = (-(zone2 - 150.0) / 60.0 * 0.4).coerceIn(-2.0, 2.0),
            ),
        )

        val delta = factors.sumOf { it.years }.coerceIn(-12.0, 12.0)
        return BodyAgeResult(
            chronological = age,
            bodyAge = age + delta,
            factors = factors.sortedBy { it.years },
        )
    }
}
