package id.laporin.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.laporin.ai.Settings
import id.laporin.sync.CloudSync
import id.laporin.sync.GoogleSignIn
import id.laporin.ui.ios.Ios
import id.laporin.ui.ios.IosFilledButton
import id.laporin.ui.ios.IosTextButton
import id.laporin.ui.ios.IosType
import kotlinx.coroutines.launch

/** Onboarding 3 layar: cara pakai suara, kunci Enrai, login Google. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(settings: Settings, sync: CloudSync, onDone: () -> Unit) {
    val c = Ios.colors
    val pager = rememberPagerState { 3 }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var key by remember { mutableStateOf(settings.apiKey) }
    val user by sync.user.collectAsState()
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.End) {
            IosTextButton("Lewati", { settings.onboarded = true; onDone() })
        }
        HorizontalPager(pager, Modifier.weight(1f)) { page ->
            Column(
                Modifier.fillMaxSize().padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                when (page) {
                    0 -> {
                        Hero(Icons.Rounded.Mic, listOf(Color(0xFF4C9BFF), Color(0xFF3048E8)))
                        Title("Cukup bicara")
                        Body("Tekan tombol mikrofon lalu ucapkan perintah. Laporin mengubahnya jadi task rapi gaya laporan.")
                        Spacer(Modifier.height(20.dp))
                        Example("“Tambahin task di IAI, proyek IAI Lounge, target besok, redesign halaman login”")
                        Example("“Task perbaikan bug POS sudah selesai”")
                        Example("\u201CTandai task redesign login selesai\u201D")
                    }
                    1 -> {
                        Hero(Icons.Rounded.Key, listOf(Color(0xFFFFB340), Color(0xFFFF7A00)))
                        Title("Hubungkan AI Enrai")
                        Body("Kunci API dipakai untuk memahami perintah suara dan menyusun MoM. Hanya tersimpan di HP ini.")
                        Spacer(Modifier.height(20.dp))
                        BasicTextField(
                            value = key, onValueChange = { key = it; settings.apiKey = it }, singleLine = true,
                            textStyle = IosType.body.copy(color = c.label), cursorBrush = SolidColor(c.blue),
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.cell).padding(16.dp),
                            decorationBox = { inner ->
                                Box { if (key.isEmpty()) Text("sk-enrai-…", style = IosType.body, color = c.tertiaryLabel); inner() }
                            },
                        )
                    }
                    else -> {
                        Hero(Icons.Rounded.CloudSync, listOf(Color(0xFF34C759), Color(0xFF0F9D58)))
                        Title("Sinkron di semua HP")
                        Body(
                            if (user == null) "Masuk dengan Google supaya task, meeting, dan riwayat laporan aman di cloud."
                            else "Tersambung sebagai ${user?.email ?: "akun Google"}."
                        )
                        Spacer(Modifier.height(20.dp))
                        if (user == null) {
                            IosFilledButton("Masuk dengan Google", {
                                error = null
                                scope.launch { try { GoogleSignIn.signIn(context) } catch (e: Exception) { error = e.message } }
                            })
                        }
                        error?.let { Text(it, style = IosType.footnote, color = c.red, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp)) }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center) {
            repeat(3) { i ->
                Box(
                    Modifier.padding(horizontal = 4.dp).size(if (pager.currentPage == i) 8.dp else 7.dp).clip(CircleShape)
                        .background(if (pager.currentPage == i) c.label else c.tertiaryLabel),
                )
            }
        }
        IosFilledButton(
            if (pager.currentPage < 2) "Lanjut" else "Mulai Pakai Laporin",
            {
                if (pager.currentPage < 2) scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                else { settings.onboarded = true; onDone() }
            },
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun Hero(icon: ImageVector, colors: List<Color>) {
    Box(
        Modifier.size(112.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(56.dp)) }
    Spacer(Modifier.height(28.dp))
}

@Composable
private fun Title(text: String) {
    Text(text, style = IosType.largeTitle, color = Ios.colors.label, textAlign = TextAlign.Center)
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun Body(text: String) {
    Text(text, style = IosType.body, color = Ios.colors.secondaryLabel, textAlign = TextAlign.Center)
}

@Composable
private fun Example(text: String) {
    Text(
        text, style = IosType.subhead, color = Ios.colors.label,
        modifier = Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(Ios.colors.cell).padding(12.dp),
    )
}

