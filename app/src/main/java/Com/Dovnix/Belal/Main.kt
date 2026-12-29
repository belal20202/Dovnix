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
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import org.json.*

class Video(val url: String, val title: String, val img: String, val qualities: List<Int>, val sec: Int = 0)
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
        jobs.launch { try { Engine.init(applicationContext) } catch (_: Exception) {} }
        lang = when (resources.configuration.locales[0].language) { "ar" -> "ar"; "ku", "ckb" -> "ku"; else -> "en" }
        prefs.edit().putString("lang", lang).apply()
        take(intent)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        setContent { App() }
    }
    private val jobs = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cache = HashMap<String, Deferred<Video>>()
    private fun supported(text: String): String? {
        val u = Regex("https?://\\S+").find(text)?.value ?: return null
        val host = Uri.parse(u).host ?: ""
        if ('\\' in u || Uri.parse(u).userInfo != null) return null
        return u.takeIf { Regex("(^|\\.)(youtube\\.com|youtu\\.be|facebook\\.com|fb\\.watch|instagram\\.com|tiktok\\.com|x\\.com|twitter\\.com)$").containsMatchIn(host) }
    }
    private fun info(u: String): Deferred<Video> = cache[u]?.takeUnless { it.isCancelled } ?: jobs.async {
        Engine.init(applicationContext)
        val v = YoutubeDL.getInstance().getInfo(YoutubeDLRequest(u).apply { addOption("--no-playlist") })
        val all = v.formats.orEmpty().filter { it.vcodec != "none" && it.height > 0 }
        val best = all.filter { it.vcodec?.let { c -> c.startsWith("avc") || c.startsWith("h264") } != false }.ifEmpty { all }
        val list = best.map { if (it.width > 0) minOf(it.width, it.height) else it.height }.distinct().sortedDescending()
        Video(u, v.title ?: "", v.thumbnail ?: "", list, v.duration)
    }.also { cache[u] = it }

    override fun onNewIntent(i: Intent) { super.onNewIntent(i); take(i) }
    private fun take(i: Intent?) { if (i?.action == Intent.ACTION_SEND) shared = i.getStringExtra(Intent.EXTRA_TEXT) ?: "" }

    @Composable fun App() {
        var splash by remember { mutableStateOf(true) }
        LaunchedEffect(Unit) { delay(9000); splash = false }
        val font = remember { if (assets.list("")?.contains("font.ttf") == true) FontFamily(Font("font.ttf", assets)) else FontFamily.Default }
        val t = Typography()
        fun TextStyle.f() = copy(fontFamily = font)
        val type = Typography(titleLarge = t.titleLarge.f(), titleMedium = t.titleMedium.f(), bodyLarge = t.bodyLarge.f(),
            bodyMedium = t.bodyMedium.f(), bodySmall = t.bodySmall.f(), headlineSmall = t.headlineSmall.f(), labelLarge = t.labelLarge.f(), labelSmall = t.labelSmall.f(), displayMedium = t.displayMedium.f())
        MaterialTheme(darkColorScheme(primary = Color(0xFF7C8CFF), background = Navy, surface = Panel), typography = type) {
            CompositionLocalProvider(LocalLayoutDirection provides if (lang == "en") LayoutDirection.Ltr else LayoutDirection.Rtl) {
                Box(Modifier.fillMaxSize().background(Navy)) {
                    Waves()
                    CompositionLocalProvider(LocalContentColor provides Color.White) {
                        Crossfade(if (splash) 0 else 1, animationSpec = tween(600), label = "") {
                            if (it == 0) Splash() else Screens()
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
        Wordmark("DOVNI", "X")
        Text("حمّل بلا حدود", color = Color(0xFF9AA3D0))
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
        var policy by remember { mutableStateOf(false) }
        var audioOnly by remember { mutableStateOf(false) }
        BackHandler(pager.currentPage != 0) { go(0) }

        fun fetch() {
            val u = supported(link) ?: run { msg = tr("أدخل رابطاً مدعوماً", "بەستەرێکی پشتگیریکراو دابنێ", "Enter a supported link"); return }
            busy = true; msg = ""
            scope.launch {
                try { video = info(u).await() }
                catch (e: Exception) { msg = tr("تعذر جلب الفيديو. تحقق من الرابط والإنترنت، وقد يكون خاصاً.", "نەتوانرا ڤیدیۆکە بهێنرێت.", "Could not fetch. Check the link and internet; it may be private.") }
                busy = false
            }
        }
        LaunchedEffect(link) { if (prefs.getBoolean("auto", true)) supported(link)?.let { delay(400); info(it) } }

        val tabs = listOf(
            Icons.Rounded.Home to tr("الرئيسية", "سەرەکی", "Home"),
            Icons.Rounded.Download to tr("تحميلاتي", "دابەزاندنەکانم", "Downloads"),
            Icons.Rounded.Settings to tr("الإعدادات", "ڕێکخستن", "Settings"))
        LaunchedEffect(pager.currentPage, json) { if (pager.currentPage == 1) Store.seen() }
        Scaffold(containerColor = Color.Transparent, contentColor = Color.White, bottomBar = {
            val all = JSONArray(json)
            Dock(tabs, pager.currentPage, (0 until all.length()).count { all.getJSONObject(it).optBoolean("new") }) { go(it) }
        }) { pad ->
            HorizontalPager(pager, Modifier.fillMaxSize().padding(pad)) { page ->
                Column(Modifier.fillMaxSize().then(if (page == 0) Modifier else Modifier.verticalScroll(rememberScrollState()))
                    .padding(horizontal = 16.dp, vertical = if (page == 0) 6.dp else 16.dp),
                    Arrangement.spacedBy(if (page == 0) 7.dp else 14.dp), Alignment.CenterHorizontally) {
            when (page) {
                0 -> {
                    Title("Dovnix")
                    Text(tr("لتحميل الفيديوهات\nوالصوتيات من مختلف المنصات", "بۆ دابەزاندنی ڤیدیۆ و دەنگ\nلە سەکۆکانەوە", "Download videos and audio\nfrom your platforms"), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Hero(Modifier.weight(1f))
                    TextField(link, { link = it }, Modifier.fillMaxWidth().border(2.dp, glow(), RoundedCornerShape(22.dp)), singleLine = true, shape = RoundedCornerShape(22.dp),
                        placeholder = { Text(tr("أدخل رابط الفيديو هنا ...", "بەستەر لێرە دابنێ ...", "Paste link here ...")) },
                        leadingIcon = { Icon(Icons.Rounded.Link, null) },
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
                                .border(1.5.dp, glow(), RoundedCornerShape(22.dp)).clickable { audioOnly = a; if (!busy) fetch() }.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(if (a) Icons.Rounded.MusicNote else Icons.Rounded.Videocam, null, Modifier.size(26.dp)); Text(n, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (msg != "") Text(msg, color = Color(0xFFFF8A9B), textAlign = TextAlign.Center)
                    Platforms()
                }
                1 -> Library(json, { play = it }) { json = Store.json() }
                else -> {
                    Title(tr("الإعدادات", "ڕێکخستنەکان", "Settings"))
                    Box2 {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("التحميل عبر Wi-Fi فقط", "تەنها بە Wi-Fi", "Wi-Fi only"), Modifier.weight(1f))
                            Switch(wifi, { wifi = it; prefs.edit().putBoolean("wifi", it).apply() })
                        }
                    }
                    MoreSettings(lang, prefs)
                    Box2(click = { policy = true }) { Text("🔒 " + tr("سياسة الخصوصية", "سیاسەتی تایبەتێتی", "Privacy Policy")) }
                    Row(Modifier.padding(top = 8.dp).shadow(14.dp, CircleShape, spotColor = Purple).clip(CircleShape).background(Panel)
                        .border(1.5.dp, glow(), CircleShape).padding(start = 8.dp, end = 18.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(R.drawable.logo), null, Modifier.size(34.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Dovnix", fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
                        Spacer(Modifier.width(10.dp))
                        Text(tr("الإصدار 1.4", "وەشانی 1.4", "Version 1.4"), Modifier.clip(CircleShape).background(Grad)
                            .padding(horizontal = 12.dp, vertical = 3.dp), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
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
                    send("add", id); video = null; link = ""; json = Store.json(); go(1)
                    android.widget.Toast.makeText(this@Main, tr("تم نقل التحميل إلى قسم تحميلاتي", "گوازرایەوە بۆ دابەزاندنەکانم", "Moved to My downloads"), android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
        if (policy) Full(tr("سياسة الخصوصية", "سیاسەتی تایبەتێتی", "Privacy Policy"), { policy = false }) {
            Icon(Icons.Rounded.Shield, null, Modifier.size(120.dp), Blue)
            Policy()
            Glow(tr("موافق", "ڕازیم", "OK"), null) { policy = false }
        }
        play?.let { u -> Player(u) { play = null } }
    }

    @Composable fun Policy() = PrivacyPolicy(lang)

    @Composable fun Dock(tabs: List<Pair<ImageVector, String>>, selected: Int, fresh: Int, pick: (Int) -> Unit) {
        Row(Modifier.navigationBarsPadding().padding(12.dp).fillMaxWidth().shadow(20.dp, CircleShape, spotColor = Blue)
            .clip(CircleShape).background(Panel).padding(6.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
            tabs.forEachIndexed { i, (icon, name) ->
                val on = i == selected
                val w by animateFloatAsState(if (on) 2.2f else 1f, spring(dampingRatio = .6f), label = "")
                Row(Modifier.weight(w).clip(CircleShape).background(if (on) Grad else SolidColor(Color.Transparent))
                    .clickable { pick(i) }.padding(vertical = 13.dp), Arrangement.Center, Alignment.CenterVertically) {
                    BadgedBox({ if (i == 1 && fresh > 0) Badge(containerColor = Color(0xFFFF3B30), contentColor = Color.White) { Text("$fresh") } }) {
                        Icon(icon, name)
                    }
                    if (on) { Spacer(Modifier.width(6.dp)); Text(name, maxLines = 1, style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }

    @Composable fun Wordmark(first: String, last: String) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(Modifier.padding(horizontal = 8.dp)) {
                listOf(first to Color.White, last to Purple).forEach { (t, c) ->
                    Text(t, color = c, maxLines = 1, softWrap = false, style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
                }
            }
        }
    }

    @Composable fun Title(t: String) {
        if (t == "Dovnix") Wordmark("Dovni", "x")
        else Text(t, style = MaterialTheme.typography.headlineSmall.copy(brush = Brush.horizontalGradient(listOf(Cyan, Color.White, Purple)),
            shadow = Shadow(Blue.copy(.7f), blurRadius = 18f)), fontWeight = FontWeight.Black)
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
        val name = when (lang) {
            "en" -> p.first.replaceFirstChar { it.uppercase() }
            "ku" -> mapOf("youtube" to "یوتیوب", "facebook" to "فەیسبووک", "instagram" to "ئینستاگرام", "tiktok" to "تیکتۆک", "x" to "تویتەر X")[p.first] ?: p.second
            else -> p.second
        }
        val logos = remember { assets.list("logos").orEmpty() }
        Column(mod.clip(RoundedCornerShape(16.dp)).background(Panel).border(1.dp, p.third.copy(.5f), RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 7.dp),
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

    // حدّ متوهج تتحرك ألوانه بهدوء
    @Composable fun glow(): Brush {
        val x by rememberInfiniteTransition(label = "").animateFloat(0f, 1400f,
            infiniteRepeatable(tween(5000, easing = LinearEasing)), label = "")
        return Brush.linearGradient(listOf(Cyan, Blue, Purple, Cyan), Offset(x, 0f), Offset(x + 700f, 250f), TileMode.Mirror)
    }

    @Composable fun Hero(modifier: Modifier) {
        val move = rememberInfiniteTransition(label = "")
        val y by move.animateFloat(-4f, 4f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "")
        val halo by move.animateFloat(.25f, .5f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "")
        BoxWithConstraints(modifier.fillMaxWidth(), Alignment.Center) {
            val h = minOf(maxHeight, 190.dp)
            Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Purple.copy(halo), Color.Transparent))))
            Image(painterResource(R.drawable.logo), null, Modifier.size(h * .9f).offset(y = y.dp))
            Icon(Icons.Rounded.Movie, null, Modifier.align(Alignment.CenterStart).size(h * .38f).offset(y = (-y).dp), Color(0xFFB9C4FF).copy(.7f))
            Icon(Icons.Rounded.Headphones, null, Modifier.align(Alignment.CenterEnd).size(h * .38f).offset(y = y.dp), Cyan.copy(.7f))
        }
    }

    @Composable fun Splash() {
        val move = rememberInfiniteTransition(label = "")
        val angle by move.animateFloat(0f, 360f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "")
        val pulse by move.animateFloat(.94f, 1.06f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "")
        val enter = remember { Animatable(0f) }
        val load = remember { Animatable(0f) }
        LaunchedEffect(Unit) { enter.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
        LaunchedEffect(Unit) { load.animateTo(1f, tween(8600, easing = LinearEasing)) }
        val lalezar = remember { font("lalezar.ttf") }
        // موجة ألوان التطبيق تتحرك باستمرار
        val shift by move.animateFloat(0f, 600f, infiniteRepeatable(tween(2500, easing = LinearEasing)), label = "")
        val waveColors = Brush.linearGradient(listOf(Cyan, Color(0xFF5B8CFF), Purple, Color(0xFFFF7AD9), Cyan),
            Offset(shift, 0f), Offset(shift + 600f, 0f), TileMode.Repeated)
        Column(Modifier.fillMaxSize().padding(24.dp).alpha(enter.value), Arrangement.Center, Alignment.CenterHorizontally) {
            Box(Modifier.size(290.dp), Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Brush.radialGradient(listOf(Blue.copy(.45f), Color.Transparent)), size.minDimension / 2 * pulse)
                    listOf(Triple(Cyan, 8.dp.toPx(), angle), Triple(Purple, 24.dp.toPx(), -angle + 140f)).forEach { (c, inset, start) ->
                        drawArc(Brush.sweepGradient(listOf(c.copy(0f), c, c.copy(0f))), start, 250f, false, Offset(inset, inset),
                            androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
                            style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
                Image(painterResource(R.drawable.logo), null, Modifier.size(190.dp).scale(pulse))
            }
            Title("Dovnix")
            Text("تحميل سريع .. بدون حدود", style = TextStyle(fontFamily = lalezar, fontSize = 26.sp,
                brush = Brush.horizontalGradient(listOf(Cyan, Color.White, Purple))))
            Spacer(Modifier.height(36.dp))
            Box(Modifier.width(220.dp).height(7.dp).clip(CircleShape).background(Color.White.copy(.1f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(load.value).clip(CircleShape).background(Grad))
            }
            Text("${(load.value * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = Color(0xFFB9C4FF))
            Spacer(Modifier.height(36.dp))
            Text("بكل فخر صُنع في العراق", textAlign = TextAlign.Center, style = TextStyle(fontFamily = FontFamily.Default,
                fontSize = 23.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold,
                brush = waveColors))
        }
    }

    private fun font(name: String) =
        if (assets.list("")?.contains(name) == true) FontFamily(Font(name, assets)) else FontFamily.Default

    private fun mb(n: Long) = if (n > 0) String.format(java.util.Locale.US, "%.1f MB", n / 1048576.0) else ""

    @Composable fun Quality(v: Video, audio: Boolean, start: (Int) -> Unit) {
        val list = v.qualities.ifEmpty { listOf(0) }
        var q by remember { mutableIntStateOf(list.first()) }
        var kind by remember { mutableIntStateOf(0) }
        Box(Modifier.clip(RoundedCornerShape(20.dp)), Alignment.Center) {
            AsyncImage(v.img, null, Modifier.fillMaxWidth().height(200.dp), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            Icon(Icons.Rounded.PlayCircle, null, Modifier.size(64.dp))
            Text("%d:%02d".format(v.sec / 60, v.sec % 60), Modifier.align(Alignment.BottomEnd).padding(8.dp).background(Color.Black.copy(.7f)).padding(4.dp))
        }
        Text(v.title, Modifier.fillMaxWidth(), maxLines = 2, fontWeight = FontWeight.Bold)
        if (audio) listOf("MP3", "M4A").forEachIndexed { i, name ->
            Row(Modifier.fillMaxWidth().clip(CircleShape).background(if (kind == i) Purple.copy(.25f) else Panel).clickable { kind = i }.padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("🎵 $name", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                RadioButton(kind == i, { kind = i }, colors = RadioButtonDefaults.colors(selectedColor = Purple))
            }
        } else list.forEach { h ->
            val label = when { h >= 2160 -> "4K"; h >= 1440 -> "HD"; h >= 1080 -> "Full HD"; h >= 720 -> "HD"; h >= 480 -> "SD"; else -> "" }
            Row(Modifier.fillMaxWidth().clip(CircleShape).background(if (q == h) Purple.copy(.25f) else Panel).clickable { q = h }.padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(if (h > 0) "${h}p  $label" else tr("أفضل جودة متوفرة", "باشترین کوالێتی", "Best available"), Modifier.weight(1f), fontWeight = FontWeight.Bold)
                RadioButton(q == h, { q = h }, colors = RadioButtonDefaults.colors(selectedColor = Purple))
            }
        }
        Glow(tr("بدء التحميل", "دەست پێ بکە", "Start download"), Icons.Rounded.Download) { start(if (audio) kind else q) }
    }

    private fun status(s: String) = when (s) {
        "run" -> tr("جاري التحميل", "دادەبەزێت", "Downloading")
        "wait" -> tr("جارٍ التحضير", "ئامادە دەکرێت", "Preparing")
        "pause" -> tr("متوقف", "وەستاوە", "Paused")
        "done" -> tr("اكتمل", "تەواو بوو", "Done")
        else -> tr("فشل التحميل", "سەرکەوتوو نەبوو", "Failed")
    }

    @Composable fun Library(json: String, play: (Uri) -> Unit, refresh: () -> Unit) {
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
            val state = x.getString("state")
            val p by animateFloatAsState(x.getInt("pct") / 100f, tween(600), label = "")
            Box2 {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
                if (done) IconButton({ Store.remove(id); refresh() }) { Icon(Icons.Rounded.Close, "remove") }
            }
            if (!done) {
                LinearProgressIndicator({ p }, Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = Cyan, trackColor = Color.White.copy(.1f))
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                    val active = state == "run" || state == "wait"
                    FilledTonalButton({ send(if (active) "pause" else "resume", id) }, Modifier.weight(1f)) {
                        Icon(if (active) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                        Text(if (active) tr("إيقاف مؤقت", "وەستان", "Pause") else tr("استئناف", "بەردەوامبوون", "Resume"))
                    }
                    OutlinedButton({ send("cancel", id) }, Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Close, null); Text(tr("إلغاء", "هەڵوەشاندنەوە", "Cancel"))
                    }
                }
            }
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
