package id.laporin.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast

fun shareToWhatsApp(context: Context, text: String) {
    val base = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val pm = context.packageManager
    val wa = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
        Intent(base).setPackage(pkg).resolveActivity(pm) != null
    }
    val intent = if (wa != null) Intent(base).setPackage(wa) else Intent.createChooser(base, "Kirim")
    context.startActivity(intent)
}

fun copyText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label disalin", Toast.LENGTH_SHORT).show()
}
