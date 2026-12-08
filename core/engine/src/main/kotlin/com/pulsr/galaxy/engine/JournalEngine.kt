package com.pulsr.galaxy.engine

import java.time.LocalDate

data class JournalEntry(
    val date: LocalDate,
    val behaviors: Map<String, Boolean>, // ex: "cafe_tarde" -> true, "alcool" -> false
)

data class BehaviorImpact(
    val behavior: String,
    val yesCount: Int,
    val noCount: Int,
    val meanRecoveryYes: Double,
    val meanRecoveryNo: Double,
    /** Variação percentual relativa na recuperação do dia seguinte (ex: -12.5 = -12,5%). */
    val percentChange: Double,
)

/**
 * Calcula o impacto de cada hábito registrado no Journal sobre a recuperação do dia seguinte,
 * exigindo ao menos 3 ocorrências de "sim" e 3 de "não" (conforme `docs/ALGORITHMS.md`).
 */
object JournalEngine {
    const val MIN_SAMPLES_PER_GROUP = 3

    fun computeImpacts(
        entries: List<JournalEntry>,
        scores: List<DayScores>,
    ): List<BehaviorImpact> {
        val recoveryByDate = scores.mapNotNull { s ->
            s.recovery?.let { s.date to it }
        }.toMap()

        val allBehaviors = entries.flatMap { it.behaviors.keys }.toSet()

        return allBehaviors.mapNotNull { behavior ->
            val yesNextDay = mutableListOf<Double>()
            val noNextDay = mutableListOf<Double>()

            for (entry in entries) {
                val occurred = entry.behaviors[behavior] ?: continue
                val nextDayRecovery = recoveryByDate[entry.date.plusDays(1)] ?: continue
                if (occurred) yesNextDay.add(nextDayRecovery) else noNextDay.add(nextDayRecovery)
            }

            if (yesNextDay.size < MIN_SAMPLES_PER_GROUP || noNextDay.size < MIN_SAMPLES_PER_GROUP) {
                return@mapNotNull null
            }

            val meanYes = yesNextDay.average()
            val meanNo = noNextDay.average()
            val pctChange = if (meanNo > 0.0) ((meanYes - meanNo) / meanNo) * 100.0 else 0.0

            BehaviorImpact(
                behavior = behavior,
                yesCount = yesNextDay.size,
                noCount = noNextDay.size,
                meanRecoveryYes = meanYes,
                meanRecoveryNo = meanNo,
                percentChange = pctChange,
            )
        }.sortedByDescending { kotlin.math.abs(it.percentChange) }
    }
}
