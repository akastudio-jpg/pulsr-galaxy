package com.pulsr.galaxy.engine

import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Explicações em linguagem natural geradas a partir dos scores para o S25 e Galaxy Watch 7.
 */
object Insights {
    fun hrvBaselineValue(day: DayScores): Double? = day.hrvBaseline?.let { exp(it.mean) }

    fun hrvChange(day: DayScores): Double? {
        val hrv = day.raw.hrvSdnnMs ?: return null
        val base = hrvBaselineValue(day) ?: return null
        return (hrv - base) / base
    }

    fun headline(day: DayScores): Pair<String, String> {
        val recovery = day.recovery ?: return (
            "Aguardando a noite" to
                "Durma com o Galaxy Watch 7. O Recovery aparece assim que houver HRV noturna."
            )

        val target = ScoreEngine.strainTarget(recovery)
        val targetText = "${target.start.toInt()}–${target.endInclusive.toInt()}"
        val hrvText = hrvChange(day)?.let { change ->
            val pct = abs(change * 100.0).roundToInt()
            if (change >= 0) "Sua HRV está $pct% acima da linha de base. "
            else "Sua HRV está $pct% abaixo da linha de base. "
        } ?: ""

        val calibrating = if (day.isCalibrating) {
            " O Pulsr ainda está aprendendo sua linha de base na primeira semana."
        } else {
            ""
        }

        return when (RecoveryZone.from(recovery)) {
            RecoveryZone.GREEN -> "Pronto para performar" to
                "${hrvText}Seu corpo suporta carga alta hoje — mire em um Strain de $targetText.$calibrating"
            RecoveryZone.YELLOW -> "Manutenção" to
                "${hrvText}Recuperação moderada. Um Strain entre $targetText mantém sua evolução sem sobrecarga.$calibrating"
            RecoveryZone.RED -> "Priorize recuperação" to
                "${hrvText}Seu corpo pede descanso. Mantenha o Strain em $targetText, hidrate-se e durma mais cedo.$calibrating"
        }
    }

    fun coachContext(
        days: List<DayScores>,
        bodyAge: BodyAgeResult?,
        profile: UserProfile,
    ): String {
        val today = days.lastOrNull() ?: return "Sem dados ainda."
        val parts = mutableListOf("Usuário: ${profile.age} anos, ${profile.sex.name.lowercase()}.")
        today.recovery?.let { parts.add("Recovery hoje: ${it.roundToInt()}%.") }
        val hrv = today.raw.hrvSdnnMs
        val hrvBase = hrvBaselineValue(today)
        if (hrv != null && hrvBase != null) {
            parts.add("HRV ${hrv.roundToInt()} ms (baseline ${hrvBase.roundToInt()} ms).")
        }
        today.raw.restingHr?.let { parts.add("FC de repouso ${it.roundToInt()} bpm.") }
        today.raw.sleep?.let { s ->
            parts.add(
                String.format(
                    Locale.US,
                    "Sono %.1f h (meta %.1f h), performance %d%%.",
                    s.asleepSeconds / 3600.0,
                    today.sleepNeedSeconds / 3600.0,
                    (today.sleepPerformance ?: 0.0).roundToInt(),
                ),
            )
        }
        parts.add(String.format(Locale.US, "Strain hoje: %.1f de 21.", today.strain))
        bodyAge?.let {
            parts.add(
                String.format(
                    Locale.US,
                    "Body Age estimada: %.1f anos (cronológica %d).",
                    it.bodyAge,
                    it.chronological.toInt(),
                ),
            )
        }
        return parts.joinToString(" ")
    }
}
