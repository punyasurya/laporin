package id.laporin.ui.ios

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Halaman gaya iOS: nav bar tipis, judul besar yang ikut ter-scroll,
 * dan judul kecil di tengah nav bar saat judul besar sudah lewat.
 */
@Composable
fun IosPage(
    title: String,
    leading: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    bottomPadding: Dp = 32.dp,
    content: LazyListScope.() -> Unit,
) {
    val c = Ios.colors
    val listState = rememberLazyListState()
    val collapsed by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 60 }
    }
    Column(Modifier.fillMaxSize().background(c.background).imePadding()) {
        Box(
            Modifier.fillMaxWidth()
                .background(if (collapsed) c.barBackground else c.background)
                .statusBarsPadding()
                .height(44.dp)
                .padding(horizontal = 8.dp),
        ) {
            Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) { leading?.invoke(this) }
            val titleAlpha by animateFloatAsState(if (collapsed) 1f else 0f, label = "navTitle")
            Text(
                title, style = IosType.headline, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 72.dp).alpha(titleAlpha),
            )
            Row(
                Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) { trailing?.invoke(this) }
        }
        if (collapsed) HorizontalDivider(thickness = 0.5.dp, color = c.separator)
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = bottomPadding),
        ) {
            item(key = "__title") {
                Text(
                    title, style = IosType.largeTitle, color = c.label,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 8.dp),
                )
            }
            content()
        }
        bottomBar?.invoke()
    }
}

/** Grup inset membulat seperti Settings iOS. */
@Composable
fun IosSection(
    header: String? = null,
    footer: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Ios.colors
    Column(modifier.padding(horizontal = 16.dp).padding(top = 18.dp)) {
        if (header != null) {
            Text(
                header.uppercase(), style = IosType.footnote, color = c.secondaryLabel,
                modifier = Modifier.padding(start = 16.dp, bottom = 6.dp),
            )
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(c.cell), content = content)
        if (footer != null) {
            Text(
                footer, style = IosType.footnote, color = c.secondaryLabel,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp),
            )
        }
    }
}

@Composable
fun IosDivider(startIndent: Dp = 16.dp) {
    HorizontalDivider(Modifier.padding(start = startIndent), thickness = 0.5.dp, color = Ios.colors.separator)
}

@Composable
fun IosRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    subtitleColor: Color? = null,
    value: String? = null,
    titleColor: Color? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    chevron: Boolean = false,
    divider: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val c = Ios.colors
    Column(modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it }) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) { leading(); Spacer(Modifier.width(12.dp)) }
            Column(Modifier.weight(1f)) {
                Text(title, style = IosType.body, color = titleColor ?: c.label)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = IosType.subhead, color = subtitleColor ?: c.secondaryLabel)
                }
            }
            if (value != null) {
                Text(value, style = IosType.body, color = c.secondaryLabel, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
            }
            trailing?.invoke()
            if (chevron) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, null, tint = c.tertiaryLabel, modifier = Modifier.size(14.dp))
            }
        }
        if (divider) IosDivider(if (leading != null) 52.dp else 16.dp)
    }
}

/** Kolom teks tanpa garis, menyatu dengan sel. */
@Composable
fun IosField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    divider: Boolean = true,
) {
    val c = Ios.colors
    Column(modifier.fillMaxWidth()) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = minLines,
            textStyle = IosType.body.copy(color = c.label),
            cursorBrush = SolidColor(c.blue),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) Text(placeholder, style = IosType.body, color = c.tertiaryLabel)
                    inner()
                }
            },
        )
        if (divider) IosDivider()
    }
}

/** Segmented control: track abu, thumb putih dengan bayangan halus. */
@Composable
fun IosSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Ios.colors
    BoxWithConstraints(
        modifier.fillMaxWidth().height(32.dp).clip(RoundedCornerShape(9.dp)).background(c.fill).padding(2.dp),
    ) {
        val segW = maxWidth / options.size
        val x by animateDpAsState(segW * selected, label = "seg")
        Box(
            Modifier.offset(x = x).width(segW).height(28.dp)
                .shadow(2.dp, RoundedCornerShape(7.dp))
                .clip(RoundedCornerShape(7.dp))
                .background(if (c.cell == Color.White) Color.White else Color(0xFF636366)),
        )
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { i, label ->
                Box(
                    Modifier.weight(1f).fillMaxSize().clickable(
                        interactionSource = remember { MutableInteractionSource() }, indication = null,
                    ) { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label, style = IosType.footnote,
                        fontWeight = if (i == selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = c.label, maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Lingkaran centang seperti app Reminders. */
@Composable
fun IosCheckCircle(checked: Boolean, onToggle: () -> Unit, color: Color = Ios.colors.blue) {
    val c = Ios.colors
    Box(
        Modifier.size(24.dp).clip(CircleShape)
            .let { if (checked) it.background(color) else it.border(1.5.dp, c.tertiaryLabel, CircleShape) }
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
    }
}

@Composable
fun IosFilledButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = Ios.colors.blue,
    icon: ImageVector? = null,
) {
    Row(
        modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(12.dp))
            .background(if (enabled) color else color.copy(alpha = 0.35f))
            .clickable(enabled = enabled, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = IosType.headline, color = Color.White)
    }
}

/** Tombol abu-abu lembut (gaya "gray" iOS 15+). */
@Composable
fun IosTintedButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    val c = Ios.colors
    Row(
        modifier.height(44.dp).clip(RoundedCornerShape(12.dp)).background(c.blue.copy(alpha = 0.12f))
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = c.blue, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }
        Text(text, style = IosType.subhead.copy(fontWeight = FontWeight.SemiBold), color = if (enabled) c.blue else c.tertiaryLabel)
    }
}

@Composable
fun IosTextButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    bold: Boolean = false,
    color: Color = Ios.colors.blue,
) {
    Text(
        text,
        style = if (bold) IosType.headline else IosType.body,
        color = if (enabled) color else Ios.colors.tertiaryLabel,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    )
}

@Composable
fun IosIconButton(icon: ImageVector, description: String, onClick: () -> Unit, tint: Color = Ios.colors.blue) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = tint, modifier = Modifier.size(24.dp)) }
}

@Composable
fun IosBackButton(label: String = "Kembali", onClick: () -> Unit) {
    val c = Ios.colors
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(vertical = 8.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, null, tint = c.blue, modifier = Modifier.size(20.dp))
        Text(label, style = IosType.body, color = c.blue)
    }
}

data class TabItem(val label: String, val icon: ImageVector)

@Composable
fun IosTabBar(items: List<TabItem>, selected: Int, onSelect: (Int) -> Unit) {
    val c = Ios.colors
    Column(Modifier.fillMaxWidth().background(c.barBackground)) {
        HorizontalDivider(thickness = 0.5.dp, color = c.separator)
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(50.dp)) {
            items.forEachIndexed { i, item ->
                val color = if (i == selected) c.blue else Color(0xFF8E8E93)
                Column(
                    Modifier.weight(1f).fillMaxSize().clickable(
                        interactionSource = remember { MutableInteractionSource() }, indication = null,
                    ) { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(item.icon, item.label, tint = color, modifier = Modifier.size(26.dp))
                    Text(item.label, style = IosType.tab, color = color)
                }
            }
        }
    }
}

/** Dialog bergaya alert iOS: judul tebal di tengah, tombol teks biru. */
@Composable
fun IosAlert(
    title: String,
    onDismiss: () -> Unit,
    confirm: @Composable () -> Unit,
    dismiss: (@Composable () -> Unit)? = null,
    body: @Composable () -> Unit,
) {
    val c = Ios.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.cell,
        shape = RoundedCornerShape(14.dp),
        title = { Text(title, style = IosType.headline, color = c.label, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        text = body,
        confirmButton = confirm,
        dismissButton = dismiss,
    )
}

/** Teks kecil abu di bawah/atas konten, misalnya keterangan kosong. */
@Composable
fun IosFootnote(text: String, modifier: Modifier = Modifier, center: Boolean = false) {
    Text(
        text, style = IosType.footnote, color = Ios.colors.secondaryLabel,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 12.dp),
    )
}

/** Switch bergaya iOS: track hijau saat aktif. */
@Composable
fun IosSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val c = Ios.colors
    androidx.compose.material3.Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = androidx.compose.material3.SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = c.green,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = c.fill,
            uncheckedBorderColor = Color.Transparent,
        ),
    )
}

/** Baris dengan switch di kanan. */
@Composable
fun IosSwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, subtitle: String? = null, divider: Boolean = true) {
    IosRow(
        title = title, subtitle = subtitle, divider = divider,
        trailing = { IosSwitch(checked, onCheckedChange) },
        onClick = { onCheckedChange(!checked) },
    )
}
