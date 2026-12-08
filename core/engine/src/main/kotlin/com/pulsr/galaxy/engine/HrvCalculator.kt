package com.pulsr.galaxy.engine

import kotlin.math.pow
import kotlin.math.sqrt

data class HrvMetrics(
    val sdnnMs: Double,
    val rmssdMs: Double,
    val validIntervals: Int,
)

/**
 * Calcula métricas de HRV (SDNN e RMSSD) a partir de intervalos IBI (Inter-Beat Interval) em milissegundos
 * obtidos pelo Samsung Health Sensor SDK no Galaxy Watch 7.
 */
object HrvCalculator {
    private const val MIN_VALID_IBI_MS = 300.0  // 200 bpm
    private const val MAX_VALID_IBI_MS = 2000.0 // 30 bpm

    /**
     * Filtra IBIs fisiologicamente implausíveis e calcula SDNN e RMSSD.
     * Retorna `null` se houver menos de 2 intervalos válidos.
     */
    fun computeFromIbi(ibiMs: List<Double>): HrvMetrics? {
        val valid = ibiMs.filter { it in MIN_VALID_IBI_MS..MAX_VALID_IBI_MS }
        if (valid.size < 2) return null

        val mean = valid.average()
        val variance = valid.sumOf { (it - mean).pow(2) } / (valid.size - 1)
        val sdnn = sqrt(variance)

        val sqDiffSum = valid.zipWithNext { a, b -> (b - a).pow(2) }.sum()
        val rmssd = sqrt(sqDiffSum / (valid.size - 1))

        return HrvMetrics(
            sdnnMs = sdnn,
            rmssdMs = rmssd,
            validIntervals = valid.size,
        )
    }
}
