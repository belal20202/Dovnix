package Com.Dovnix.Belal

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

@Composable fun Main.PrivacyPolicy(lang: String) {
    fun tr(ar: String, ku: String, en: String) = when (lang) { "ku" -> ku; "en" -> en; else -> ar }
    Text(tr("سياسة خصوصية Dovnix", "سیاسەتی تایبەتێتی Dovnix", "Dovnix Privacy Policy"), style = MaterialTheme.typography.titleLarge)
    Text(tr("تاريخ تعديل السياسة: 29 كانون الأول 2026", "بەرواری دەستکاری سیاسەت: 2026/12/29", "Last updated: 29 December 2026"))
    listOf(
        tr("البيانات التي نجمعها", "ئەو زانیاریانەی کۆیان دەکەینەوە", "Data we collect") to tr("لا يجمع المطور أي بيانات شخصية ولا يبيعها. لا يوجد حساب ولا إعلانات ولا أدوات تحليل أو تتبع.", "گەشەپێدەر هیچ زانیارییەکی کەسی کۆناکاتەوە و نایفرۆشێت. هەژمار و ڕیکلام و شوێنکەوتن نییە.", "The developer does not collect or sell personal data. There are no accounts, ads, analytics or tracking."),
        tr("البيانات على جهازك", "زانیاری سەر ئامێرەکەت", "Data on your device") to tr("الروابط وسجل التحميل واللغة والإعدادات تُحفظ على جهازك فقط. يمكنك مسح السجل من قسم تحميلاتي، وحذف التطبيق يمسح هذه البيانات.", "بەستەر و مێژوو و زمان و ڕێکخستنەکان تەنها لەسەر ئامێرەکەتن. دەتوانیت مێژوو بسڕیتەوە، و سڕینەوەی ئەپەکە ئەم زانیاریانە دەسڕێتەوە.", "Links, history, language and settings stay on your device. You can clear history in Downloads; uninstalling removes this data."),
        tr("الحافظة والمشاركة", "کلیپبۆرد و هاوبەشکردن", "Clipboard and sharing") to tr("يقرأ التطبيق الحافظة فقط عند ضغطك زر اللصق، ويستلم الرابط الذي تشاركه معه.", "ئەپەکە تەنها کاتی داگرتنی دوگمەی لکاندن کلیپبۆرد دەخوێنێتەوە، و ئەو بەستەرە وەردەگرێت کە هاوبەشی دەکەیت.", "The app reads the clipboard only when you tap Paste, and receives links you share to it."),
        tr("الاتصال بالإنترنت", "پەیوەندی ئینتەرنێت", "Internet connections") to tr("بمجرد وضع رابط مدعوم يتصل جهازك بالمنصة لجلب المعلومات والصورة المصغرة، ثم للتحميل عند طلبك. قد تستلم المنصة عنوان IP وفق سياستها. ويتصل التطبيق بخادم تحديث أداة التحميل.", "هەر کە بەستەرێکی پشتگیریکراو دادەنێیت ئامێرەکەت پەیوەندی بە سەکۆکەوە دەکات بۆ زانیاری و وێنە، پاشان بۆ دابەزاندن. سەکۆکە لەوانەیە ناونیشانی IP وەربگرێت. ئەپەکە پەیوەندی بە ڕاژەی نوێکردنەوەش دەکات.", "As soon as a supported link is entered, your device contacts that platform to get details and a thumbnail, then downloads when you ask. The platform may receive your IP address under its own policy. The app also contacts the download engine’s update server."),
        tr("الأذونات", "مۆڵەتەکان", "Permissions") to tr("الإنترنت وحالة الشبكة للتحميل، والإشعارات لعرض التقدم، والعمل في الخلفية لإكمال التحميل.", "ئینتەرنێت و باری تۆڕ بۆ دابەزاندن، ئاگادارکردنەوە بۆ پێشکەوتن، و کارکردن لە پاشبنەما.", "Internet and network state to download, notifications for progress, and background work to finish downloads."),
        tr("الملفات المحملة", "فایلە دابەزێنراوەکان", "Downloaded files") to tr("تُحفظ في Download/Dovnix وتبقى على جهازك حتى بعد حذف التطبيق، ويمكنك حذفها متى شئت.", "لە Download/Dovnix پاشەکەوت دەکرێن و دوای سڕینەوەی ئەپەکەش دەمێننەوە.", "Saved in Download/Dovnix. They remain after uninstalling until you delete them."),
        tr("الأطفال", "منداڵان", "Children") to tr("التطبيق غير موجه للأطفال دون 13 عاماً.", "ئەپەکە بۆ منداڵانی خوار ١٣ ساڵ نییە.", "The app is not directed to children under 13."),
        tr("حقوق المحتوى", "مافی ناوەڕۆک", "Content rights") to tr("حمّل فقط ما تملكه أو لديك إذن به، والتزم بشروط المنصات.", "تەنها ئەوە دابەزێنە کە مۆڵەتت هەیە، و پابەندی مەرجی سەکۆکان بە.", "Only download content you own or have permission to save, and follow platform terms."),
        tr("التغييرات", "گۆڕانکاری", "Changes") to tr("أي تعديل على هذه السياسة يظهر هنا مع تاريخ التعديل الجديد.", "هەر دەستکارییەک لێرە بە بەرواری نوێ دەردەکەوێت.", "Any change appears here with a new update date.")
    ).forEach { (title, body) -> Box2 { Text(title, fontWeight = FontWeight.Bold, color = Color(0xFF2FD4FF)); Text(body) } }
}
