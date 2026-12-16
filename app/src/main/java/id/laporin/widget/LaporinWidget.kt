package id.laporin.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import id.laporin.MainActivity
import id.laporin.R
import id.laporin.data.AppDatabase
import id.laporin.data.Task
import id.laporin.data.TaskStatus
import java.time.LocalDate

const val EXTRA_ACTION = "laporin_action"
const val ACTION_VOICE = "voice"

private val label = ColorProvider(day = Color(0xFF000000), night = Color(0xFFFFFFFF))
private val secondary = ColorProvider(day = Color(0x993C3C43), night = Color(0x99EBEBF5))
private val bg = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1C1C1E))
private val red = ColorProvider(day = Color(0xFFFF3B30), night = Color(0xFFFF453A))
private val blue = ColorProvider(day = Color(0xFF007AFF), night = Color(0xFF0A84FF))

/** Widget layar utama: 3 task terdekat + tombol mic sekali ketuk. */
class LaporinWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val open = AppDatabase.get(context).taskDao().getAll().filter { it.status == TaskStatus.ON_PROGRESS }
        val top = open.sortedWith(
            compareByDescending<Task> { it.pinned }.thenBy { it.dueEpochDay ?: Long.MAX_VALUE }.thenByDescending { it.createdAt }
        ).take(3)
        val today = LocalDate.now().toEpochDay()
        provideContent { Content(context, open.size, top, today) }
    }

    @Composable
    private fun Content(context: Context, openCount: Int, top: List<Task>, today: Long) {
        val openApp = Intent(context, MainActivity::class.java)
        val voice = Intent(context, MainActivity::class.java).putExtra(EXTRA_ACTION, ACTION_VOICE)
        Column(
            GlanceModifier.fillMaxSize().background(bg).cornerRadius(22.dp).padding(14.dp)
                .clickable(actionStartActivity(openApp)),
        ) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(GlanceModifier.defaultWeight()) {
                    Text("Laporin", style = TextStyle(color = blue, fontSize = 13.sp, fontWeight = FontWeight.Medium))
                    Text("$openCount berjalan", style = TextStyle(color = label, fontSize = 20.sp, fontWeight = FontWeight.Bold))
                }
                Box(
                    GlanceModifier.size(44.dp).background(ImageProvider(R.drawable.widget_mic_bg))
                        .clickable(actionStartActivity(voice)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(ImageProvider(R.drawable.ic_mic_white), "Bicara", GlanceModifier.size(22.dp))
                }
            }
            Spacer(GlanceModifier.height(10.dp))
            if (top.isEmpty()) {
                Text("Semua beres. Ketuk mic untuk menambah task.", style = TextStyle(color = secondary, fontSize = 13.sp))
            }
            top.forEach { t ->
                Row(GlanceModifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(GlanceModifier.size(8.dp).background(if (t.pinned) ImageProvider(R.drawable.widget_dot_orange) else ImageProvider(R.drawable.widget_dot_blue))) {}
                    Spacer(GlanceModifier.width(8.dp))
                    Column(GlanceModifier.defaultWeight()) {
                        Text(t.title, maxLines = 1, style = TextStyle(color = label, fontSize = 14.sp, fontWeight = FontWeight.Medium))
                        val d = t.dueEpochDay
                        val sub = when {
                            d == null -> t.project.ifBlank { "Lain-lain" }
                            d < today -> "Terlambat · ${t.project}"
                            d == today -> "Hari ini · ${t.project}"
                            d == today + 1 -> "Besok · ${t.project}"
                            else -> "${LocalDate.ofEpochDay(d).dayOfMonth}/${LocalDate.ofEpochDay(d).monthValue} · ${t.project}"
                        }
                        Text(sub, maxLines = 1, style = TextStyle(color = if (d != null && d < today) red else secondary, fontSize = 12.sp))
                    }
                }
            }
        }
    }
}

class LaporinWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LaporinWidget()
}
