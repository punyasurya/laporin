package id.laporin.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ID = Locale("id", "ID")
private val fmt = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", ID)

fun formatDate(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(fmt)

/** Label singkat untuk tenggat: "Hari ini", "Besok", "Terlambat 2 hari", atau tanggal. */
fun dueLabel(epochDay: Long, today: LocalDate = LocalDate.now()): String {
    val diff = epochDay - today.toEpochDay()
    return when {
        diff < 0 -> "Terlambat ${-diff} hari"
        diff == 0L -> "Hari ini"
        diff == 1L -> "Besok"
        else -> formatDate(epochDay)
    }
}

fun isOverdue(epochDay: Long) = epochDay < LocalDate.now().toEpochDay()

/** Material DatePicker memakai millis UTC tengah malam. */
fun epochDayToPickerMillis(epochDay: Long) = epochDay * 86_400_000L
fun pickerMillisToEpochDay(millis: Long) =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
