package com.pulsr.galaxy.engine

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.sin
import kotlin.random.Random

/**
 * Gera 30 dias de dados sintéticos realistas para testar o motor de cálculo,
 * tendências, Body Age e a interface no Samsung S25 antes de parear os sensores.
 */
object DemoDataSource {
    fun generateDays(
        daysCount: Int = 30,
        endDate: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        seed: Int = 42,
    ): List<RawDay> {
        val rng = Random(seed)
        val startDate = endDate.minusDays((daysCount - 1).toLong())

        return (0 until daysCount).map { idx ->
            val date = startDate.plusDays(idx.toLong())
            val wave = sin(idx * 0.45)

            val bedHour = if (idx % 7 in listOf(5, 6)) 23 else 22
            val bedMin = 30 + rng.nextInt(-15, 20)
            val sleepStart = date.minusDays(1)
                .atTime(bedHour, bedMin.coerceIn(0, 59))
                .atZone(zoneId)
                .toInstant()

            val totalSleepMin = (445 + (wave * 35).toInt() + rng.nextInt(-25, 25)).coerceIn(320, 540)
            val awakeMin = rng.nextInt(12, 28)
            val deepMin = (totalSleepMin * 0.20).toInt()
            val remMin = (totalSleepMin * 0.22).toInt()
            val lightMin = (totalSleepMin - awakeMin - deepMin - remMin).coerceAtLeast(60)

            var cursor = sleepStart
            val segments = buildList {
                add(SleepSegment(SleepStage.CORE, cursor, cursor.plusSeconds(lightMin * 30L)))
                cursor = cursor.plusSeconds(lightMin * 30L)
                add(SleepSegment(SleepStage.DEEP, cursor, cursor.plusSeconds(deepMin * 60L)))
                cursor = cursor.plusSeconds(deepMin * 60L)
                add(SleepSegment(SleepStage.AWAKE, cursor, cursor.plusSeconds(awakeMin * 60L)))
                cursor = cursor.plusSeconds(awakeMin * 60L)
                add(SleepSegment(SleepStage.REM, cursor, cursor.plusSeconds(remMin * 60L)))
                cursor = cursor.plusSeconds(remMin * 60L)
                add(SleepSegment(SleepStage.CORE, cursor, cursor.plusSeconds(lightMin * 30L)))
            }

            val dayStart = date.atTime(7, 0).atZone(zoneId).toInstant()
            val hasWorkout = idx % 2 == 0
            val workoutStart = dayStart.plusSeconds(11 * 3600L)
            val workoutEnd = workoutStart.plusSeconds(45 * 60L)
            val workouts = if (hasWorkout) {
                listOf(
                    WorkoutSummary(
                        name = if (idx % 4 == 0) "Corrida" else "Musculação",
                        start = workoutStart,
                        end = workoutEnd,
                        isStrength = idx % 4 != 0,
                        energyKcal = 380.0 + rng.nextInt(0, 140),
                    ),
                )
            } else {
                emptyList()
            }

            // Amostras de FC a cada 5 min durante o dia (07:00 às 22:00)
            val hrPoints = (0..180).map { step ->
                val ts = dayStart.plusSeconds(step * 300L)
                val inWorkout = hasWorkout && !ts.isBefore(workoutStart) && !ts.isAfter(workoutEnd)
                val baseHr = when {
                    inWorkout -> if (idx % 4 == 0) 156.0 else 132.0
                    step in 40..90 -> 78.0
                    else -> 68.0
                }
                HeartRatePoint(ts, baseHr + rng.nextDouble(-5.0, 6.0))
            }

            RawDay(
                date = date,
                sleep = SleepSession(segments),
                hrvSdnnMs = (52.0 + wave * 12.0 + rng.nextDouble(-4.0, 4.0)).coerceIn(25.0, 95.0),
                restingHr = (57.0 - wave * 3.0 + rng.nextDouble(-2.0, 2.0)).coerceIn(45.0, 75.0),
                respiratoryRate = (14.8 + rng.nextDouble(-0.6, 0.7)),
                skinTemperatureCelsius = 33.4 + rng.nextDouble(-0.4, 0.4),
                spo2 = 0.97 + rng.nextDouble(-0.015, 0.015),
                heartRate = hrPoints,
                steps = 7500.0 + (if (hasWorkout) 3500.0 else 0.0) + rng.nextInt(-800, 1200),
                activeEnergyKcal = if (hasWorkout) 620.0 else 310.0,
                workouts = workouts,
                vo2Max = 47.5 + (idx * 0.03),
            )
        }
    }
}
