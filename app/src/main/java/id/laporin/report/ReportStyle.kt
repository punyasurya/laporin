package id.laporin.report

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class Bullet(val label: String) { STAR("*"), DOT("•"), DASH("-"), NUMBER("1.") }
enum class SectionLabels(val done: String, val progress: String, val label: String) {
    EN("Done", "On Progress", "Done / On Progress"),
    ID("Selesai", "Dalam Proses", "Selesai / Dalam Proses"),
}
enum class LabelStyle { PLAIN, BOLD, ITALIC }
enum class Separator(val text: String, val label: String) { LONG("———", "———"), SHORT("---", "---"), NONE("", "Kosong") }

/** Desain laporan WhatsApp. Nilai default = format asli Surya. */
data class ReportStyle(
    val showTitle: Boolean = false,
    val titleText: String = "Laporan Mingguan",
    val titlePeriod: Boolean = true,
    val groupByClient: Boolean = false,
    val boldProject: Boolean = false,
    val sectionStyle: LabelStyle = LabelStyle.PLAIN,
    val labels: SectionLabels = SectionLabels.EN,
    val sectionEmoji: Boolean = false,
    val bullet: Bullet = Bullet.STAR,
    val separator: Separator = Separator.LONG,
    val showDue: Boolean = false,
    val showEmptySection: Boolean = false,
    val excludedClients: Set<String> = emptySet(),
    /** Proyek yang disembunyikan, kunci "klien/proyek" (lihat [projectId]). */
    val excludedProjects: Set<String> = emptySet(),
    /** Id task yang disembunyikan satu per satu. */
    val excludedTasks: Set<String> = emptySet(),
) {
    fun isHidden(client: String, project: String) = client in excludedClients || projectId(client, project) in excludedProjects

    /** Task tidak masuk laporan: disembunyikan sendiri, atau proyek/kliennya disembunyikan. */
    fun hides(t: id.laporin.data.Task) = t.id in excludedTasks || isHidden(t.clientKey(), t.projectKey())

    val hiddenCount get() = excludedClients.size + excludedProjects.size + excludedTasks.size

    /** Pertahankan semua pilihan sembunyikan saat format dikembalikan ke awal. */
    fun resetFormat() = ReportStyle(excludedClients = excludedClients, excludedProjects = excludedProjects, excludedTasks = excludedTasks)

    fun toJson(): String = JSONObject()
        .put("showTitle", showTitle).put("titleText", titleText).put("titlePeriod", titlePeriod)
        .put("groupByClient", groupByClient).put("boldProject", boldProject)
        .put("sectionStyle", sectionStyle.name).put("labels", labels.name).put("sectionEmoji", sectionEmoji)
        .put("bullet", bullet.name).put("separator", separator.name).put("showDue", showDue)
        .put("showEmptySection", showEmptySection).put("excludedClients", JSONArray(excludedClients.toList()))
        .put("excludedProjects", JSONArray(excludedProjects.toList()))
        .put("excludedTasks", JSONArray(excludedTasks.toList()))
        .toString()

    companion object {
        fun projectId(client: String, project: String) = "$client/$project"

        fun fromJson(s: String?): ReportStyle {
            if (s.isNullOrBlank()) return ReportStyle()
            return runCatching {
                val j = JSONObject(s)
                val d = ReportStyle()
                ReportStyle(
                    showTitle = j.optBoolean("showTitle", d.showTitle),
                    titleText = j.optString("titleText", d.titleText),
                    titlePeriod = j.optBoolean("titlePeriod", d.titlePeriod),
                    groupByClient = j.optBoolean("groupByClient", d.groupByClient),
                    boldProject = j.optBoolean("boldProject", d.boldProject),
                    sectionStyle = runCatching { LabelStyle.valueOf(j.optString("sectionStyle")) }.getOrDefault(d.sectionStyle),
                    labels = runCatching { SectionLabels.valueOf(j.optString("labels")) }.getOrDefault(d.labels),
                    sectionEmoji = j.optBoolean("sectionEmoji", d.sectionEmoji),
                    bullet = runCatching { Bullet.valueOf(j.optString("bullet")) }.getOrDefault(d.bullet),
                    separator = runCatching { Separator.valueOf(j.optString("separator")) }.getOrDefault(d.separator),
                    showDue = j.optBoolean("showDue", d.showDue),
                    showEmptySection = j.optBoolean("showEmptySection", d.showEmptySection),
                    excludedClients = j.optJSONArray("excludedClients")?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } ?: emptySet(),
                    excludedProjects = j.optJSONArray("excludedProjects")?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } ?: emptySet(),
                    excludedTasks = j.optJSONArray("excludedTasks")?.let { a -> (0 until a.length()).map { a.getString(it) }.toSet() } ?: emptySet(),
                )
            }.getOrDefault(ReportStyle())
        }
    }
}

class ReportStyleStore(context: Context) {
    private val prefs = context.getSharedPreferences("laporin_report", Context.MODE_PRIVATE)
    fun load(): ReportStyle = ReportStyle.fromJson(prefs.getString("style", null))
    fun save(style: ReportStyle) = prefs.edit().putString("style", style.toJson()).apply()
}
