package id.laporin.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import id.laporin.data.Task
import id.laporin.data.TaskStatus
import id.laporin.report.ReportStyle
import id.laporin.report.clientKey
import id.laporin.report.projectKey
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class AchievementStats(
    val done: Int,
    val inProgress: Int,
    val activeProjects: Int,
    val onTimePercent: Int?,
    val topProjects: List<Pair<String, Int>>,
    val periodLabel: String,
)

/** Kartu gambar "pamer pencapaian" 1080x1350 untuk dibagikan ke WhatsApp/Instagram. */
object AchievementImage {
    private const val W = 1080
    private const val H = 1350
    private val ID = Locale("id", "ID")

    fun stats(tasks: List<Task>, style: ReportStyle, now: Long = System.currentTimeMillis(), days: Int = 7): AchievementStats {
        val since = now - days * 86_400_000L
        val mine = tasks.filter { !it.deleted && !style.isHidden(it.clientKey(), it.projectKey()) }
        val done = mine.filter { it.status == TaskStatus.DONE && (it.completedAt ?: 0) >= since }
        val progress = mine.filter { it.status == TaskStatus.ON_PROGRESS }
        val zone = ZoneId.systemDefault()
        val withDue = done.filter { it.dueEpochDay != null && it.completedAt != null }
        val onTime = withDue.count { Instant.ofEpochMilli(it.completedAt!!).atZone(zone).toLocalDate().toEpochDay() <= it.dueEpochDay!! }
        val top = done.groupBy { it.projectKey() }.map { it.key to it.value.size }.sortedByDescending { it.second }.take(5)
        val fmt = DateTimeFormatter.ofPattern("d MMM yyyy", ID)
        val end = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val start = end.minusDays((days - 1).toLong())
        return AchievementStats(
            done = done.size,
            inProgress = progress.size,
            activeProjects = (done + progress).map { it.clientKey() + "/" + it.projectKey() }.distinct().size,
            onTimePercent = if (withDue.isEmpty()) null else onTime * 100 / withDue.size,
            topProjects = top,
            periodLabel = "${start.format(DateTimeFormatter.ofPattern("d MMM", ID))} – ${end.format(fmt)}",
        )
    }

    fun render(s: AchievementStats, dark: Boolean = false): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, W.toFloat(), H.toFloat(),
                intArrayOf(Color.parseColor("#4C9BFF"), Color.parseColor("#3048E8"), Color.parseColor("#5B2FD6")),
                floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)
        // Lingkaran dekoratif lembut
        val deco = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(28, 255, 255, 255) }
        c.drawCircle(W - 80f, 160f, 260f, deco)
        c.drawCircle(60f, H - 140f, 200f, deco)

        val bold = Typeface.create("sans-serif", Typeface.BOLD)
        val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        val regular = Typeface.create("sans-serif", Typeface.NORMAL)
        fun text(size: Float, tf: Typeface, alpha: Int = 255) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 255, 255, 255); textSize = size; typeface = tf
        }

        val x = 96f
        c.drawText("PENCAPAIAN MINGGU INI", x, 190f, text(38f, medium, 210).apply { letterSpacing = 0.12f })
        c.drawText(s.periodLabel, x, 250f, text(40f, regular, 200))

        // Angka besar
        c.drawText(s.done.toString(), x - 8f, 560f, text(300f, bold))
        c.drawText(if (s.done == 1) "task selesai" else "task selesai", x, 640f, text(64f, medium))

        // Kartu statistik
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(46, 255, 255, 255) }
        val stats = listOf(
            "Berjalan" to s.inProgress.toString(),
            "Proyek aktif" to s.activeProjects.toString(),
            "Tepat waktu" to (s.onTimePercent?.let { "$it%" } ?: "–"),
        )
        val gap = 28f
        val cw = (W - 2 * x - 2 * gap) / 3
        stats.forEachIndexed { i, (label, value) ->
            val left = x + i * (cw + gap)
            c.drawRoundRect(RectF(left, 710f, left + cw, 900f), 36f, 36f, cardPaint)
            c.drawText(value, left + 32f, 810f, text(72f, bold))
            c.drawText(label, left + 32f, 862f, text(32f, medium, 220))
        }

        // Proyek teratas
        if (s.topProjects.isNotEmpty()) {
            c.drawText("PALING PRODUKTIF", x, 990f, text(32f, medium, 200).apply { letterSpacing = 0.12f })
            val max = s.topProjects.maxOf { it.second }.coerceAtLeast(1)
            val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(46, 255, 255, 255) }
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            s.topProjects.take(3).forEachIndexed { i, (name, n) ->
                val y = 1050f + i * 78f
                val label = if (name.length > 26) name.take(25) + "…" else name
                c.drawText(label, x, y, text(36f, medium))
                c.drawText("$n", W - x - 40f, y, text(36f, bold))
                val barTop = y + 16f
                c.drawRoundRect(RectF(x, barTop, W - x, barTop + 12f), 6f, 6f, track)
                c.drawRoundRect(RectF(x, barTop, x + (W - 2 * x) * n / max, barTop + 12f), 6f, 6f, fill)
            }
        }

        // Footer
        c.drawText("Laporin", x, H - 72f, text(40f, bold))
        val tagline = text(30f, regular, 190)
        val tag = "catat · laporkan · pamerkan"
        c.drawText(tag, W - x - tagline.measureText(tag), H - 74f, tagline)
        return bmp
    }

    fun share(context: Context, bmp: Bitmap) {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "pencapaian-laporin.png")
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan pencapaian"))
    }
}
