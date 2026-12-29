package Com.Dovnix.Belal

import android.content.Intent
import android.content.SharedPreferences
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable fun Main.MoreSettings(lang: String, prefs: SharedPreferences) {
    fun tr(ar: String, ku: String, en: String) = when (lang) { "ku" -> ku; "en" -> en; else -> ar }
    var auto by remember { mutableStateOf(prefs.getBoolean("auto", true)) }
    var sound by remember { mutableStateOf(prefs.getBoolean("sound", true)) }

    Box2 {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("🔊 صوت عند اكتمال التحميل", "🔊 دەنگ کاتی تەواوبوون", "🔊 Sound when a download finishes"), Modifier.weight(1f))
            Switch(sound, { sound = it; prefs.edit().putBoolean("sound", it).apply(); if (it) Thread { Chime.play(this@MoreSettings) }.start() })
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
        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "Dovnix https://belal20202.github.io/dovnix-site/")
        startActivity(Intent.createChooser(send, null))
    }) { Text("📤 " + tr("مشاركة التطبيق", "هاوبەشکردنی ئەپ", "Share the app")) }
}
