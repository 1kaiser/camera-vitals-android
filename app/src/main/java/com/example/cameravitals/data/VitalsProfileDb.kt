package com.example.cameravitals.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Bitmap
import android.graphics.Color
import com.example.cameravitals.camera.NormalizedRect
import com.example.cameravitals.core.FaceProfileMatcher
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Enrolled on-device wellness subject profile containing an illumination-invariant
 * 96-dimensional [FaceProfileMatcher] descriptor and optional local avatar path.
 */
data class PersonProfile(
    val id: String,
    val name: String,
    val slug: String,
    val descriptorCsv: String,
    val avatarPath: String? = null,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val baselineRrBrMin: Double? = null,
    val baselineHrBpm: Double? = null
)

/**
 * Timestamped multi-sensor measurement record tied to a [PersonProfile].
 */
data class LoggedVitalsSession(
    val id: Long = 0L,
    val profileId: String,
    val profileName: String,
    val timestampMs: Long,
    val mode: String,
    val durationSec: Double,
    val hrBpm: Double? = null,
    val hrSqi: Double? = null,
    val rgbRrBrMin: Double? = null,
    val rgbRrSqi: Double? = null,
    val rgbBreathCount: Int = 0,
    val thermalRrBrMin: Double? = null,
    val thermalSqi: Double? = null,
    val thermalBreathCount: Int = 0,
    val thermalSessionDir: String? = null
)

interface ProfileRepository {
    fun ensureDefaultProfile(): PersonProfile
    fun listProfiles(): List<PersonProfile>
    fun getProfile(profileId: String): PersonProfile?
    fun upsertProfile(profile: PersonProfile): PersonProfile
    fun updateProfileBaseline(profileId: String, baselineRrBrMin: Double?, baselineHrBpm: Double?)
    fun deleteProfile(profileId: String): Boolean
    fun insertSession(session: LoggedVitalsSession): Long
    fun listSessions(profileId: String? = null, limit: Int = 200): List<LoggedVitalsSession>
    fun deleteSessionsForProfile(profileId: String)
}

object ProfileSlugHelper {
    const val DEFAULT_PROFILE_ID = "guest"
    const val DEFAULT_PROFILE_NAME = "Guest"

    fun slugify(name: String, fallback: String = "subject"): String {
        val cleaned = name.trim().lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        return if (cleaned.isEmpty()) fallback else cleaned.take(40)
    }

    fun formatCsvText(sessions: List<LoggedVitalsSession>): String {
        val sb = StringBuilder()
        sb.appendLine(
            "session_id,profile_id,profile_name,timestamp_ms,iso_utc,mode,duration_sec," +
                "hr_bpm,hr_sqi,rgb_rr_br_min,rgb_rr_sqi,rgb_breath_count," +
                "thermal_rr_br_min,thermal_sqi,thermal_breath_count,thermal_session_dir"
        )
        val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        sessions.forEach { s ->
            val iso = isoFmt.format(Date(s.timestampMs))
            sb.append(s.id).append(',')
                .append(csvCell(s.profileId)).append(',')
                .append(csvCell(s.profileName)).append(',')
                .append(s.timestampMs).append(',')
                .append(csvCell(iso)).append(',')
                .append(csvCell(s.mode)).append(',')
                .append(String.format(Locale.US, "%.2f", s.durationSec)).append(',')
                .append(fmtOpt(s.hrBpm, "%.2f")).append(',')
                .append(fmtOpt(s.hrSqi, "%.3f")).append(',')
                .append(fmtOpt(s.rgbRrBrMin, "%.2f")).append(',')
                .append(fmtOpt(s.rgbRrSqi, "%.3f")).append(',')
                .append(s.rgbBreathCount).append(',')
                .append(fmtOpt(s.thermalRrBrMin, "%.2f")).append(',')
                .append(fmtOpt(s.thermalSqi, "%.3f")).append(',')
                .append(s.thermalBreathCount).append(',')
                .append(csvCell(s.thermalSessionDir.orEmpty()))
                .append('\n')
        }
        return sb.toString()
    }

    private fun fmtOpt(v: Double?, fmt: String): String =
        if (v != null && v.isFinite()) String.format(Locale.US, fmt, v) else ""

    private fun csvCell(v: String): String =
        if (v.contains(',') || v.contains('"') || v.contains('\n')) {
            "\"" + v.replace("\"", "\"\"") + "\""
        } else {
            v
        }
}

/**
 * Pure on-device SQLite store for person profiles, appearance descriptors,
 * and longitudinal vitals / breath-count measurement records.
 */
class SqliteProfileDatabase(
    private val context: Context
) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION), ProfileRepository {

    companion object {
        private const val DB_NAME = "camera_vitals_profiles.db"
        private const val DB_VERSION = 2
        private const val TABLE_PROFILES = "profiles"
        private const val TABLE_SESSIONS = "sessions"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_PROFILES (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                slug TEXT NOT NULL,
                descriptor_csv TEXT NOT NULL,
                avatar_path TEXT,
                created_at_ms INTEGER NOT NULL,
                updated_at_ms INTEGER NOT NULL,
                baseline_rr_br_min REAL,
                baseline_hr_bpm REAL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_SESSIONS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                profile_id TEXT NOT NULL,
                profile_name TEXT NOT NULL,
                timestamp_ms INTEGER NOT NULL,
                mode TEXT NOT NULL,
                duration_sec REAL NOT NULL,
                hr_bpm REAL,
                hr_sqi REAL,
                rgb_rr_br_min REAL,
                rgb_rr_sqi REAL,
                rgb_breath_count INTEGER NOT NULL DEFAULT 0,
                thermal_rr_br_min REAL,
                thermal_rr_sqi REAL,
                thermal_breath_count INTEGER NOT NULL DEFAULT 0,
                thermal_session_dir TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_sessions_profile_ts ON $TABLE_SESSIONS(profile_id, timestamp_ms DESC)"
        )
        seedDefaultProfile(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            runCatching { db.execSQL("ALTER TABLE $TABLE_PROFILES ADD COLUMN baseline_rr_br_min REAL") }
            runCatching { db.execSQL("ALTER TABLE $TABLE_PROFILES ADD COLUMN baseline_hr_bpm REAL") }
        }
        onCreate(db)
    }

    @Synchronized
    override fun ensureDefaultProfile(): PersonProfile {
        val db = writableDatabase
        val existing = queryProfileById(db, ProfileSlugHelper.DEFAULT_PROFILE_ID)
        if (existing != null) return existing
        return seedDefaultProfile(db)
    }

    @Synchronized
    override fun listProfiles(): List<PersonProfile> {
        val db = readableDatabase
        val out = ArrayList<PersonProfile>()
        db.rawQuery(
            """
            SELECT id, name, slug, descriptor_csv, avatar_path, created_at_ms, updated_at_ms, baseline_rr_br_min, baseline_hr_bpm
            FROM $TABLE_PROFILES
            ORDER BY CASE WHEN id = ? THEN 0 ELSE 1 END, updated_at_ms DESC
            """.trimIndent(),
            arrayOf(ProfileSlugHelper.DEFAULT_PROFILE_ID)
        ).use { c ->
            while (c.moveToNext()) {
                out.add(readProfile(c))
            }
        }
        return if (out.isEmpty()) listOf(ensureDefaultProfile()) else out
    }

    @Synchronized
    override fun getProfile(profileId: String): PersonProfile? {
        return queryProfileById(readableDatabase, profileId)
    }

    @Synchronized
    override fun upsertProfile(profile: PersonProfile): PersonProfile {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("id", profile.id)
            put("name", profile.name)
            put("slug", profile.slug)
            put("descriptor_csv", profile.descriptorCsv)
            put("avatar_path", profile.avatarPath)
            put("created_at_ms", profile.createdAtMs)
            put("updated_at_ms", profile.updatedAtMs)
            if (profile.baselineRrBrMin != null && profile.baselineRrBrMin.isFinite()) {
                put("baseline_rr_br_min", profile.baselineRrBrMin)
            } else {
                putNull("baseline_rr_br_min")
            }
            if (profile.baselineHrBpm != null && profile.baselineHrBpm.isFinite()) {
                put("baseline_hr_bpm", profile.baselineHrBpm)
            } else {
                putNull("baseline_hr_bpm")
            }
        }
        db.insertWithOnConflict(TABLE_PROFILES, null, values, SQLiteDatabase.CONFLICT_REPLACE)
        return profile
    }

    @Synchronized
    override fun updateProfileBaseline(profileId: String, baselineRrBrMin: Double?, baselineHrBpm: Double?) {
        val db = writableDatabase
        val values = ContentValues().apply {
            if (baselineRrBrMin != null && baselineRrBrMin.isFinite() && baselineRrBrMin > 0.0) {
                put("baseline_rr_br_min", baselineRrBrMin)
            }
            if (baselineHrBpm != null && baselineHrBpm.isFinite() && baselineHrBpm > 0.0) {
                put("baseline_hr_bpm", baselineHrBpm)
            }
            put("updated_at_ms", System.currentTimeMillis())
        }
        db.update(TABLE_PROFILES, values, "id = ?", arrayOf(profileId))
    }

    @Synchronized
    override fun deleteProfile(profileId: String): Boolean {
        if (profileId == ProfileSlugHelper.DEFAULT_PROFILE_ID) return false
        val profile = getProfile(profileId)
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_SESSIONS, "profile_id = ?", arrayOf(profileId))
            val removed = db.delete(TABLE_PROFILES, "id = ?", arrayOf(profileId))
            db.setTransactionSuccessful()
            val avatar = profile?.avatarPath
            if (removed > 0 && !avatar.isNullOrBlank()) {
                runCatching { File(avatar).delete() }
            }
            return removed > 0
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    override fun insertSession(session: LoggedVitalsSession): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("profile_id", session.profileId)
            put("profile_name", session.profileName)
            put("timestamp_ms", session.timestampMs)
            put("mode", session.mode)
            put("duration_sec", session.durationSec)
            if (session.hrBpm != null && session.hrBpm.isFinite()) put("hr_bpm", session.hrBpm) else putNull("hr_bpm")
            if (session.hrSqi != null && session.hrSqi.isFinite()) put("hr_sqi", session.hrSqi) else putNull("hr_sqi")
            if (session.rgbRrBrMin != null && session.rgbRrBrMin.isFinite()) put("rgb_rr_br_min", session.rgbRrBrMin) else putNull("rgb_rr_br_min")
            if (session.rgbRrSqi != null && session.rgbRrSqi.isFinite()) put("rgb_rr_sqi", session.rgbRrSqi) else putNull("rgb_rr_sqi")
            put("rgb_breath_count", session.rgbBreathCount)
            if (session.thermalRrBrMin != null && session.thermalRrBrMin.isFinite()) put("thermal_rr_br_min", session.thermalRrBrMin) else putNull("thermal_rr_br_min")
            if (session.thermalSqi != null && session.thermalSqi.isFinite()) put("thermal_rr_sqi", session.thermalSqi) else putNull("thermal_rr_sqi")
            put("thermal_breath_count", session.thermalBreathCount)
            put("thermal_session_dir", session.thermalSessionDir)
        }
        return db.insert(TABLE_SESSIONS, null, values)
    }

    @Synchronized
    override fun listSessions(profileId: String?, limit: Int): List<LoggedVitalsSession> {
        val db = readableDatabase
        val safeLimit = limit.coerceIn(1, 2000)
        val out = ArrayList<LoggedVitalsSession>()
        val sql = if (profileId.isNullOrBlank()) {
            """
            SELECT id, profile_id, profile_name, timestamp_ms, mode, duration_sec,
                   hr_bpm, hr_sqi, rgb_rr_br_min, rgb_rr_sqi, rgb_breath_count,
                   thermal_rr_br_min, thermal_rr_sqi, thermal_breath_count, thermal_session_dir
            FROM $TABLE_SESSIONS
            ORDER BY timestamp_ms DESC
            LIMIT ?
            """.trimIndent()
        } else {
            """
            SELECT id, profile_id, profile_name, timestamp_ms, mode, duration_sec,
                   hr_bpm, hr_sqi, rgb_rr_br_min, rgb_rr_sqi, rgb_breath_count,
                   thermal_rr_br_min, thermal_rr_sqi, thermal_breath_count, thermal_session_dir
            FROM $TABLE_SESSIONS
            WHERE profile_id = ?
            ORDER BY timestamp_ms DESC
            LIMIT ?
            """.trimIndent()
        }
        val args = if (profileId.isNullOrBlank()) arrayOf(safeLimit.toString()) else arrayOf(profileId, safeLimit.toString())
        db.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                out.add(readSession(c))
            }
        }
        return out
    }

    @Synchronized
    override fun deleteSessionsForProfile(profileId: String) {
        writableDatabase.delete(TABLE_SESSIONS, "profile_id = ?", arrayOf(profileId))
    }

    fun exportProfileHistoryCsv(profile: PersonProfile?, sessions: List<LoggedVitalsSession>): File {
        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val slug = profile?.slug ?: "all_profiles"
        val file = File(exportsDir, "vitals_history_${slug}_$stamp.csv")
        file.writeText(ProfileSlugHelper.formatCsvText(sessions))
        return file
    }

    private fun seedDefaultProfile(db: SQLiteDatabase): PersonProfile {
        val now = System.currentTimeMillis()
        val def = PersonProfile(
            id = ProfileSlugHelper.DEFAULT_PROFILE_ID,
            name = ProfileSlugHelper.DEFAULT_PROFILE_NAME,
            slug = ProfileSlugHelper.DEFAULT_PROFILE_ID,
            descriptorCsv = "",
            avatarPath = null,
            createdAtMs = now,
            updatedAtMs = now
        )
        val values = ContentValues().apply {
            put("id", def.id)
            put("name", def.name)
            put("slug", def.slug)
            put("descriptor_csv", def.descriptorCsv)
            putNull("avatar_path")
            put("created_at_ms", def.createdAtMs)
            put("updated_at_ms", def.updatedAtMs)
        }
        db.insertWithOnConflict(TABLE_PROFILES, null, values, SQLiteDatabase.CONFLICT_IGNORE)
        return def
    }

    private fun queryProfileById(db: SQLiteDatabase, id: String): PersonProfile? {
        db.rawQuery(
            """
            SELECT id, name, slug, descriptor_csv, avatar_path, created_at_ms, updated_at_ms, baseline_rr_br_min, baseline_hr_bpm
            FROM $TABLE_PROFILES
            WHERE id = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(id)
        ).use { c ->
            return if (c.moveToFirst()) readProfile(c) else null
        }
    }

    private fun readProfile(c: android.database.Cursor): PersonProfile = PersonProfile(
        id = c.getString(0),
        name = c.getString(1),
        slug = c.getString(2),
        descriptorCsv = c.getString(3).orEmpty(),
        avatarPath = if (c.isNull(4)) null else c.getString(4),
        createdAtMs = c.getLong(5),
        updatedAtMs = c.getLong(6),
        baselineRrBrMin = if (c.columnCount > 7 && !c.isNull(7)) c.getDouble(7) else null,
        baselineHrBpm = if (c.columnCount > 8 && !c.isNull(8)) c.getDouble(8) else null
    )

    private fun readSession(c: android.database.Cursor): LoggedVitalsSession = LoggedVitalsSession(
        id = c.getLong(0),
        profileId = c.getString(1),
        profileName = c.getString(2),
        timestampMs = c.getLong(3),
        mode = c.getString(4),
        durationSec = c.getDouble(5),
        hrBpm = if (c.isNull(6)) null else c.getDouble(6),
        hrSqi = if (c.isNull(7)) null else c.getDouble(7),
        rgbRrBrMin = if (c.isNull(8)) null else c.getDouble(8),
        rgbRrSqi = if (c.isNull(9)) null else c.getDouble(9),
        rgbBreathCount = c.getInt(10),
        thermalRrBrMin = if (c.isNull(11)) null else c.getDouble(11),
        thermalSqi = if (c.isNull(12)) null else c.getDouble(12),
        thermalBreathCount = c.getInt(13),
        thermalSessionDir = if (c.isNull(14)) null else c.getString(14)
    )
}

object FaceBitmapDescriptorHelper {

    fun extractRgb32FromBitmap(bitmap: Bitmap, normBox: NormalizedRect? = null): FloatArray {
        val bw = bitmap.width.coerceAtLeast(1)
        val bh = bitmap.height.coerceAtLeast(1)
        val cropped = if (normBox != null) {
            val x0 = (normBox.x * bw).roundToInt().coerceIn(0, bw - 1)
            val y0 = (normBox.y * bh).roundToInt().coerceIn(0, bh - 1)
            val cw = max(1, min(bw - x0, (normBox.w * bw).roundToInt()))
            val ch = max(1, min(bh - y0, (normBox.h * bh).roundToInt()))
            Bitmap.createBitmap(bitmap, x0, y0, cw, ch)
        } else {
            val side = min(bw, bh)
            val x0 = (bw - side) / 2
            val y0 = ((bh - side) * 0.35f).roundToInt().coerceIn(0, max(0, bh - side))
            Bitmap.createBitmap(bitmap, x0, y0, side, side)
        }
        val scaled = Bitmap.createScaledBitmap(
            cropped,
            FaceProfileMatcher.PATCH_SIZE,
            FaceProfileMatcher.PATCH_SIZE,
            true
        )
        val n = FaceProfileMatcher.PATCH_SIZE * FaceProfileMatcher.PATCH_SIZE
        val pixels = IntArray(n)
        scaled.getPixels(
            pixels,
            0,
            FaceProfileMatcher.PATCH_SIZE,
            0,
            0,
            FaceProfileMatcher.PATCH_SIZE,
            FaceProfileMatcher.PATCH_SIZE
        )
        if (scaled !== cropped && scaled !== bitmap) scaled.recycle()
        if (cropped !== bitmap) cropped.recycle()

        val out = FloatArray(n * 3)
        for (i in 0 until n) {
            val px = pixels[i]
            out[i * 3] = Color.red(px).toFloat()
            out[i * 3 + 1] = Color.green(px).toFloat()
            out[i * 3 + 2] = Color.blue(px).toFloat()
        }
        return out
    }

    fun extractDescriptorFromBitmap(bitmap: Bitmap, normBox: NormalizedRect? = null): FloatArray {
        return FaceProfileMatcher.extractDescriptorFromRgb32(
            extractRgb32FromBitmap(bitmap, normBox)
        )
    }

    fun saveAvatarFromBitmap(
        context: Context,
        profileId: String,
        bitmap: Bitmap,
        normBox: NormalizedRect? = null
    ): String? = runCatching {
        val bw = bitmap.width.coerceAtLeast(1)
        val bh = bitmap.height.coerceAtLeast(1)
        val cropped = if (normBox != null) {
            val x0 = (normBox.x * bw).roundToInt().coerceIn(0, bw - 1)
            val y0 = (normBox.y * bh).roundToInt().coerceIn(0, bh - 1)
            val cw = max(1, min(bw - x0, (normBox.w * bw).roundToInt()))
            val ch = max(1, min(bh - y0, (normBox.h * bh).roundToInt()))
            Bitmap.createBitmap(bitmap, x0, y0, cw, ch)
        } else {
            val side = min(bw, bh)
            Bitmap.createBitmap(bitmap, (bw - side) / 2, (bh - side) / 2, side, side)
        }
        val avatar = Bitmap.createScaledBitmap(cropped, 96, 96, true)
        if (cropped !== bitmap) cropped.recycle()
        writeJpeg(context, profileId, avatar, recycleAfter = avatar !== bitmap)
    }.getOrNull()

    fun saveAvatarFromRgb32(
        context: Context,
        profileId: String,
        rgb32: FloatArray
    ): String? = runCatching {
        val sz = FaceProfileMatcher.PATCH_SIZE
        if (rgb32.size < sz * sz * 3) return@runCatching null
        val pixels = IntArray(sz * sz)
        for (i in pixels.indices) {
            val r = rgb32[i * 3].coerceIn(0f, 255f).roundToInt()
            val g = rgb32[i * 3 + 1].coerceIn(0f, 255f).roundToInt()
            val b = rgb32[i * 3 + 2].coerceIn(0f, 255f).roundToInt()
            pixels[i] = Color.rgb(r, g, b)
        }
        val small = Bitmap.createBitmap(pixels, sz, sz, Bitmap.Config.ARGB_8888)
        val upscaled = Bitmap.createScaledBitmap(small, 96, 96, true)
        small.recycle()
        writeJpeg(context, profileId, upscaled, recycleAfter = true)
    }.getOrNull()

    private fun writeJpeg(
        context: Context,
        profileId: String,
        bitmap: Bitmap,
        recycleAfter: Boolean
    ): String {
        val dir = File(context.filesDir, "profile_avatars").apply { mkdirs() }
        val file = File(dir, "$profileId.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        if (recycleAfter) bitmap.recycle()
        return file.absolutePath
    }
}
