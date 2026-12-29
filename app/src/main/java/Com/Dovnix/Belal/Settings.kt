package Com.Dovnix.Belal

import android.content.Intent
import android.content.SharedPreferences
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yausername.youtubedl_android.YoutubeDL

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Main.MoreSettings(lang: String, prefs: SharedPreferences) {
    fun tr(ar: String, ku: String, en: String) = when (lang) { "ku" -> ku; "en" -> en; else -> ar }
    var quality by remember { mutableIntStateOf(prefs.getInt("dq", 0)) }
    var auto by remember { mutableStateOf(prefs.getBoolean("auto", true)) }
    var updating by remember { mutableStateOf(false) }

    Box2 {
        Text(tr("الجودة المفضلة", "کوالێتی پەسەند", "Preferred quality"), fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
            listOf(0, 1080, 720, 480).forEach { h ->
                FilterChip(quality == h, { quality = h; prefs.edit().putInt("dq", h).apply() },
                    { Text(if (h == 0) tr("الأعلى", "بەرزترین", "Best") else "${h}p", maxLines = 1) })
            }
        }
    }
    Box2 {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("البحث تلقائياً عند لصق الرابط", "گەڕانی خۆکار کاتی لکاندن", "Search automatically on paste"), Modifier.weight(1f))
            Switch(auto, { auto = it; prefs.edit().putBoolean("auto", it).apply() })
        }
    }
    Box2(click = {
        startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
    }) { Text("🔔 " + tr("إعدادات الإشعارات", "ڕێکخستنی ئاگادارکردنەوە", "Notification settings")) }
    Box2(click = {
        if (!updating) {
            updating = true
            Thread {
                val ok = try {
                    Engine.init(applicationContext)
                    YoutubeDL.getInstance().updateYoutubeDL(applicationContext, YoutubeDL.UpdateChannel.STABLE)
                    true
                } catch (e: Exception) { false }
                runOnUiThread {
                    updating = false
                    Toast.makeText(this, if (ok) tr("محرك التحميل محدث", "ئامرازەکە نوێیە", "Engine is up to date")
                        else tr("تعذر التحديث", "نوێنەکرایەوە", "Update failed"), Toast.LENGTH_LONG).show()
                }
            }.start()
        }
    }) {
        Text("🔄 " + tr("تحديث محرك التحميل", "نوێکردنەوەی ئامرازی دابەزاندن", "Update download engine"))
        if (updating) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
    Box2(click = {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "Dovnix https://belal20202.github.io/dovnix-site/")
        startActivity(Intent.createChooser(send, null))
    }) { Text("📤 " + tr("مشاركة التطبيق", "هاوبەشکردنی ئەپ", "Share the app")) }
}
