package id.laporin.ui.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

/**
 * Geser ke kiri untuk menghapus, seperti daftar di iOS.
 * Bila [onPin] diisi, geser ke kanan untuk menyematkan/melepas sematan.
 */
@Composable
fun SwipeToDelete(
    onDelete: () -> Unit,
    onPin: (() -> Unit)? = null,
    pinned: Boolean = false,
    content: @Composable () -> Unit,
) {
    val c = Ios.colors
    val haptic = LocalHapticFeedback.current
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = {
            when (it) {
                SwipeToDismissBoxValue.EndToStart -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDelete(); true
                }
                SwipeToDismissBoxValue.StartToEnd -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onPin?.invoke(); false // kembali ke posisi semula
                }
                else -> false
            }
        },
        positionalThreshold = { total -> total * 0.4f },
    )
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = onPin != null,
        backgroundContent = {
            if (state.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                Row(
                    Modifier.fillMaxSize().background(c.orange).padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.PushPin, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (pinned) "Lepas" else "Sematkan", style = IosType.headline, color = Color.White)
                }
            } else {
                Row(
                    Modifier.fillMaxSize().background(c.red).padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Delete, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Hapus", style = IosType.headline, color = Color.White)
                }
            }
        },
    ) { content() }
}

/** Konfirmasi hapus bergaya action alert iOS (tombol merah). */
@Composable
fun IosDeleteConfirm(title: String, message: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val c = Ios.colors
    IosAlert(
        title = title,
        onDismiss = onDismiss,
        confirm = { IosTextButton("Hapus", onConfirm, bold = true, color = c.red) },
        dismiss = { IosTextButton("Batal", onDismiss) },
    ) { Text(message, style = IosType.subhead, color = c.label) }
}


/** Toast bawah ala iOS dengan tombol aksi (mis. "Urungkan"), hilang sendiri setelah 5 detik. */
@Composable
fun IosUndoToast(message: String?, action: String, onAction: () -> Unit, onTimeout: () -> Unit, modifier: Modifier = Modifier) {
    val c = Ios.colors
    androidx.compose.runtime.LaunchedEffect(message) {
        if (message != null) { kotlinx.coroutines.delay(5000); onTimeout() }
    }
    androidx.compose.animation.AnimatedVisibility(
        visible = message != null,
        modifier = modifier,
        enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically { it },
        exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically { it },
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                .shadow(8.dp, androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                .background(Color(0xF0262628), androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(message ?: "", style = IosType.subhead, color = Color.White, modifier = Modifier.weight(1f))
            IosTextButton(action, onAction, bold = true, color = Color(0xFF64B5FF))
        }
    }
}
