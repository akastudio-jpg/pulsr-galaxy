package com.pulsr.galaxy.wear

import android.content.Context
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.pulsr.galaxy.engine.HrvCalculator
import com.pulsr.galaxy.engine.HrvMetrics
import java.time.LocalDate

/**
 * Coleta intervalos IBI (em ms) vindos do Samsung Health Sensor SDK no Galaxy Watch 7,
 * calcula SDNN/RMSSD via `HrvCalculator` e envia o resumo noturno ao Galaxy S25
 * pela Wearable Data Layer API.
 *
 * Para usar com o SDK real da Samsung:
 * 1. Baixar o Samsung Health Sensor SDK (.aar) e colocar em `wear/libs/`.
 * 2. Ativar Developer Mode no Health Sensor Service do Galaxy Watch 7.
 * 3. Encaminhar os valores de `ValueKey.HeartRateSet.IBI_LIST` para `recordIbiBatch(...)`.
 */
class IbiNightCollector(
    private val context: Context,
) {
    private val ibiBufferMs = mutableListOf<Double>()

    fun recordIbiBatch(intervalsMs: List<Int>) {
        intervalsMs.forEach { ibiBufferMs.add(it.toDouble()) }
    }

    fun computeNightHrv(): HrvMetrics? = HrvCalculator.computeFromIbi(ibiBufferMs)

    fun syncNightSummaryToPhone(date: LocalDate = LocalDate.now()): Boolean {
        val metrics = computeNightHrv() ?: return false
        val request = PutDataMapRequest.create("/pulsr/hrv/$date").apply {
            dataMap.putString("date", date.toString())
            dataMap.putDouble("sdnnMs", metrics.sdnnMs)
            dataMap.putDouble("rmssdMs", metrics.rmssdMs)
            dataMap.putInt("validIntervals", metrics.validIntervals)
            dataMap.putLong("updatedAt", System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()

        Wearable.getDataClient(context).putDataItem(request)
        ibiBufferMs.clear()
        return true
    }
}
