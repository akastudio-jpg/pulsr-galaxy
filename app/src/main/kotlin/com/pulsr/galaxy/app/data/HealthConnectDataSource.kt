package com.pulsr.galaxy.app.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SkinTemperatureRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.Vo2MaxRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.pulsr.galaxy.engine.HeartRatePoint
import com.pulsr.galaxy.engine.RawDay
import com.pulsr.galaxy.engine.SleepSegment
import com.pulsr.galaxy.engine.SleepSession
import com.pulsr.galaxy.engine.SleepStage
import com.pulsr.galaxy.engine.WorkoutSummary
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.reflect.KClass

/**
 * Lê métricas passivas do Health Connect no Samsung Galaxy S25 e converte para `RawDay`.
 * Nota: a HRV noturna SDNN também pode ser injetada pelo app `:wear` do Galaxy Watch 7
 * quando o Samsung Health não exportar HRV para o Health Connect.
 */
class HealthConnectDataSource(
    private val context: Context,
) {
    val permissions: Set<String> = setOf(
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(RestingHeartRateRecord::class),
        HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
        HealthPermission.getReadPermission(RespiratoryRateRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(Vo2MaxRecord::class),
        HealthPermission.getReadPermission(OxygenSaturationRecord::class),
        HealthPermission.getReadPermission(SkinTemperatureRecord::class),
    )

    fun isAvailable(): Boolean =
        HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE

    suspend fun loadDays(
        daysCount: Int = 30,
        endDate: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        watchHrvByDate: Map<LocalDate, Double> = emptyMap(),
    ): List<RawDay> {
        val client = HealthConnectClient.getOrCreate(context)
        val startDate = endDate.minusDays((daysCount - 1).toLong())
        val rangeStart = startDate.minusDays(1).atTime(15, 0).atZone(zoneId).toInstant()
        val rangeEnd = endDate.plusDays(1).atStartOfDay(zoneId).toInstant()

        val sleepRecords = readAll(client, SleepSessionRecord::class, rangeStart, rangeEnd)
        val hrRecords = readAll(client, HeartRateRecord::class, rangeStart, rangeEnd)
        val rhrRecords = readAll(client, RestingHeartRateRecord::class, rangeStart, rangeEnd)
        val hrvRecords = readAll(client, HeartRateVariabilityRmssdRecord::class, rangeStart, rangeEnd)
        val respRecords = readAll(client, RespiratoryRateRecord::class, rangeStart, rangeEnd)
        val stepsRecords = readAll(client, StepsRecord::class, rangeStart, rangeEnd)
        val calRecords = readAll(client, ActiveCaloriesBurnedRecord::class, rangeStart, rangeEnd)
        val exerciseRecords = readAll(client, ExerciseSessionRecord::class, rangeStart, rangeEnd)
        val vo2Records = readAll(client, Vo2MaxRecord::class, rangeStart, rangeEnd)
        val spo2Records = readAll(client, OxygenSaturationRecord::class, rangeStart, rangeEnd)
        val tempRecords = readAll(client, SkinTemperatureRecord::class, rangeStart, rangeEnd)

        var latestVo2: Double? = null

        return (0 until daysCount).map { offset ->
            val day = startDate.plusDays(offset.toLong())
            val dayStart = day.atStartOfDay(zoneId).toInstant()
            val dayEnd = day.plusDays(1).atStartOfDay(zoneId).toInstant()
            // Regra do Pulsr: uma noite pertence ao dia em que você acorda (início entre 15:00 D-1 e 15:00 D)
            val nightWindowStart = day.minusDays(1).atTime(15, 0).atZone(zoneId).toInstant()
            val nightWindowEnd = day.atTime(15, 0).atZone(zoneId).toInstant()

            val sleep = pickBestSleep(
                sleepRecords.filter { !it.startTime.isBefore(nightWindowStart) && it.startTime.isBefore(nightWindowEnd) },
            )

            val dayHr = hrRecords
                .flatMap { it.samples }
                .filter { !it.time.isBefore(dayStart) && it.time.isBefore(dayEnd) }
                .sortedBy { it.time }
                .map { HeartRatePoint(it.time, it.beatsPerMinute.toDouble()) }

            val nightHrFallback = if (sleep != null) {
                hrRecords.flatMap { it.samples }
                    .filter { !it.time.isBefore(sleep.start) && !it.time.isAfter(sleep.end) }
                    .map { it.beatsPerMinute.toDouble() }
                    .sorted()
                    .take(15)
                    .takeIf { it.isNotEmpty() }
                    ?.average()
            } else {
                null
            }

            val rhr = rhrRecords
                .filter { !it.time.isBefore(dayStart) && it.time.isBefore(dayEnd) }
                .map { it.beatsPerMinute.toDouble() }
                .averageOrNull()
                ?: nightHrFallback

            val hcHrv = hrvRecords
                .filter { !it.time.isBefore(nightWindowStart) && it.time.isBefore(nightWindowEnd) }
                .map { it.heartRateVariabilityMillis }
                .averageOrNull()

            val resp = respRecords
                .filter { !it.time.isBefore(nightWindowStart) && it.time.isBefore(nightWindowEnd) }
                .map { it.rate }
                .averageOrNull()

            val spo2 = spo2Records
                .filter { !it.time.isBefore(nightWindowStart) && it.time.isBefore(nightWindowEnd) }
                .map { it.percentage.value / 100.0 }
                .averageOrNull()

            val skinTemp = tempRecords
                .filter { !it.startTime.isBefore(nightWindowStart) && it.startTime.isBefore(nightWindowEnd) }
                .mapNotNull { it.baseline?.inCelsius }
                .averageOrNull()

            val daySteps = stepsRecords
                .filter { !it.startTime.isBefore(dayStart) && it.startTime.isBefore(dayEnd) }
                .sumOf { it.count.toDouble() }

            val dayKcal = calRecords
                .filter { !it.startTime.isBefore(dayStart) && it.startTime.isBefore(dayEnd) }
                .sumOf { it.energy.inKilocalories }

            val workouts = exerciseRecords
                .filter { !it.startTime.isBefore(dayStart) && it.startTime.isBefore(dayEnd) }
                .map { ex ->
                    WorkoutSummary(
                        name = ex.title ?: "Treino",
                        start = ex.startTime,
                        end = ex.endTime,
                        isStrength = ex.exerciseType == ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING ||
                            ex.exerciseType == ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING,
                    )
                }

            vo2Records
                .filter { !it.time.isBefore(dayStart) && it.time.isBefore(dayEnd) }
                .maxByOrNull { it.time }
                ?.let { latestVo2 = it.vo2MillilitersPerMinuteKilogram }

            RawDay(
                date = day,
                sleep = sleep,
                hrvSdnnMs = watchHrvByDate[day] ?: hcHrv,
                restingHr = rhr,
                respiratoryRate = resp,
                skinTemperatureCelsius = skinTemp,
                spo2 = spo2,
                heartRate = dayHr,
                steps = daySteps,
                activeEnergyKcal = dayKcal,
                workouts = workouts,
                vo2Max = latestVo2,
            )
        }
    }

    private fun pickBestSleep(records: List<SleepSessionRecord>): SleepSession? {
        val sessions = records.mapNotNull { rec ->
            val segments = rec.stages.map { stage ->
                SleepSegment(
                    stage = mapStage(stage.stage),
                    start = stage.startTime,
                    end = stage.endTime,
                )
            }.ifEmpty {
                listOf(SleepSegment(SleepStage.ASLEEP, rec.startTime, rec.endTime))
            }
            SleepSession(segments).takeIf { it.asleepSeconds >= 2.0 * 3600.0 }
        }
        return sessions.maxWithOrNull(compareBy<SleepSession> { it.hasStages }.thenBy { it.asleepSeconds })
    }

    private fun mapStage(stage: Int): SleepStage = when (stage) {
        SleepSessionRecord.STAGE_TYPE_AWAKE,
        SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED,
        SleepSessionRecord.STAGE_TYPE_OUT_OF_BED,
        -> SleepStage.AWAKE
        SleepSessionRecord.STAGE_TYPE_REM -> SleepStage.REM
        SleepSessionRecord.STAGE_TYPE_DEEP -> SleepStage.DEEP
        SleepSessionRecord.STAGE_TYPE_LIGHT -> SleepStage.CORE
        else -> SleepStage.ASLEEP
    }

    private suspend fun <T : androidx.health.connect.client.records.Record> readAll(
        client: HealthConnectClient,
        recordType: KClass<T>,
        start: Instant,
        end: Instant,
    ): List<T> {
        val out = mutableListOf<T>()
        var pageToken: String? = null
        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = recordType,
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                    pageToken = pageToken,
                ),
            )
            out.addAll(response.records)
            pageToken = response.pageToken
        } while (pageToken != null)
        return out
    }

    private fun List<Double>.averageOrNull(): Double? = if (isEmpty()) null else average()
}
