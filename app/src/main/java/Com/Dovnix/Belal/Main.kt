@file:OptIn(ExperimentalMaterial3Api::class)
package Com.Dovnix.Belal

import android.content.*
import android.net.Uri
import android.os.*
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import org.json.*

class Video(val url: String, val title: String, val img: String, val qualities: List<Int>, val sizes: Map<Int, Long> = emptyMap(), val sec: Int = 0)
val Navy = Color(0xFF050A1F)
val Panel = Color(0xFF131A38)
val Blue = Color(0xFF1677FF)
val Cyan = Color(0xFF2FD4FF)
val Purple = Color(0xFFB34DFF)
val Grad = Brush.horizontalGradient(listOf(Cyan, Blue, Purple))

class Main : ComponentActivity() {
    private var shared by mutableStateOf("")
    private val prefs by lazy { getSharedPreferences("s", MODE_PRIVATE) }
    private var lang by mutableStateOf("")
    private fun tr(ar: String, ku: String, en: String) = when (lang) { "ku" -> ku; "en" -> en; else -> ar }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Store.load(this)
        lang = prefs.getString("lang", "") ?: ""
        take(intent)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        setContent { App() }
    }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); take(i) }
    private fun take(i: Intent?) { if (i?.action == Intent.ACTION_SEND) shared = i.getStringExtra(Intent.EXTRA_TEXT) ?: "" }

    @Composable fun App() {
        var splash by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) { delay(3600); splash = false }
        val font = remember { if (assets.list("")?.contains("font.ttf") == true) FontFamily(Font("font.ttf", assets)) else FontFamily.Default }
        val t = Typography()
        fun TextStyle.f() = copy(fontFamily = font)
        val type = Typography(titleLarge = t.titleLarge.f(), titleMedium = t.titleMedium.f(), bodyLarge = t.bodyLarge.f(),
            bodyMedium = t.bodyMedium.f(), bodySmall = t.bodySmall.f(), labelLarge = t.labelLarge.f(), labelSmall = t.labelSmall.f(), displayMedium = t.displayMedium.f())
        MaterialTheme(darkColorScheme(primary = Color(0xFF7C8CFF), background = Navy, surface = Panel), typography = type) {
            CompositionLocalProvider(LocalLayoutDirection provides if (lang == "en") LayoutDirection.Ltr else LayoutDirection.Rtl) {
                Box(Modifier.fillMaxSize().background(Navy)) {
                    Waves()
                    CompositionLocalProvider(LocalContentColor provides Color.White) {
                        Crossfade(if (splash) 0 else if (lang == "") 1 else 2, animationSpec = tween(600), label = "") {
                            when (it) {
                                0 -> Splash()
                                1 -> Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                                    Brand(200)
                                    Spacer(Modifier.height(32.dp))
                                    listOf("ar" to "العربية", "ku" to "کوردی", "en" to "English").forEach { (k, n) ->
                                        Glow(n, null) { prefs.edit().putString("lang", k).apply(); lang = k }
                                    }
                                }
                                else -> Screens()
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable fun Waves() {
        val t by rememberInfiniteTransition(label = "").animateFloat(-1f, 1f, infiniteRepeatable(tween(6000), RepeatMode.Reverse), label = "")
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            listOf(Triple(Blue, Offset(w * .1f, h * .12f), .9f), Triple(Purple, Offset(w * .95f, h * .38f), .85f),
                Triple(Cyan, Offset(w * .05f, h * .72f), .7f), Triple(Color(0xFFFFB627), Offset(w * .85f, h * .02f), .45f),
                Triple(Color(0xFFD936F5), Offset(w * .8f, h * .95f), .75f)).forEachIndexed { i, (c, o, r) ->
                val at = o + Offset(t * w * .06f * (if (i % 2 == 0) 1 else -1), t * h * .025f)
                drawCircle(Brush.radialGradient(listOf(c.copy(.30f), Color.Transparent), at, w * r), w * r, at)
            }
        }
    }

    @Composable fun Brand(logo: Int) {
        val move = rememberInfiniteTransition(label = "")
        val y by move.animateFloat(-7f, 7f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "")
        Image(painterResource(R.drawable.logo), "Dovnix", Modifier.size(logo.dp).offset(y = y.dp))
        Text(buildAnnotatedString { append("DOVNI"); withStyle(SpanStyle(Purple)) { append("X") } },
            style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
        Text("Download Beyond Limits", color = Color(0xFF9AA3D0))
    }

    @Composable fun Glow(text: String, icon: ImageVector?, click: () -> Unit) {
        val source = remember { MutableInteractionSource() }
        val pressed by source.collectIsPressedAsState()
        val zoom by animateFloatAsState(if (pressed) .94f else 1f, label = "")
        val x by rememberInfiniteTransition(label = "").animateFloat(0f, 1400f,
            infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Reverse), label = "")
        val shine = Brush.linearGradient(listOf(Cyan, Blue, Purple), androidx.compose.ui.geometry.Offset(x - 700f, 0f),
            androidx.compose.ui.geometry.Offset(x, 120f))
        Row(Modifier.padding(6.dp).scale(zoom).fillMaxWidth(.85f).shadow(18.dp, CircleShape, spotColor = Purple).clip(CircleShape)
            .background(shine).clickable(source, null, onClick = click).padding(16.dp), Arrangement.Center, Alignment.CenterVertically) {
            Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (icon != null) { Spacer(Modifier.width(10.dp)); Icon(icon, null) }
        }
    }

    @Composable fun Box2(mod: Modifier = Modifier.fillMaxWidth(), click: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
        Column(mod.clip(RoundedCornerShape(22.dp)).background(Panel.copy(.92f)).border(1.dp, Color.White.copy(.14f), RoundedCornerShape(22.dp))
            .then(if (click != null) Modifier.clickable(onClick = click) else Modifier).padding(14.dp).animateContentSize(),
            Arrangement.spacedBy(8.dp), content = content)
    }

    @Composable fun Screens() {
        var link by remember { mutableStateOf("") }
        var video by remember { mutableStateOf<Video?>(null) }
        var busy by remember { mutableStateOf(false) }
        var msg by remember { mutableStateOf("") }
        var json by remember { mutableStateOf(Store.json()) }
        var play by remember { mutableStateOf<Uri?>(null) }
        var wifi by remember { mutableStateOf(prefs.getBoolean("wifi", false)) }
        val scope = rememberCoroutineScope()
        val pager = rememberPagerState { 3 }
        fun go(i: Int) { scope.launch { pager.animateScrollToPage(i) } }
        LaunchedEffect(Unit) { while (true) { json = Store.json(); delay(700) } }
        LaunchedEffect(shared) { if (shared != "") { link = Regex("https?://\\S+").find(shared)?.value ?: shared; go(0); shared = "" } }
        var watch by remember { mutableStateOf<String?>(null) }
        var policy by remember { mutableStateOf(false) }
        var audioOnly by remember { mutableStateOf(false) }
        BackHandler(pager.currentPage != 0) { go(0) }

        fun fetch() {
            val u = Regex("https?://\\S+").find(link)?.value
            val host = u?.let { Uri.parse(it).host } ?: ""
            if (u == null || !Regex("(^|\\.)(youtube\\.com|youtu\\.be|facebook\\.com|fb\\.watch|instagram\\.com|tiktok\\.com|x\\.com|twitter\\.com)$").containsMatchIn(host)) {
                msg = tr("أدخل رابطاً مدعوماً", "بەستەرێکی پشتگیریکراو دابنێ", "Enter a supported link"); return
            }
            busy = true; msg = ""
            scope.launch {
                try {
                    val v = withContext(Dispatchers.IO) { Engine.init(applicationContext); YoutubeDL.getInstance().getInfo(u) }
                    val all = v.formats.orEmpty().filter { it.vcodec != "none" && it.height > 0 }
                    val best = all.filter { it.vcodec?.startsWith("avc") != false }.ifEmpty { all }
                    val list = best.map { if (it.width > 0) minOf(it.width, it.height) else it.height }.distinct().sortedDescending()
                    val sizes = best.groupBy { if (it.width > 0) minOf(it.width, it.height) else it.height }
                        .mapValues { e -> e.value.maxOf { maxOf(it.fileSize, it.fileSizeApproximate) } }
                    video = Video(u, v.title ?: "", v.thumbnail ?: "", list, sizes, v.duration)
                } catch (e: Exception) {
                    msg = tr("تعذر جلب الفيديو. تحقق من الرابط والإنترنت، وقد يكون خاصاً.", "نەتوانرا ڤیدیۆکە بهێنرێت.", "Could not fetch. Check the link and internet; it may be private.")
                }
                busy = false
            }
        }

        val tabs = listOf(
            Icons.Rounded.Home to tr("الرئيسية", "سەرەکی", "Home"),
            Icons.Rounded.Download to tr("تحميلاتي", "دابەزاندنەکانم", "Downloads"),
            Icons.Rounded.Settings to tr("الإعدادات", "ڕێکخستن", "Settings"))
        Scaffold(containerColor = Color.Transparent, contentColor = Color.White, bottomBar = { Dock(tabs, pager.currentPage) { go(it) } }) { pad ->
            HorizontalPager(pager, Modifier.fillMaxSize().padding(pad)) { page ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) {
            when (page) {
                0 -> {
                    Title("Dovnix")
                    Text(tr("لتحميل الفيديوهات\nوالصوتيات من مختلف المنصات", "بۆ دابەزاندنی ڤیدیۆ و دەنگ\nلە سەکۆکانەوە", "Download videos and audio\nfrom your platforms"), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Hero()
                    TextField(link, { link = it }, Modifier.fillMaxWidth().border(1.dp, Purple.copy(.6f), RoundedCornerShape(22.dp)), singleLine = true, shape = RoundedCornerShape(22.dp),
                        placeholder = { Text(tr("أدخل رابط الفيديو هنا ...", "بەستەر لێرە دابنێ ...", "Paste link here ...")) },
                        leadingIcon = { Icon(Icons.Rounded.Link, null) },
                        trailingIcon = { IconButton({ link = getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text?.toString() ?: "" }) { Icon(Icons.Rounded.ContentPaste, "paste") } },
                        colors = TextFieldDefaults.colors(focusedContainerColor = Panel, unfocusedContainerColor = Panel, focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent))
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                        FilledTonalButton({
                            link = getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text?.toString() ?: ""; msg = ""
                        }, Modifier.weight(1f)) { Icon(Icons.Rounded.ContentPaste, null); Spacer(Modifier.width(6.dp)); Text(tr("لصق الرابط", "لکاندن", "Paste link")) }
                        OutlinedButton({ link = ""; msg = "" }, Modifier.weight(1f), enabled = link != "") {
                            Icon(Icons.Rounded.Delete, null); Spacer(Modifier.width(6.dp)); Text(tr("مسح الرابط", "سڕینەوە", "Clear link")) }
                    }
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                        listOf(Triple(false, tr("الفيديو", "ڤیدیۆ", "Video"), Blue), Triple(true, tr("الصوت فقط", "تەنها دەنگ", "Audio only"), Purple)).forEach { (a, n, c) ->
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(Brush.verticalGradient(listOf(c, c.copy(.55f))))
                                .clickable { audioOnly = a; if (!busy) fetch() }.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(if (a) Icons.Rounded.MusicNote else Icons.Rounded.Videocam, null, Modifier.size(32.dp)); Text(n, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (msg != "") Text(msg, color = Color(0xFFFF8A9B), textAlign = TextAlign.Center)
                    Platforms()
                }
                1 -> Library(json, { watch = it }, { play = it }) { json = Store.json() }
                else -> {
                    Title(tr("الإعدادات", "ڕێکخستنەکان", "Settings"))
                    Box2 {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("التحميل عبر Wi-Fi فقط", "تەنها بە Wi-Fi", "Wi-Fi only"), Modifier.weight(1f))
                            Switch(wifi, { wifi = it; prefs.edit().putBoolean("wifi", it).apply() })
                        }
                    }
                    Box2(click = { policy = true }) { Text("🔒 " + tr("سياسة الخصوصية", "سیاسەتی تایبەتێتی", "Privacy Policy")) }
                    Text("Dovnix 1.4")
                }
            }
                }
            }
        }
        video?.let { v ->
            Full(tr("اختيار الجودة", "هەڵبژاردنی کوالێتی", "Choose quality"), { video = null }) {
                Quality(v, audioOnly) { q ->
                    val id = Store.add(v.url, audioOnly, q)
                    Store.set(id, "name", v.title); Store.set(id, "img", v.img)
                    send("add", id); video = null; link = ""; watch = id
                }
            }
        }
        watch?.let { id -> Full(tr("جاري التحميل", "دادەبەزێت", "Downloading"), { watch = null; go(1) }) { Progress(id, json) } }
        if (policy) Full(tr("سياسة الخصوصية", "سیاسەتی تایبەتێتی", "Privacy Policy"), { policy = false }) {
            Icon(Icons.Rounded.Shield, null, Modifier.size(120.dp), Blue)
            Policy()
            Glow(tr("موافق", "ڕازیم", "OK"), null) { policy = false }
        }
        play?.let { u -> Player(u) { play = null } }
    }

    @Composable fun Policy() {
        Text(tr("سياسة الخصوصية", "سیاسەتی تایبەتێتی", "Privacy Policy"), style = MaterialTheme.typography.titleLarge)
        Text(tr("تاريخ السريان: 27 كانون الأول 2026", "بەرواری کارپێکردن: 2026/12/27", "Effective: 27 December 2026"))
        listOf(
            tr("البيانات التي نجمعها", "ئەو زانیاریانەی کۆیان دەکەینەوە", "Data we collect") to tr("لا يجمع المطور أي بيانات شخصية. لا حسابات ولا إعلانات ولا أدوات تحليل أو تتبع.", "گەشەپێدەر هیچ زانیارییەکی کەسی کۆناکاتەوە. هەژمار و ڕیکلام و شوێنکەوتن نییە.", "The developer collects no personal data. No accounts, ads, analytics or tracking."),
            tr("البيانات على جهازك", "زانیاری سەر ئامێرەکەت", "Data on your device") to tr("الروابط وسجل التحميل واللغة والإعدادات تُحفظ محلياً. يمكنك مسح السجل من الإعدادات، وحذف التطبيق يمسحها.", "بەستەر و مێژوو و ڕێکخستنەکان تەنها لەسەر ئامێرەکەتن و دەتوانیت بیانسڕیتەوە.", "Links, history, language and settings are stored locally. Clear history in Settings; uninstalling removes them."),
            tr("خدمات الطرف الثالث", "خزمەتگوزاری لایەنی سێیەم", "Third parties") to tr("عند المعاينة أو التحميل يتصل جهازك مباشرة بالمنصة المختارة، التي قد تستلم عنوان IP وفق سياستها. ويتصل بخادم تحديث أداة التحميل.", "کاتی دابەزاندن ئامێرەکەت ڕاستەوخۆ پەیوەندی بە سەکۆکەوە دەکات، کە لەوانەیە ناونیشانی IP وەربگرێت. هەروەها بە ڕاژەی نوێکردنەوە.", "Previewing or downloading connects your device directly to that platform, which may receive your IP address under its own policy. The app also contacts the download engine’s update server."),
            tr("الأذونات", "مۆڵەتەکان", "Permissions") to tr("الإنترنت وحالة الشبكة للتحميل، والإشعارات لعرض التقدم، والخدمة الأمامية لإكمال التحميل. تُحفظ الملفات في Download/Dovnix.", "ئینتەرنێت و باری تۆڕ و ئاگادارکردنەوە و کارکردن لە پاشبنەما. فایلەکان لە Download/Dovnix.", "Internet and network state to download, notifications for progress, a foreground service to finish downloads. Files are saved in Download/Dovnix."),
            tr("الأطفال", "منداڵان", "Children") to tr("التطبيق غير موجه للأطفال دون 13 عاماً.", "ئەپەکە بۆ منداڵانی خوار ١٣ ساڵ نییە.", "The app is not directed to children under 13."),
            tr("حقوق المحتوى", "مافی ناوەڕۆک", "Content rights") to tr("حمّل فقط ما تملكه أو لديك إذن به، والتزم بشروط المنصات.", "تەنها ئەوە دابەزێنە کە مۆڵەتت هەیە.", "Only download content you own or have permission to save, and follow platform terms."),
            tr("التغييرات", "گۆڕانکاری", "Changes") to tr("أي تحديث لهذه السياسة يظهر في هذه الصفحة بتاريخ جديد.", "هەر نوێکردنەوەیەک لێرە دەردەکەوێت.", "Updates appear on this page with a new date.")
        ).forEach { (h, body) -> Box2 { Text(h, fontWeight = FontWeight.Bold, color = Cyan); Text(body) } }
    }

    @Composable fun Dock(tabs: List<Pair<ImageVector, String>>, selected: Int, pick: (Int) -> Unit) {
        Row(Modifier.navigationBarsPadding().padding(12.dp).fillMaxWidth().shadow(20.dp, CircleShape, spotColor = Blue)
            .clip(CircleShape).background(Panel).padding(6.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
            tabs.forEachIndexed { i, (icon, name) ->
                val on = i == selected
                val w by animateFloatAsState(if (on) 2.2f else 1f, spring(dampingRatio = .6f), label = "")
                Row(Modifier.weight(w).clip(CircleShape).background(if (on) Grad else SolidColor(Color.Transparent))
                    .clickable { pick(i) }.padding(vertical = 13.dp), Arrangement.Center, Alignment.CenterVertically) {
                    Icon(icon, name)
                    if (on) { Spacer(Modifier.width(6.dp)); Text(name, maxLines = 1, style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }

    @Composable fun Title(t: String) {
        Text(t, style = MaterialTheme.typography.displayMedium.copy(brush = Brush.horizontalGradient(listOf(Color.White, Purple, Cyan))),
            fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
    }

    @Composable fun Full(title: String, close: () -> Unit, body: @Composable ColumnScope.() -> Unit) {
        Dialog(close, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
            CompositionLocalProvider(LocalContentColor provides Color.White, LocalLayoutDirection provides if (lang == "en") LayoutDirection.Ltr else LayoutDirection.Rtl) {
                Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Navy, Color(0xFF120A33)))).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(close) { Icon(Icons.Rounded.Close, "close") }
                        Text(title, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(48.dp))
                    }
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally, body)
                }
            }
        }
    }

    @Composable fun Bars() {
        val t by rememberInfiniteTransition(label = "").animateFloat(0f, 6.283f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "")
        Canvas(Modifier.fillMaxWidth().height(60.dp)) {
            val w = size.width / 40
            for (i in 0 until 40) {
                val h = size.height * (.2f + .8f * kotlin.math.abs(kotlin.math.sin(t + i * .55f) * kotlin.math.cos(i * .21f)))
                drawRect(if (i % 2 == 0) Purple else Blue, Offset(i * w, size.height - h), androidx.compose.ui.geometry.Size(w * .6f, h))
            }
        }
    }

    private val platforms = listOf(Triple("youtube", "يوتيوب", Color(0xFFFF4D4D)), Triple("facebook", "فيسبوك", Color(0xFF4C9BFF)),
        Triple("instagram", "انستغرام", Color(0xFFF062A6)), Triple("tiktok", "تيك توك", Color(0xFF2FF3E0)), Triple("x", "تويتر X", Color.White))

    @Composable fun Chip(p: Triple<String, String, Color>, mod: Modifier) {
        val name = if (lang == "en") p.first.replaceFirstChar { it.uppercase() } else p.second
        val logos = remember { assets.list("logos").orEmpty() }
        Column(mod.clip(RoundedCornerShape(16.dp)).background(Panel).border(1.dp, p.third.copy(.5f), RoundedCornerShape(16.dp)).padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            if ("${p.first}.png" in logos) AsyncImage("file:///android_asset/logos/${p.first}.png", null, Modifier.size(34.dp))
            Text(name, color = p.third, fontWeight = FontWeight.Black, maxLines = 1)
        }
    }

    @Composable fun Platforms() {
        platforms.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { row.forEach { Chip(it, Modifier.weight(1f)) } }
        }
    }

    @Composable fun Hero() {
        val y by rememberInfiniteTransition(label = "").animateFloat(-6f, 6f, infiniteRepeatable(tween(1500), RepeatMode.Reverse), label = "")
        Box(Modifier.fillMaxWidth().height(170.dp).background(Brush.radialGradient(listOf(Purple.copy(.45f), Color.Transparent))), Alignment.Center) {
            Icon(Icons.Rounded.Movie, null, Modifier.size(140.dp).offset(y = y.dp), Color(0xFFB9C4FF))
            Icon(Icons.Rounded.Headphones, null, Modifier.align(Alignment.CenterEnd).size(72.dp).offset(y = (-y).dp), Purple)
            Image(painterResource(R.drawable.logo), null, Modifier.align(Alignment.CenterStart).size(90.dp).offset(y = (-y).dp))
            Icon(Icons.Rounded.DownloadForOffline, null, Modifier.align(Alignment.BottomCenter).offset(x = 60.dp).size(56.dp), Cyan)
        }
    }

    @Composable fun Splash() {
        val y by rememberInfiniteTransition(label = "").animateFloat(-9f, 9f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "")
        val enter = remember { Animatable(.2f) }
        LaunchedEffect(Unit) { enter.animateTo(1f, spring(dampingRatio = .45f, stiffness = 110f)) }
        Column(Modifier.fillMaxSize().padding(20.dp), Arrangement.SpaceEvenly, Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().offset(y = y.dp), Arrangement.SpaceEvenly) { platforms.take(3).forEach { Chip(it, Modifier) } }
            Row(Modifier.fillMaxWidth().offset(y = (-y).dp), Arrangement.SpaceBetween) { platforms.drop(3).forEach { Chip(it, Modifier) } }
            Image(painterResource(R.drawable.logo), null, Modifier.size(210.dp).scale(enter.value).offset(y = y.dp))
            Title("Dovnix")
            Text("تحميل سريع .. بدون حدود", fontWeight = FontWeight.Bold)
            CircularProgressIndicator(color = Purple, trackColor = Blue)
            Text("جاري التحميل ...")
            val ruqaa = remember { if (assets.list("")?.contains("ruqaa.ttf") == true) FontFamily(Font("ruqaa.ttf", assets)) else FontFamily.Serif }
            Text("صُنع بكل حب في أرض الرافدين", textAlign = TextAlign.Center, style = TextStyle(fontFamily = ruqaa, fontSize = 24.sp,
                brush = Brush.horizontalGradient(listOf(Color(0xFFFFC845), Color(0xFFFF7AD9), Purple, Cyan))))
            Bars()
        }
    }

    private fun mb(n: Long) = if (n > 0) String.format(java.util.Locale.US, "%.1f MB", n / 1048576.0) else ""

    @Composable fun Quality(v: Video, audio: Boolean, start: (Int) -> Unit) {
        val list = v.qualities.ifEmpty { listOf(1080) }
        var q by remember { mutableIntStateOf(list.first()) }
        Box(Modifier.clip(RoundedCornerShape(20.dp)), Alignment.Center) {
            AsyncImage(v.img, null, Modifier.fillMaxWidth().height(200.dp), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            Icon(Icons.Rounded.PlayCircle, null, Modifier.size(64.dp))
            Text("%d:%02d".format(v.sec / 60, v.sec % 60), Modifier.align(Alignment.BottomEnd).padding(8.dp).background(Color.Black.copy(.7f)).padding(4.dp))
        }
        Text(v.title, Modifier.fillMaxWidth(), maxLines = 2, fontWeight = FontWeight.Bold)
        if (audio) Box2 { Text("🎵 MP3") } else list.forEach { h ->
            val label = when { h >= 2160 -> "4K"; h >= 1440 -> "HD"; h >= 1080 -> "Full HD"; h >= 720 -> "HD"; h >= 480 -> "SD"; else -> "" }
            Row(Modifier.fillMaxWidth().clip(CircleShape).background(if (q == h) Purple.copy(.25f) else Panel).clickable { q = h }.padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("${h}p  $label", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Text(mb(v.sizes[h] ?: 0L), style = MaterialTheme.typography.bodySmall)
                RadioButton(q == h, { q = h }, colors = RadioButtonDefaults.colors(selectedColor = Purple))
            }
        }
        Glow(tr("بدء التحميل", "دەست پێ بکە", "Start download"), Icons.Rounded.Download) { start(if (audio) 0 else q) }
    }

    private fun status(s: String) = when (s) {
        "run" -> tr("جاري التحميل", "دادەبەزێت", "Downloading")
        "wait" -> tr("جارٍ التحضير", "ئامادە دەکرێت", "Preparing")
        "pause" -> tr("متوقف", "وەستاوە", "Paused")
        "done" -> tr("اكتمل", "تەواو بوو", "Done")
        else -> tr("فشل التحميل", "سەرکەوتوو نەبوو", "Failed")
    }

    @Composable fun Progress(id: String, json: String) {
        val a = JSONArray(json)
        val x = (0 until a.length()).map { a.getJSONObject(it) }.find { it.getString("id") == id } ?: return
        val state = x.getString("state")
        val p by animateFloatAsState(x.getInt("pct") / 100f, tween(700), label = "")
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(220.dp), Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val line = Stroke(14.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(Panel, size.minDimension / 2, style = line)
                drawArc(Brush.sweepGradient(listOf(Purple, Cyan, Purple)), -90f, 360f * p, false, style = line)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Download, null, Modifier.size(40.dp))
                Text("${x.getInt("pct")}%", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Black)
            }
        }
        Text(x.getString("name"), textAlign = TextAlign.Center, maxLines = 3)
        Text(status(state))
        Bars()
        when (state) {
            "run", "wait" -> Glow(tr("إيقاف مؤقت", "وەستان", "Pause"), Icons.Rounded.Pause) { send("pause", id) }
            "pause", "error" -> Glow(tr("استئناف", "بەردەوامبوون", "Resume"), Icons.Rounded.PlayArrow) { send("resume", id) }
        }
        if (state != "done") TextButton({ send("cancel", id) }) { Text(tr("إلغاء", "هەڵوەشاندنەوە", "Cancel")) }
    }

    @Composable fun Library(json: String, watch: (String) -> Unit, play: (Uri) -> Unit, refresh: () -> Unit) {
        var filter by remember { mutableIntStateOf(0) }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(tr("تحميلاتي", "دابەزاندنەکانم", "My downloads"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            IconButton({ Store.clear(); refresh() }) { Icon(Icons.Rounded.Delete, "clear") }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            listOf(tr("الكل", "هەموو", "All"), tr("فيديو", "ڤیدیۆ", "Video"), tr("صوت", "دەنگ", "Audio")).forEachIndexed { i, n ->
                Text(n, Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (filter == i) Purple else Panel).clickable { filter = i }.padding(10.dp), textAlign = TextAlign.Center)
            }
        }
        val a = JSONArray(json)
        val items = (a.length() - 1 downTo 0).map { a.getJSONObject(it) }.filter {
            it.getString("state") != "cancel" && (filter == 0 || it.getBoolean("audio") == (filter == 2))
        }
        if (items.isEmpty()) Text(tr("لا توجد تحميلات بعد", "هێشتا هیچ نییە", "No downloads yet"))
        items.forEach { x ->
            val id = x.getString("id")
            val done = x.getString("state") == "done"
            Row(Modifier.fillMaxWidth().clickable { if (!done) watch(id) }, verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(x.optString("img"), null, Modifier.size(84.dp, 62.dp).clip(RoundedCornerShape(12.dp)).background(Panel), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(x.getString("name"), maxLines = 1, fontWeight = FontWeight.Bold)
                    Text(if (done) mb(x.optLong("size")) else status(x.getString("state")) + " · ${x.getInt("pct")}%", style = MaterialTheme.typography.bodySmall)
                    Text(java.text.SimpleDateFormat("yyyy/MM/dd", java.util.Locale.US).format(java.util.Date(id.toLong())), style = MaterialTheme.typography.bodySmall)
                }
                if (done) {
                    val u = Uri.parse(x.getString("uri"))
                    IconButton({ play(u) }) { Icon(Icons.Rounded.PlayCircle, "play") }
                    IconButton({ startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType(contentResolver.getType(u) ?: "*/*")
                        .putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null)) }) { Icon(Icons.Rounded.Share, "share") }
                }
                IconButton({ if (!done) send("cancel", id); Store.remove(id); refresh() }) { Icon(Icons.Rounded.Close, "remove") }
            }
        }
    }

    @Composable fun Player(u: Uri, close: () -> Unit) {
        val audio = remember(u) { contentResolver.getType(u)?.startsWith("audio") == true }
        var view by remember { mutableStateOf<VideoView?>(null) }
        var playing by remember { mutableStateOf(true) }
        var pos by remember { mutableIntStateOf(0) }
        var dur by remember { mutableIntStateOf(0) }
        var ratio by remember { mutableFloatStateOf(16f / 9f) }
        var failed by remember { mutableStateOf(false) }
        LaunchedEffect(u) { while (true) { view?.let { pos = it.currentPosition; playing = it.isPlaying }; delay(300) } }
        DisposableEffect(u) { onDispose { view?.stopPlayback() } }
        fun time(ms: Int) = "%d:%02d".format(ms / 60000, ms / 1000 % 60)
        Dialog(close, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
            CompositionLocalProvider(LocalContentColor provides Color.White, LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(Modifier.fillMaxSize().background(Navy).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(close, Modifier.align(Alignment.Start)) { Icon(Icons.Rounded.Close, "close") }
                    Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                        AndroidView({ c -> VideoView(c).apply {
                            setOnPreparedListener { mp ->
                                dur = mp.duration
                                if (mp.videoHeight > 0) ratio = mp.videoWidth.toFloat() / mp.videoHeight
                                start()
                            }
                            setOnErrorListener { _, _, _ -> failed = true; true }
                            setOnCompletionListener { playing = false }
                            setVideoURI(u); view = this
                        } }, if (audio) Modifier.size(1.dp) else Modifier.aspectRatio(ratio))
                        if (audio) Box(Modifier.size(220.dp).shadow(30.dp, CircleShape, spotColor = Purple).clip(CircleShape).background(Grad), Alignment.Center) {
                            Icon(Icons.Rounded.MusicNote, "audio", Modifier.size(110.dp))
                        }
                        if (failed) Text(tr("تعذر تشغيل الملف", "پەخش نەکرا", "Cannot play this file"), Modifier.background(Navy).padding(12.dp))
                    }
                    if (audio) Bars()
                    Slider(pos.toFloat(), { pos = it.toInt(); view?.seekTo(pos) }, valueRange = 0f..dur.coerceAtLeast(1).toFloat(),
                        colors = SliderDefaults.colors(thumbColor = Cyan, activeTrackColor = Purple))
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text(time(pos)); Text(time(dur)) }
                    Row(Modifier.padding(bottom = 16.dp), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
                        IconButton({ view?.let { it.seekTo((it.currentPosition - 10000).coerceAtLeast(0)) } }) { Icon(Icons.Rounded.Replay10, "back") }
                        Box(Modifier.size(70.dp).clip(CircleShape).background(Grad).clickable {
                            view?.let { if (it.isPlaying) it.pause() else it.start(); playing = it.isPlaying }
                        }, Alignment.Center) { Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "play", Modifier.size(40.dp)) }
                        IconButton({ view?.let { it.seekTo(it.currentPosition + 10000) } }) { Icon(Icons.Rounded.Forward10, "forward") }
                    }
                }
            }
        }
    }

    private fun send(a: String, id: String) { startForegroundService(Intent(this, Dl::class.java).setAction(a).putExtra("id", id)) }
}
