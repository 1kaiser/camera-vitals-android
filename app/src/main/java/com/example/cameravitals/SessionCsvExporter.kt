package com.example.cameravitals

import android.content.Context
import com.example.cameravitals.core.DualVitalsSnapshot
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TracePoint(
    val elapsedMs: Long,
    val hrBpm: Double?,
    val hrSqi: Double?,
    val rrBrMin: Double?,
    val rrSqi: Double?,
    val thermalRrBrMin: Double? = null,
    val thermalSqi: Double? = null
)

object SessionCsvExporter {
    fun export(context: Context, snapshot: DualVitalsSnapshot, trace: List<TracePoint>): File {
        val dir = context.getExternalFilesDir("exports") ?: File(context.filesDir, "exports")
        if (!dir.exists()) dir.mkdirs()

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(dir, "camera_vitals_${snapshot.mode.id}_$stamp.csv")
        val sb = StringBuilder()
        sb.appendLine("# Camera Vitals Export (General Wellness & Research Only)")
        sb.appendLine(
            "# mode=${snapshot.mode.id},elapsedSec=${snapshot.elapsedSec}," +
                "hr_bpm=${snapshot.heartRate?.bpm ?: ""},hr_sqi=${snapshot.heartRate?.confidenceSqi ?: ""}," +
                "rr_br_min=${snapshot.respRate?.breathsPerMin ?: ""},rr_sqi=${snapshot.respRate?.confidenceSqi ?: ""}," +
                "thermal_rr_br_min=${snapshot.thermalRespRate?.breathsPerMin ?: ""}," +
                "thermal_sqi=${snapshot.thermalRespRate?.confidenceSqi ?: ""}"
        )
        sb.appendLine("elapsed_ms,hr_bpm,hr_sqi,rr_br_min,rr_sqi,thermal_rr_br_min,thermal_sqi")
        for (p in trace) {
            sb.appendLine(
                "${p.elapsedMs},${p.hrBpm ?: ""},${p.hrSqi ?: ""},${p.rrBrMin ?: ""},${p.rrSqi ?: ""}," +
                    "${p.thermalRrBrMin ?: ""},${p.thermalSqi ?: ""}"
            )
        }
        outFile.writeText(sb.toString())
        return outFile
    }
}
