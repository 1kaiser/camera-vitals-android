package com.example.cameravitals.thermal

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.cameravitals.camera.NormalizedRect
import com.example.cameravitals.camera.UprightFrameMapper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class ThermalFrameData(
    val previewBitmap: Bitmap?,
    val rawU16: ShortArray,
    val tempGridC: FloatArray,
    val width: Int,
    val height: Int,
    val minTempC: Float,
    val centerTempC: Float,
    val maxTempC: Float,
    val calibrationMode: String,
    val timestampMs: Long
)

data class ThermalUiSnapshot(
    val isConnected: Boolean = false,
    val isStreaming: Boolean = false,
    val deviceName: String = "",
    val statusText: String = "No USB thermal camera",
    val previewBitmap: Bitmap? = null,
    val minTempC: Float = 0f,
    val centerTempC: Float = 0f,
    val maxTempC: Float = 0f,
    val calibrationMode: String = "none"
)

data class ThermalRoiSamples(
    val roiMeanTempC: Double,
    val refMeanTempC: Double
)

object ThermalTempSampler {
    /**
     * Samples the upright display-normalized nostril [roi] and a peripheral reference ring
     * from an unrotated [tempGridC] (`srcW x srcH`) transformed via [rotationDeg] and [mirrorH].
     */
    fun sampleRoiAndReference(
        tempGridC: FloatArray,
        srcW: Int,
        srcH: Int,
        rotationDeg: Int,
        mirrorH: Boolean,
        roi: NormalizedRect
    ): ThermalRoiSamples {
        if (tempGridC.size < srcW * srcH || srcW <= 0 || srcH <= 0) {
            return ThermalRoiSamples(0.0, Double.NaN)
        }

        var roiSum = 0.0
        var roiCnt = 0
        val steps = 16
        for (gy in 0 until steps) {
            val vNorm = (roi.y + roi.h * (gy + 0.5f) / steps).coerceIn(0f, 1f)
            for (gx in 0 until steps) {
                val uNorm = (roi.x + roi.w * (gx + 0.5f) / steps).coerceIn(0f, 1f)
                val (rx, ry) = UprightFrameMapper.uprightToRawNorm(uNorm, vNorm, rotationDeg, mirrorH)
                val sx = (rx * (srcW - 1)).toInt().coerceIn(0, srcW - 1)
                val sy = (ry * (srcH - 1)).toInt().coerceIn(0, srcH - 1)
                val t = tempGridC[sy * srcW + sx].toDouble()
                if (t.isFinite()) {
                    roiSum += t
                    roiCnt++
                }
            }
        }

        // Sparse peripheral reference sample outside the nostril ROI to cancel microbolometer FPA drift
        var refSum = 0.0
        var refCnt = 0
        val refGrid = 12
        for (gy in 0 until refGrid) {
            val vNorm = (gy + 0.5f) / refGrid
            for (gx in 0 until refGrid) {
                val uNorm = (gx + 0.5f) / refGrid
                val insideRoi = uNorm in roi.x..(roi.x + roi.w) && vNorm in roi.y..(roi.y + roi.h)
                if (insideRoi) continue
                val (rx, ry) = UprightFrameMapper.uprightToRawNorm(uNorm, vNorm, rotationDeg, mirrorH)
                val sx = (rx * (srcW - 1)).toInt().coerceIn(0, srcW - 1)
                val sy = (ry * (srcH - 1)).toInt().coerceIn(0, srcH - 1)
                val t = tempGridC[sy * srcW + sx].toDouble()
                if (t.isFinite()) {
                    refSum += t
                    refCnt++
                }
            }
        }

        val roiMean = if (roiCnt > 0) roiSum / roiCnt else 0.0
        val refMean = if (refCnt > 0) refSum / refCnt else Double.NaN
        return ThermalRoiSamples(roiMeanTempC = roiMean, refMeanTempC = refMean)
    }
}

/**
 * USB Host Bulk-UVC driver manager for HT-203U / InfiRay / HIKMICRO thermal cameras.
 * Produces lossless unrotated raw uint16 matrices alongside Ironbow preview Bitmaps
 * with configurable 0/90/180/270 rotation & horizontal mirroring for front/back mounting.
 */
class ThermalCameraManager(
    private val context: Context,
    private val onThermalFrame: (ThermalFrameData) -> Unit
) {
    companion object {
        private const val TAG = "ThermalCameraManager"
        private const val ACTION_USB_PERMISSION = "com.example.cameravitals.USB_PERMISSION"
    }

    private val usbManager by lazy { context.getSystemService(Context.USB_SERVICE) as UsbManager }
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _uiState = MutableStateFlow(ThermalUiSnapshot())
    val uiState: StateFlow<ThermalUiSnapshot> = _uiState.asStateFlow()

    @Volatile var rotationDeg: Int = 90
    @Volatile var mirrorHorizontal: Boolean = false

    @Volatile private var isStreaming = false
    @Volatile private var framesReceived = 0L

    private var usbConn: UsbDeviceConnection? = null
    private var bulk: BulkUvc? = null
    private var usbDevice: UsbDevice? = null
    private var modes: List<BulkUvc.FrameDesc> = emptyList()
    private var modeIdx = 0
    @Volatile private var curW = Xtherm.WIDTH
    @Volatile private var curH = Xtherm.FRAME_HEIGHT

    private val palette = Xtherm.ironPalette()
    private var frameU16 = ShortArray(256 * 520)
    private var rawPixels = IntArray(Xtherm.PIXELS)
    private var orientedPixels = IntArray(Xtherm.PIXELS)
    private var tempGridC = FloatArray(Xtherm.PIXELS)
    private var bitmap: Bitmap = Bitmap.createBitmap(Xtherm.HEIGHT, Xtherm.WIDTH, Bitmap.Config.ARGB_8888)
    private var tempTable: FloatArray? = null
    private var frameCount = 0L
    private var receiverRegistered = false

    private val watchdog = object : Runnable {
        override fun run() {
            if (isStreaming && framesReceived == 0L && modes.isNotEmpty()) {
                tryNextMode("watchdog timeout")
            }
            if (isStreaming) mainHandler.postDelayed(this, 2500)
        }
    }

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            when (intent.action) {
                ACTION_USB_PERMISSION -> {
                    val device: UsbDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                    }
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    if (granted && device != null) openAndStart(device) else updateStatus("USB permission denied")
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> scanAndConnect()
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    stopStreaming()
                    updateStatus("USB thermal detached")
                }
            }
        }
    }

    init {
        registerReceiver()
    }

    private fun updateStatus(msg: String) {
        _uiState.update { it.copy(statusText = msg) }
    }

    private fun registerReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(ACTION_USB_PERMISSION)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(usbReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(usbReceiver, filter)
        }
        receiverRegistered = true
    }

    private fun unregisterReceiver() {
        if (!receiverRegistered) return
        try { context.unregisterReceiver(usbReceiver) } catch (_: Exception) {}
        receiverRegistered = false
    }

    private fun hasVideoInterface(device: UsbDevice): Boolean {
        for (i in 0 until device.interfaceCount) {
            if (device.getInterface(i).interfaceClass == 14) return true
        }
        return false
    }

    fun startStreaming(): Boolean {
        if (isStreaming) return true
        return scanAndConnect()
    }

    fun scanAndConnect(): Boolean {
        val device = usbManager.deviceList.values.firstOrNull { hasVideoInterface(it) }
        if (device == null) {
            _uiState.update {
                it.copy(isConnected = false, isStreaming = false, statusText = "No USB thermal camera detected")
            }
            return false
        }
        if (usbManager.hasPermission(device)) {
            openAndStart(device)
            return true
        }
        updateStatus("Requesting USB permission...")
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_MUTABLE else 0
        val pi = PendingIntent.getBroadcast(
            context, 0,
            Intent(ACTION_USB_PERMISSION).setPackage(context.packageName),
            flags
        )
        usbManager.requestPermission(device, pi)
        return false
    }

    private fun openAndStart(device: UsbDevice) {
        stopStreamingInternal()
        val conn = usbManager.openDevice(device) ?: run {
            updateStatus("Failed to open USB thermal device")
            return
        }
        usbDevice = device
        usbConn = conn
        conn.rawDescriptors?.let { Log.d(TAG, UsbDesc.summarize(it)) }

        val uvc = BulkUvc(
            device, conn,
            onFrame = ::onBulkFrame,
            onReaderError = { mainHandler.post { tryNextMode("reader error") } },
            log = { Log.d(TAG, it) }
        )
        bulk = uvc
        val all = uvc.parseDescriptors()
        if (all.isEmpty()) {
            updateStatus("No UVC frame descriptors")
            return
        }

        val prio = mapOf(192 to 0, 196 to 1, 400 to 2, 392 to 3, 250 to 4, 344 to 5, 410 to 6)
        val yuy2Modes = all.filter { it.formatIndex == 1 }
        modes = (if (yuy2Modes.isNotEmpty()) yuy2Modes else all).sortedBy {
            (if (it.width == 256) 0 else 10) + (prio[it.height] ?: 9)
        }
        modeIdx = 0
        isStreaming = true
        _uiState.update {
            it.copy(
                isConnected = true,
                isStreaming = true,
                deviceName = device.productName ?: "USB Thermal"
            )
        }
        startMode("initial")
        mainHandler.removeCallbacks(watchdog)
        mainHandler.postDelayed(watchdog, 2500)
    }

    private fun tryNextMode(reason: String) {
        if (!isStreaming || modes.isEmpty()) return
        modeIdx = (modeIdx + 1) % modes.size
        startMode(reason)
    }

    private fun startMode(reason: String) {
        val uvc = bulk ?: return
        val fd = modes.getOrNull(modeIdx) ?: return
        curW = fd.width
        curH = fd.height
        framesReceived = 0
        frameCount = 0
        tempTable = null
        if (!uvc.start(fd)) {
            updateStatus("Thermal mode ${fd.width}x${fd.height} failed ($reason)")
        } else {
            updateStatus("Streaming ${fd.width}x${fd.height}...")
        }
    }

    private fun onBulkFrame(frame: ByteBuffer) {
        try {
            processFrame(frame)
        } catch (t: Throwable) {
            Log.e(TAG, "Thermal frame error: ${t.message}", t)
        }
    }

    private fun ensureBuffers(n: Int) {
        if (rawPixels.size < n) rawPixels = IntArray(n)
        if (orientedPixels.size < n) orientedPixels = IntArray(n)
        if (tempGridC.size < n) tempGridC = FloatArray(n)
    }

    private fun inRange(off: Int, lo: Int, hi: Int): Double {
        var hit = 0; var total = 0; var i = off
        val end = off + Xtherm.PIXELS
        while (i < end) {
            val v = frameU16[i].toInt() and 0xFFFF
            if (v in (lo - 256)..(hi + 256)) hit++
            total++; i += 97
        }
        return if (total == 0) 0.0 else hit.toDouble() / total
    }

    private fun processFrame(frame: ByteBuffer) {
        framesReceived++
        frameCount++

        val nU16 = frame.remaining() / 2
        if (nU16 < curW * 100) return
        if (frameU16.size < nU16) frameU16 = ShortArray(nU16)
        frame.order(ByteOrder.LITTLE_ENDIAN)
        frame.asShortBuffer().get(frameU16, 0, nU16)

        val w = curW
        val h = if (nU16 % w == 0) nU16 / w else curH

        if (w == 256) {
            var k = 1
            while (k * 196 <= h) {
                val base = (k - 1) * 196
                val meta = Xtherm.parseMeta(frameU16, w * (base + Xtherm.HEIGHT))
                if (meta != null) {
                    val cands = ArrayList<Int>(3)
                    cands.add(w * base)
                    if (w * (base + 196) + Xtherm.PIXELS <= nU16) cands.add(w * (base + 196))
                    if (base >= 196) cands.add(w * (base - 196))
                    val best = cands.maxByOrNull { inRange(it, meta.minRaw, meta.maxRaw) } ?: (w * base)
                    renderXtherm(meta, best)
                    return
                }
                k++
            }
        }

        if (h >= 2 * 190) {
            val rows = h / 2
            val bottom = w * rows
            val count = w * minOf(rows, h - rows)
            var mn = 65535; var mx = 0
            for (i in bottom until bottom + count) {
                val v = frameU16[i].toInt() and 0xFFFF
                if (v < mn) mn = v
                if (v > mx) mx = v
            }
            if (mn in 14000..50000 && mx in 14000..50000 && mx > mn + 16) {
                renderK64(bottom, mn, mx, w, minOf(rows, h - rows))
                return
            }
        }

        if (nU16 >= Xtherm.PIXELS) {
            renderHtLinear(0)
        }
    }

    private fun renderXtherm(meta: Xtherm.Meta, imageOff: Int) {
        if (tempTable == null || frameCount % 8 == 0L) tempTable = Xtherm.tempTable(meta, false)
        val table = tempTable ?: return
        val minRaw = meta.minRaw
        val span = (meta.maxRaw - minRaw).coerceAtLeast(1)
        ensureBuffers(Xtherm.PIXELS)
        for (i in 0 until Xtherm.PIXELS) {
            val v = (frameU16[imageOff + i].toInt() and 0xFFFF).coerceIn(0, Xtherm.TABLE_SIZE - 1)
            tempGridC[i] = table[v]
            val idx = ((v - minRaw) * 255 / span).coerceIn(0, 255)
            rawPixels[i] = palette[idx]
        }
        emitOrientedFrame(
            srcW = Xtherm.WIDTH,
            srcH = Xtherm.HEIGHT,
            rawData = frameU16.copyOfRange(imageOff, imageOff + Xtherm.PIXELS),
            minC = table[meta.minRaw],
            centerC = table[meta.centerRaw],
            maxC = table[meta.maxRaw],
            calMode = "xtherm_lut"
        )
    }

    private fun renderHtLinear(offset: Int) {
        val w = Xtherm.WIDTH; val rows = Xtherm.HEIGHT; val count = w * rows
        if (offset + count > frameU16.size) return
        ensureBuffers(count)
        var mn = 65535; var mx = 0
        for (i in 0 until count) {
            val v = frameU16[offset + i].toInt() and 0xFFFF
            if (v < mn) mn = v
            if (v > mx) mx = v
            tempGridC[i] = Xtherm.rawToCelsius(v)
        }
        val span = (mx - mn).coerceAtLeast(1)
        for (i in 0 until count) {
            val v = frameU16[offset + i].toInt() and 0xFFFF
            rawPixels[i] = palette[((v - mn) * 255 / span).coerceIn(0, 255)]
        }
        val center = frameU16[offset + (rows / 2) * w + w / 2].toInt() and 0xFFFF
        emitOrientedFrame(
            srcW = w,
            srcH = rows,
            rawData = frameU16.copyOfRange(offset, offset + count),
            minC = Xtherm.rawToCelsius(mn),
            centerC = Xtherm.rawToCelsius(center),
            maxC = Xtherm.rawToCelsius(mx),
            calMode = "ht203u_linear"
        )
    }

    private fun renderK64(offset: Int, mn: Int, mx: Int, w: Int, rows: Int) {
        val span = (mx - mn).coerceAtLeast(1)
        val n = w * rows
        ensureBuffers(n)
        for (i in 0 until n) {
            val v = frameU16[offset + i].toInt() and 0xFFFF
            tempGridC[i] = (v / 64.0 - 273.15).toFloat()
            rawPixels[i] = palette[((v - mn) * 255 / span).coerceIn(0, 255)]
        }
        val center = frameU16[offset + (rows / 2) * w + w / 2].toInt() and 0xFFFF
        fun k64(v: Int) = (v / 64.0 - 273.15).toFloat()
        emitOrientedFrame(
            srcW = w,
            srcH = rows,
            rawData = frameU16.copyOfRange(offset, offset + n),
            minC = k64(mn),
            centerC = k64(center),
            maxC = k64(mx),
            calMode = "kelvin64"
        )
    }

    private fun emitOrientedFrame(
        srcW: Int,
        srcH: Int,
        rawData: ShortArray,
        minC: Float,
        centerC: Float,
        maxC: Float,
        calMode: String
    ) {
        val deg = ((rotationDeg % 360) + 360) % 360
        val dstW = if (deg == 90 || deg == 270) srcH else srcW
        val dstH = if (deg == 90 || deg == 270) srcW else srcH
        val mirror = mirrorHorizontal

        for (dy in 0 until dstH) {
            val vNorm = (dy + 0.5f) / dstH
            val rowOff = dy * dstW
            for (dx in 0 until dstW) {
                val uNorm = (dx + 0.5f) / dstW
                val (rx, ry) = UprightFrameMapper.uprightToRawNorm(uNorm, vNorm, deg, mirror)
                val sx = (rx * (srcW - 1)).toInt().coerceIn(0, srcW - 1)
                val sy = (ry * (srcH - 1)).toInt().coerceIn(0, srcH - 1)
                orientedPixels[rowOff + dx] = rawPixels[sy * srcW + sx]
            }
        }

        if (bitmap.width != dstW || bitmap.height != dstH) {
            bitmap = Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888)
        }
        bitmap.setPixels(orientedPixels, 0, dstW, 0, 0, dstW, dstH)
        val previewCopy = bitmap.copy(Bitmap.Config.ARGB_8888, false)
        val tempsCopy = tempGridC.copyOf(srcW * srcH)
        val nowMs = System.currentTimeMillis()

        onThermalFrame(
            ThermalFrameData(
                previewBitmap = previewCopy,
                rawU16 = rawData,
                tempGridC = tempsCopy,
                width = srcW,
                height = srcH,
                minTempC = minC,
                centerTempC = centerC,
                maxTempC = maxC,
                calibrationMode = calMode,
                timestampMs = nowMs
            )
        )

        _uiState.update {
            it.copy(
                isConnected = true,
                isStreaming = true,
                previewBitmap = previewCopy,
                minTempC = minC,
                centerTempC = centerC,
                maxTempC = maxC,
                calibrationMode = calMode,
                statusText = "%.1f°C (%.1f..%.1f°C)".format(centerC, minC, maxC)
            )
        }
    }

    private fun stopStreamingInternal() {
        mainHandler.removeCallbacks(watchdog)
        isStreaming = false
        bulk?.close(); bulk = null
        usbConn?.close(); usbConn = null
        usbDevice = null
    }

    fun stopStreaming() {
        stopStreamingInternal()
        _uiState.update { it.copy(isConnected = false, isStreaming = false, previewBitmap = null) }
    }

    fun close() {
        stopStreaming()
        unregisterReceiver()
    }
}
