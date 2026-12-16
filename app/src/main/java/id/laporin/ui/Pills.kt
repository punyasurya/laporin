package id.laporin.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import id.laporin.ui.ios.Ios
import id.laporin.ui.ios.IosType

/** Deretan pil saran yang bisa digeser, gaya tinted iOS. */
@Composable
fun SuggestionPills(items: List<String>, selected: String? = null, onPick: (String) -> Unit) {
    if (items.isEmpty()) return
    val c = Ios.colors
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.take(12).forEach { s ->
            val on = s == selected
            Text(
                s, style = IosType.subhead, color = if (on) c.cell else c.blue,
                modifier = Modifier.clip(CircleShape)
                    .background(if (on) c.blue else c.blue.copy(alpha = 0.12f))
                    .clickable { onPick(s) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}
