package com.example.cameravitals.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val ChartBg = Color(0xFFF8FAFC)
private val ChartBorder = Color(0xFFE5E7EB)
private val GridLine = Color(0x3364748B)
val HrRose = Color(0xFFE11D48)
val RrEmerald = Color(0xFF059669)
val ThermalAmber = Color(0xFFD97706)
val FaceCyan = Color(0xFF0284C7)

@Composable
fun VitalsWaveformCanvas(
    hrWave: FloatArray,
    rrWave: FloatArray,
    thermalWave: FloatArray = FloatArray(0),
    modifier: Modifier = Modifier,
    height: Dp = 128.dp,
    darkTranslucent: Boolean = false
) {
    val bgColor = if (darkTranslucent) Color(0x5C100D0B) else ChartBg
    val borderColor = if (darkTranslucent) Color(0x28FFFFFF) else ChartBorder
    val gridColor = if (darkTranslucent) Color(0x28FFFFFF) else GridLine
    val cornerRadius = if (darkTranslucent) 12.dp else 18.dp
    val hrColor = if (darkTranslucent) Color(0xFFFDA4AF) else HrRose
    val rrColor = if (darkTranslucent) Color(0xFF6EE7B7) else RrEmerald
    val thColor = if (darkTranslucent) Color(0xFFFCD34D) else ThermalAmber

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(cornerRadius))
    ) {
        val w = size.width
        val h = size.height
        drawLine(gridColor, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 1f)

        fun drawSignal(arr: FloatArray, color: Color, yCenter: Float, ampScale: Float) {
            if (arr.size < 2) return
            val path = Path()
            val denom = (arr.size - 1).toFloat()
            for (i in arr.indices) {
                val x = (i / denom) * w
                val clamped = arr[i].coerceIn(-3.0f, 3.0f)
                val y = yCenter - clamped * ampScale
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 3.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        val active = buildList {
            if (hrWave.size > 1) add(hrWave to hrColor)
            if (rrWave.size > 1) add(rrWave to rrColor)
            if (thermalWave.size > 1) add(thermalWave to thColor)
        }

        when (active.size) {
            1 -> drawSignal(active[0].first, active[0].second, h * 0.50f, h * 0.14f)
            2 -> {
                drawSignal(active[0].first, active[0].second, h * 0.28f, h * 0.085f)
                drawSignal(active[1].first, active[1].second, h * 0.72f, h * 0.085f)
            }
            3 -> {
                drawSignal(active[0].first, active[0].second, h * 0.20f, h * 0.06f)
                drawSignal(active[1].first, active[1].second, h * 0.50f, h * 0.06f)
                drawSignal(active[2].first, active[2].second, h * 0.80f, h * 0.06f)
            }
        }
    }
}

@Composable
fun VitalsSpectrumCanvas(
    hrHz: FloatArray,
    hrPower: FloatArray,
    rrHz: FloatArray,
    rrPower: FloatArray,
    thermalHz: FloatArray = FloatArray(0),
    thermalPower: FloatArray = FloatArray(0),
    modifier: Modifier = Modifier,
    height: Dp = 96.dp
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(18.dp))
            .background(ChartBg)
            .border(1.dp, ChartBorder, RoundedCornerShape(18.dp))
    ) {
        val w = size.width
        val h = size.height
        val baseY = h - 10f
        drawLine(GridLine, Offset(0f, baseY), Offset(w, baseY), strokeWidth = 1.2f)

        fun drawCurve(hz: FloatArray, pwr: FloatArray, color: Color, minHz: Float, maxHz: Float) {
            if (hz.size < 2 || hz.size != pwr.size) return
            val path = Path()
            val span = (maxHz - minHz).coerceAtLeast(0.01f)
            for (i in hz.indices) {
                val x = ((hz[i] - minHz) / span).coerceIn(0f, 1f) * w
                val y = baseY - pwr[i].coerceIn(0f, 1f) * (h - 20f)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 3.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        drawCurve(hrHz, hrPower, HrRose, 0.667f, 3.5f)
        drawCurve(rrHz, rrPower, RrEmerald, 0.1f, 1.0f)
        drawCurve(thermalHz, thermalPower, ThermalAmber, 0.1f, 1.0f)
    }
}
