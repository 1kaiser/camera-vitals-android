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

private val ChartBg = Color(0xFF080E1A)
private val ChartBorder = Color(0xFF24344F)
private val GridLine = Color(0x2894A3B8)
val HrRose = Color(0xFFFB7185)
val RrEmerald = Color(0xFF34D399)
val FaceCyan = Color(0xFF38BDF8)

@Composable
fun VitalsWaveformCanvas(
    hrWave: FloatArray,
    rrWave: FloatArray,
    modifier: Modifier = Modifier,
    height: Dp = 118.dp
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(10.dp))
            .background(ChartBg)
            .border(1.dp, ChartBorder, RoundedCornerShape(10.dp))
    ) {
        val w = size.width
        val h = size.height
        drawLine(GridLine, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 1f)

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
                style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        if (hrWave.size > 1 && rrWave.size > 1) {
            drawSignal(hrWave, HrRose, h * 0.30f, h * 0.09f)
            drawSignal(rrWave, RrEmerald, h * 0.74f, h * 0.09f)
        } else if (hrWave.size > 1) {
            drawSignal(hrWave, HrRose, h * 0.50f, h * 0.14f)
        } else if (rrWave.size > 1) {
            drawSignal(rrWave, RrEmerald, h * 0.50f, h * 0.14f)
        }
    }
}

@Composable
fun VitalsSpectrumCanvas(
    hrHz: FloatArray,
    hrPower: FloatArray,
    rrHz: FloatArray,
    rrPower: FloatArray,
    modifier: Modifier = Modifier,
    height: Dp = 96.dp
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(10.dp))
            .background(ChartBg)
            .border(1.dp, ChartBorder, RoundedCornerShape(10.dp))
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
    }
}
