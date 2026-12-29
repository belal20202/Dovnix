package Com.Dovnix.Belal

import android.app.*
import android.content.*
import android.net.*
import android.os.IBinder
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.*
import org.json.*
import java.io.File
import java.util.concurrent.*

object Store {
    private var items = JSONArray()
    private var ctx: Context? = null
    private fun all() = (0 until items.length()).map { items.getJSONObject(it) }
    @Synchronized fun load(c: Context) {
        if (ctx != null) return
        ctx = c.applicationContext
        items = JSONArray(c.getSharedPreferences("s", 0).getString("items", "[]"))
        all().filter { it.getString("state") in listOf("run", "wait") }.forEach { it.put("state", "pause") }
    }
    @Synchronized fun save() { ctx?.getSharedPreferences("s", 0)?.edit()?.putString("items", items.toString())?.apply() }
    @Synchronized fun json() = items.toString()
    @Synchronized fun get(id: String): JSONObject? = all().find { it.getString("id") == id }
    @Synchronized fun add(url: String, audio: Boolean, q: Int): String {
        val id = System.currentTimeMillis().toString()
        items.put(JSONObject().put("id", id).put("url", url).put("audio", audio).put("q", q)
            .put("pct", 0).put("state", "wait").put("name", url))
        save()
        return id
    }
    @Synchronized fun set(id: String, k: String, v: Any) { get(id)?.put(k, v) }
    @Synchronized fun seen() {
        val fresh = all().filter { it.optBoolean("new") }
        if (fresh.isNotEmpty()) { fresh.forEach { it.put("new", false) }; save() }
    }
    @Synchronized fun remove(id: String) = keep { it.getString("id") != id }
    @Synchronized fun clear() = keep { it.getString("state") in listOf("run", "wait", "pause") }
    private fun keep(f: (JSONObject) -> Boolean) { items = JSONArray(all().filter(f)); save() }
}

object Engine {
    private var ready = false
    private var updated = 0L

    @Synchronized fun init(c: Context) {
        if (!ready) {
            YoutubeDL.getInstance().init(c)
            FFmpeg.getInstance().init(c)
            updated = c.getSharedPreferences("s", 0).getLong("upd", 0L)
            ready = true
        }
        // أول مرة ننتظر التحديث، وبعدها كل 12 ساعة في الخلفية
        if (updated == 0L) update(c)
        else if (System.currentTimeMillis() - updated > 43_200_000L) {
            updated = System.currentTimeMillis()
            Thread { update(c) }.start()
        }
    }

    @Synchronized fun update(c: Context): Boolean = try {
        YoutubeDL.getInstance().updateYoutubeDL(c, YoutubeDL.UpdateChannel.STABLE)
        updated = System.currentTimeMillis()
        c.getSharedPreferences("s", 0).edit().putLong("upd", updated).apply()
        true
    } catch (_: Exception) { false }
}

object Chime {
    // نغمة قصيرة هادئة من ثلاث درجات، ولا تعمل في الوضع الصامت
    fun play(c: Context) {
        val am = c.getSystemService(android.media.AudioManager::class.java)
        if (am.ringerMode != android.media.AudioManager.RINGER_MODE_NORMAL) return
        try {
            val rate = 44100
            val notes = doubleArrayOf(783.99, 987.77, 1318.51)
            val data = ShortArray(rate * 7 / 10)
            notes.forEachIndexed { n, f ->
                val start = n * rate / 9
                for (i in start until data.size) {
                    val t = (i - start).toDouble() / rate
                    val env = kotlin.math.exp(-7.0 * t) * minOf(1.0, t * 200)
                    data[i] = (data[i] + kotlin.math.sin(2 * Math.PI * f * t) * env * 6000).toInt().toShort()
                }
            }
            val track = android.media.AudioTrack.Builder()
                .setAudioAttributes(android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION).build())
                .setAudioFormat(android.media.AudioFormat.Builder().setSampleRate(rate)
                    .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO).build())
                .setTransferMode(android.media.AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(data.size * 2).build()
            track.write(data, 0, data.size)
            track.play()
            Thread.sleep(800)
            track.release()
        } catch (_: Exception) {}
    }
}

class Dl : Service() {
    private val pool = Executors.newFixedThreadPool(2)
    private val busy = ConcurrentHashMap.newKeySet<String>()
    private val nm get() = getSystemService(NotificationManager::class.java)
    private val prefs get() = getSharedPreferences("s", 0)
    override fun onBind(i: Intent?): IBinder? = null
    override fun onCreate() {
        super.onCreate()
        Store.load(this)
        nm.createNotificationChannel(NotificationChannel("d", "Dovnix", NotificationManager.IMPORTANCE_LOW))
        nm.createNotificationChannel(NotificationChannel("ok", "Dovnix ✓", NotificationManager.IMPORTANCE_DEFAULT)
            .apply { setSound(null, null); setShowBadge(true) })
    }
    override fun onStartCommand(i: Intent?, f: Int, s: Int): Int {
        startForeground(1, base("Dovnix").setOngoing(true).build())
        val id = i?.getStringExtra("id") ?: ""
        val a = i?.action ?: ""
        if (Store.get(id) != null) {
            if ((a == "add" || a == "resume") && busy.add(id)) {
                Store.set(id, "state", "wait")
                pool.execute { work(id); busy.remove(id); idle() }
            } else if (a == "pause" || a == "cancel") {
                Store.set(id, "state", a)
                YoutubeDL.getInstance().destroyProcessById(id)
                if (a == "cancel") File(filesDir, id).deleteRecursively()
                note(id)
            }
        }
        Store.save()
        idle()
        return START_NOT_STICKY
    }
    private fun idle() { if (busy.isEmpty()) { stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() } }
    private fun onWifi(): Boolean {
        val c = getSystemService(ConnectivityManager::class.java)
        return c.getNetworkCapabilities(c.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    }
    private fun work(id: String) {
        val o = Store.get(id) ?: return
        if (o.getString("state") != "wait") return
        val dir = File(filesDir, id).apply { mkdirs() }
        try {
            if (prefs.getBoolean("wifi", false) && !onWifi()) throw Exception("wifi")
            Engine.init(applicationContext)
            if (o.getString("state") != "wait") return
            Store.set(id, "state", "run")
            val r = YoutubeDLRequest(o.getString("url"))
            r.addOption("--no-playlist")
            r.addOption("--concurrent-fragments", "4")
            r.addOption("--no-mtime")
            r.addOption("-o", "${dir.path}/%(title).60B.%(ext)s")
            if (o.getBoolean("audio")) {
                val m4a = o.getInt("q") == 1
                r.addOption("-f", if (m4a) "ba[ext=m4a]/ba/b" else "ba/b")
                r.addOption("-x"); r.addOption("--audio-format", if (m4a) "m4a" else "mp3")
                if (!m4a) r.addOption("--audio-quality", "192K")
            }
            else {
                r.addOption("-f", "bv*[vcodec~='^(avc|h264)']+ba[ext=m4a]/b[vcodec~='^(avc|h264)']/b[format_id=hd]/b[format_id=sd]/bv*+ba/b")
                val res = o.getInt("q")
                r.addOption("-S", (if (res > 0) "res:$res," else "") + "vcodec:h264,acodec:aac")
                r.addOption("--merge-output-format", "mp4")
                r.addOption("--remux-video", "mp4")
            }
            var last = 0L
            var parts = 1
            var part = -1
            var shown = o.getInt("pct")
            val percent = Regex("""\[download]\s+([\d.]+)%""")
            fun runEngine() = YoutubeDL.getInstance().execute(r, id) { _, _, line ->
                if ("format(s):" in line) parts = if ('+' in line.substringAfter("format(s):")) 2 else 1
                if ("[download] Destination:" in line || "has already been downloaded" in line) part++
                val p = percent.find(line)?.groupValues?.get(1)?.toFloatOrNull()
                val total = when {
                    "[Merger]" in line || "[ExtractAudio]" in line || "[VideoRemuxer]" in line -> 99f
                    p == null -> -1f
                    parts == 1 -> p * .98f
                    part <= 0 -> p * .85f
                    else -> 85f + p * .13f
                }.toInt()
                // العداد لا يرجع إلى الخلف
                if (total > shown && (System.currentTimeMillis() - last > 500 || total == 99)) {
                    shown = total
                    last = System.currentTimeMillis()
                    Store.set(id, "pct", total); note(id)
                }
            }
            try { runEngine() } catch (e: Exception) {
                if (o.getString("state") != "run" || !Engine.update(applicationContext)) throw e
                runEngine()
            }
            if (o.getString("state") != "run") return
            dir.listFiles()?.forEach { Store.set(id, "uri", publish(it).toString()); Store.set(id, "name", it.name); Store.set(id, "size", it.length()) }
            dir.deleteRecursively()
            Store.set(id, "pct", 100); Store.set(id, "state", "done"); Store.set(id, "new", true)
            if (prefs.getBoolean("sound", true)) Chime.play(this)
        } catch (e: Exception) {
            if (o.getString("state") !in listOf("run", "wait")) return
            Store.set(id, "state", "error")
        }
        Store.save(); note(id)
    }
    private fun publish(f: File): Uri {
        val v = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, f.name)
            put(MediaStore.Downloads.MIME_TYPE, MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.extension) ?: "application/octet-stream")
            put(MediaStore.Downloads.RELATIVE_PATH, "Download/Dovnix")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val u = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v)!!
        contentResolver.openOutputStream(u)!!.use { out -> f.inputStream().use { it.copyTo(out) } }
        contentResolver.update(u, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
        return u
    }
    private fun base(t: String) = Notification.Builder(this, "d")
        .setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle(t).setOnlyAlertOnce(true)
        .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, Main::class.java), PendingIntent.FLAG_IMMUTABLE))
    private fun action(label: String, a: String, id: String) = Notification.Action.Builder(null, label,
        PendingIntent.getForegroundService(this, (a + id).hashCode(),
            Intent(this, Dl::class.java).setAction(a).putExtra("id", id), PendingIntent.FLAG_IMMUTABLE)).build()
    private fun note(id: String) {
        val o = Store.get(id) ?: return
        val st = o.getString("state")
        if (st == "cancel") { nm.cancel(id.hashCode()); return }
        val t = when (prefs.getString("lang", "ar")) {
            "en" -> listOf("Pause", "Resume", "Cancel")
            "ku" -> listOf("وەستان", "بەردەوامبوون", "هەڵوەشاندنەوە")
            else -> listOf("إيقاف", "استئناف", "إلغاء")
        }
        if (st == "done") {
            nm.cancel(id.hashCode())
            val title = when (prefs.getString("lang", "ar")) { "en" -> "Download complete"; "ku" -> "دابەزاندن تەواو بوو"; else -> "اكتمل التحميل" }
            val open = PendingIntent.getActivity(this, 0, Intent(this, Main::class.java), PendingIntent.FLAG_IMMUTABLE)
            nm.notify(id.hashCode() + 1, Notification.Builder(this, "ok").setSmallIcon(R.drawable.ic_done)
                .setColor(0xFF22C55E.toInt()).setContentTitle("✓ $title").setContentText(o.getString("name"))
                .setContentIntent(open).setAutoCancel(true).setBadgeIconType(Notification.BADGE_ICON_SMALL).build())
            return
        }
        val pct = o.getInt("pct")
        val b = base("Dovnix $pct%").setContentText(o.getString("name"))
        if (st == "run") b.setProgress(100, pct, false).setOngoing(true).addAction(action(t[0], "pause", id))
        if (st == "pause" || st == "error") b.addAction(action(t[1], "resume", id))
        b.addAction(action(t[2], "cancel", id))
        nm.notify(id.hashCode(), b.build())
    }
}
