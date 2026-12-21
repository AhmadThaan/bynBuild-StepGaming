package com.xp.gamezone

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material.icons.filled.Settings as SettingsIcon

/* ======================================================================
 *  XP Game Zone  —  تطبيق كامل في ملف Kotlin واحد
 *  الأقسام: الألوان • الأصوات • التخزين • قراءة الجهاز • الأدوات • الواجهة
 * ====================================================================== */

// ------------------------------------------------------------ الألوان
val Ink = Color(0xFF0A0610)
val Ink2 = Color(0xFF150C1C)
val Line = Color(0xFF2D1C38)
val Bone = Color(0xFFF5EFE8)
val Mute = Color(0xFFAB9DB6)
val Crimson = Color(0xFFE8394F)
val Amber = Color(0xFFFF9A2E)
val Ice = Color(0xFF46CFFF)
val Ok = Color(0xFF3DDC97)
val Warn = Color(0xFFFFB020)
val Bad = Color(0xFFFF4D5E)

fun heatColor(t: Float): Color = when {
    t < 37f -> Ice
    t < 42f -> Amber
    else -> Bad
}

// ------------------------------------------------------------ الأصوات (تُولَّد بالشيفرة، بلا ملفات)
enum class Fx { CLICK, SELECT, SUCCESS, ERROR, BOOST, WHOOSH }

object Sfx {
    private const val SR = 44100
    private val bank = HashMap<Fx, ShortArray>()
    @Volatile
    var enabled = true
    private var ready = false

    fun init() {
        if (ready) return
        ready = true
        bank[Fx.CLICK] = click()
        bank[Fx.SELECT] = select()
        bank[Fx.SUCCESS] = success()
        bank[Fx.ERROR] = error()
        bank[Fx.BOOST] = boost()
        bank[Fx.WHOOSH] = whoosh()
    }

    fun play(fx: Fx) {
        if (!enabled) return
        val data = bank[fx] ?: return
        Thread {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SR)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(data.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(data, 0, data.size)
                track.play()
                Thread.sleep(data.size * 1000L / SR + 80L)
                track.release()
            } catch (_: Throwable) {
            }
        }.start()
    }

    private fun buf(ms: Int) = FloatArray(SR * ms / 1000)

    private fun pcm(f: FloatArray, gain: Float = 0.8f): ShortArray =
        ShortArray(f.size) { (f[it].coerceIn(-1f, 1f) * gain * 32767f).toInt().toShort() }

    private fun tone(f: FloatArray, start: Int, freq: Float, ms: Int, vol: Float, decay: Float) {
        val n = SR * ms / 1000
        for (i in 0 until n) {
            val idx = start + i
            if (idx >= f.size) break
            val t = i.toFloat() / SR
            val env = exp(-decay * t) * min(1f, i / 80f)
            val w = sin(2.0 * PI * freq * t).toFloat() + 0.35f * sin(2.0 * PI * freq * 2.0 * t).toFloat()
            f[idx] += w * env * vol
        }
    }

    private fun sweep(f: FloatArray, start: Int, f0: Float, f1: Float, ms: Int, vol: Float, decay: Float) {
        val n = SR * ms / 1000
        var phase = 0.0
        for (i in 0 until n) {
            val idx = start + i
            if (idx >= f.size) break
            val k = i.toFloat() / n
            val fr = f0 + (f1 - f0) * k
            phase += 2.0 * PI * fr / SR
            val env = exp(-decay * k) * min(1f, i / 60f)
            f[idx] += sin(phase).toFloat() * env * vol
        }
    }

    private fun noise(f: FloatArray, start: Int, ms: Int, vol: Float, rising: Boolean) {
        val n = SR * ms / 1000
        var lp = 0f
        val rnd = java.util.Random(7)
        for (i in 0 until n) {
            val idx = start + i
            if (idx >= f.size) break
            val k = i.toFloat() / n
            val a = if (rising) 0.02f + 0.5f * k else 0.5f - 0.48f * k
            lp += a * ((rnd.nextFloat() * 2f - 1f) - lp)
            val env = sin(PI * k).toFloat()
            f[idx] += lp * env * vol
        }
    }

    private fun click(): ShortArray {
        val f = buf(70)
        sweep(f, 0, 2400f, 1300f, 45, 0.55f, 6f)
        noise(f, 0, 12, 0.12f, true)
        return pcm(f)
    }

    private fun select(): ShortArray {
        val f = buf(120)
        tone(f, 0, 880f, 90, 0.45f, 22f)
        tone(f, SR * 25 / 1000, 1320f, 90, 0.35f, 24f)
        return pcm(f, 0.7f)
    }

    private fun success(): ShortArray {
        val f = buf(520)
        tone(f, 0, 660f, 110, 0.4f, 14f)
        tone(f, SR * 90 / 1000, 880f, 110, 0.4f, 14f)
        tone(f, SR * 180 / 1000, 1320f, 330, 0.45f, 7f)
        return pcm(f, 0.75f)
    }

    private fun error(): ShortArray {
        val f = buf(260)
        sweep(f, 0, 320f, 170f, 220, 0.6f, 2.5f)
        tone(f, 0, 140f, 220, 0.3f, 6f)
        return pcm(f, 0.75f)
    }

    private fun boost(): ShortArray {
        val f = buf(1200)
        sweep(f, 0, 240f, 1900f, 800, 0.45f, -1.4f)
        noise(f, 0, 800, 0.22f, true)
        tone(f, SR * 800 / 1000, 1568f, 380, 0.5f, 7f)
        tone(f, SR * 830 / 1000, 2093f, 340, 0.35f, 8f)
        return pcm(f, 0.8f)
    }

    private fun whoosh(): ShortArray {
        val f = buf(380)
        noise(f, 0, 380, 0.7f, true)
        sweep(f, 0, 200f, 700f, 380, 0.12f, 2f)
        return pcm(f, 0.7f)
    }
}

@Composable
fun rememberTap(): (Fx) -> Unit {
    val view = LocalView.current
    return remember(view) {
        val f: (Fx) -> Unit = { fx ->
            Sfx.play(fx)
            if (Prefs.haptics) {
                val kind = if (fx == Fx.ERROR || fx == Fx.BOOST) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.VIRTUAL_KEY
                view.performHapticFeedback(kind)
            }
        }
        f
    }
}

// ------------------------------------------------------------ التخزين المحلي
object Prefs {
    private lateinit var sp: SharedPreferences
    fun init(c: Context) {
        sp = c.getSharedPreferences("xp_gamezone", Context.MODE_PRIVATE)
    }

    var sound: Boolean
        get() = sp.getBoolean("sound", true)
        set(v) { sp.edit().putBoolean("sound", v).apply() }
    var haptics: Boolean
        get() = sp.getBoolean("haptics", true)
        set(v) { sp.edit().putBoolean("haptics", v).apply() }
    var dndOnLaunch: Boolean
        get() = sp.getBoolean("dnd_on_launch", false)
        set(v) { sp.edit().putBoolean("dnd_on_launch", v).apply() }
    var tempLimit: Float
        get() = sp.getFloat("temp_limit", 42f)
        set(v) { sp.edit().putFloat("temp_limit", v).apply() }
    var games: List<String>
        get() = (sp.getString("games", "") ?: "").split(",").filter { it.isNotBlank() }
        set(v) { sp.edit().putString("games", v.joinToString(",")).apply() }
    var checks: Set<Int>
        get() = (sp.getString("checks", "") ?: "").split(",").mapNotNull { it.toIntOrNull() }.toSet()
        set(v) { sp.edit().putString("checks", v.joinToString(",")).apply() }
}

// ------------------------------------------------------------ قراءة حالة الجهاز
data class Metrics(
    val battery: Int = 0,
    val temp: Float = 0f,
    val charging: Boolean = false,
    val ramFreeMb: Long = 0,
    val ramTotalMb: Long = 1,
    val stFreeGb: Float = 0f,
    val stTotalGb: Float = 1f,
    val thermal: Int = 0,
    val ping: Int? = null,
    val pingDone: Boolean = false
)

fun f1(x: Float): String = String.format(Locale.US, "%.1f", x)

fun readMetrics(c: Context): Metrics {
    val bi = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = bi?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = bi?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val pct = if (level >= 0 && scale > 0) level * 100 / scale else 0
    val temp = (bi?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
    val status = bi?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

    val am = c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val mi = ActivityManager.MemoryInfo()
    am.getMemoryInfo(mi)

    val sf = StatFs(Environment.getDataDirectory().path)
    val gb = 1073741824f
    val thermal = if (Build.VERSION.SDK_INT >= 29) {
        (c.getSystemService(Context.POWER_SERVICE) as PowerManager).currentThermalStatus
    } else 0

    return Metrics(
        battery = pct,
        temp = temp,
        charging = charging,
        ramFreeMb = mi.availMem / 1048576L,
        ramTotalMb = maxOf(1L, mi.totalMem / 1048576L),
        stFreeGb = sf.availableBytes / gb,
        stTotalGb = maxOf(0.1f, sf.totalBytes / gb),
        thermal = thermal
    )
}

suspend fun measurePing(samples: Int): List<Int> = withContext(Dispatchers.IO) {
    val out = ArrayList<Int>()
    repeat(samples) {
        try {
            val s = java.net.Socket()
            val t0 = System.nanoTime()
            s.connect(java.net.InetSocketAddress("1.1.1.1", 443), 2000)
            out.add(((System.nanoTime() - t0) / 1_000_000L).toInt())
            s.close()
        } catch (_: Throwable) {
        }
    }
    out
}

fun pingQuality(ms: Int): String = when {
    ms <= 50 -> "ممتاز"
    ms <= 100 -> "جيد"
    ms <= 180 -> "متوسط"
    else -> "سيئ"
}

val thermalNames = listOf("مستقر", "خفيف", "متوسط", "شديد", "حرج", "طارئ", "إيقاف")

// ------------------------------------------------------------ تقييم الجاهزية
enum class Act(val label: String) {
    STORAGE("إدارة التخزين"),
    CLEAN("تنظيف الذاكرة"),
    BATTERY("توفير الطاقة"),
    DND("عدم الإزعاج"),
    NET("إعدادات الواي فاي")
}

data class Issue(val title: String, val tip: String, val act: Act?)

fun assess(m: Metrics, limit: Float): Pair<Int, List<Issue>> {
    var s = 100
    val l = ArrayList<Issue>()
    if (m.temp >= limit + 3f) {
        s -= 40
        l.add(Issue("الهاتف ساخن جدًا", "أوقف اللعب دقائق، وأخرج الغطاء، وابتعد عن الشمس والشاحن.", null))
    } else if (m.temp >= limit) {
        s -= 25
        l.add(Issue("الحرارة مرتفعة", "خفّض الرسوميات أو عدد الإطارات، وفكّر باستراحة قصيرة.", null))
    } else if (m.temp >= limit - 4f) {
        s -= 8
    }
    val ramPct = (m.ramFreeMb * 100 / m.ramTotalMb).toInt()
    if (ramPct < 15) {
        s -= 25
        l.add(Issue("الذاكرة العشوائية شبه ممتلئة", "نظّف الذاكرة وأغلق التطبيقات المفتوحة قبل اللعب.", Act.CLEAN))
    } else if (ramPct < 25) {
        s -= 12
        l.add(Issue("الذاكرة العشوائية منخفضة", "تنظيف الذاكرة قد يحرر جزءًا منها.", Act.CLEAN))
    }
    val stPct = (m.stFreeGb * 100f / m.stTotalGb).toInt()
    if (stPct < 10) {
        s -= 20
        l.add(Issue("التخزين ممتلئ تقريبًا", "اترك 15% على الأقل فارغة، فالهاتف الممتلئ يصبح بطيئًا.", Act.STORAGE))
    } else if (stPct < 20) {
        s -= 8
        l.add(Issue("مساحة التخزين تقترب من النفاد", "احذف الملفات الكبيرة أو التطبيقات غير المستخدمة.", Act.STORAGE))
    }
    val p = m.ping
    if (m.pingDone) {
        if (p == null) {
            s -= 10
            l.add(Issue("تعذّر قياس زمن الاستجابة", "تحقق من الاتصال بالإنترنت.", Act.NET))
        } else if (p > 150) {
            s -= 20
            l.add(Issue("زمن الاستجابة مرتفع (${p}ms)", "اقترب من الراوتر أو جرّب شبكة أخرى، فهذا سبب اللاق الأول.", Act.NET))
        } else if (p > 80) {
            s -= 10
        }
    }
    if (m.battery < 20 && !m.charging) {
        s -= 15
        l.add(Issue("البطارية منخفضة", "فعّل توفير الطاقة أو اشحن الهاتف قبل جلسة طويلة.", Act.BATTERY))
    }
    return Pair(s.coerceIn(0, 100), l)
}

// ------------------------------------------------------------ أدوات النظام
fun toast(c: Context, msg: String) {
    Toast.makeText(c, msg, Toast.LENGTH_SHORT).show()
}

fun openSettings(c: Context, action: String) {
    try {
        c.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Throwable) {
        try {
            c.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) {
        }
    }
}

fun dndGranted(c: Context): Boolean =
    (c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).isNotificationPolicyAccessGranted

fun dndOn(c: Context): Boolean {
    val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val f = nm.currentInterruptionFilter
    return f != NotificationManager.INTERRUPTION_FILTER_ALL && f != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
}

fun setDnd(c: Context, on: Boolean): Boolean {
    if (!dndGranted(c)) return false
    val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.setInterruptionFilter(
        if (on) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL
    )
    return true
}

data class AppItem(val pkg: String, val label: String, val isGame: Boolean)

fun loadApps(c: Context): List<AppItem> {
    val pm = c.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0).mapNotNull { ri ->
        val p = ri.activityInfo.packageName
        if (p == c.packageName) {
            null
        } else {
            val ai = ri.activityInfo.applicationInfo
            @Suppress("DEPRECATION")
            val game = ai.category == ApplicationInfo.CATEGORY_GAME || (ai.flags and ApplicationInfo.FLAG_IS_GAME) != 0
            AppItem(p, ri.loadLabel(pm).toString(), game)
        }
    }.distinctBy { it.pkg }
        .sortedWith(compareByDescending<AppItem> { it.isGame }.thenBy { it.label.lowercase() })
}

fun launchGame(c: Context, pkg: String): Boolean {
    val i = c.packageManager.getLaunchIntentForPackage(pkg) ?: return false
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
        c.startActivity(i)
        true
    } catch (_: Throwable) {
        false
    }
}

/** ينهي عمليات الخلفية القابلة للإنهاء ويعيد (الذاكرة الحرة قبل، بعد) بالميغابايت. */
fun cleanMemory(c: Context, keep: Set<String>): Pair<Long, Long> {
    val am = c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    fun free(): Long {
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return mi.availMem / 1048576L
    }
    val before = free()
    val pm = c.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val pkgs = pm.queryIntentActivities(intent, 0).map { it.activityInfo.packageName }.toSet()
    for (p in pkgs) {
        if (p != c.packageName && p !in keep) {
            try {
                am.killBackgroundProcesses(p)
            } catch (_: Throwable) {
            }
        }
    }
    Thread.sleep(700)
    return Pair(before, free())
}

// ------------------------------------------------------------ النشاط الرئيسي
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Prefs.init(applicationContext)
        Sfx.enabled = Prefs.sound
        Sfx.init()
        setContent {
            XpTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    XpApp()
                }
            }
        }
    }
}

@Composable
fun XpTheme(content: @Composable () -> Unit) {
    val cs = darkColorScheme(
        primary = Crimson, onPrimary = Color.White,
        secondary = Amber, tertiary = Ice,
        background = Ink, onBackground = Bone,
        surface = Ink2, onSurface = Bone,
        surfaceVariant = Ink2, onSurfaceVariant = Mute,
        outline = Line
    )
    MaterialTheme(colorScheme = cs, content = content)
}

// ------------------------------------------------------------ عناصر مشتركة
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Ink2)
            .border(1.dp, Line, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
fun SectionTitle(text: String) {
    Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Bone)
}

@Composable
fun XpButton(
    text: String,
    modifier: Modifier = Modifier,
    fx: Fx = Fx.CLICK,
    ghost: Boolean = false,
    color: Color = Crimson,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val tap = rememberTap()
    val shape = RoundedCornerShape(14.dp)
    if (ghost) {
        OutlinedButton(
            onClick = { tap(fx); onClick() },
            enabled = enabled,
            modifier = modifier.heightIn(min = 48.dp),
            shape = shape,
            border = androidx.compose.foundation.BorderStroke(1.dp, Line),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Bone)
        ) { Text(text, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
    } else {
        Button(
            onClick = { tap(fx); onClick() },
            enabled = enabled,
            modifier = modifier.heightIn(min = 50.dp),
            shape = shape,
            colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White)
        ) { Text(text, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
    }
}

@Composable
fun ToggleRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val tap = rememberTap()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, color = Bone)
            if (sub.isNotBlank()) Text(sub, fontSize = 13.sp, color = Mute)
        }
        Switch(
            checked = checked,
            onCheckedChange = { tap(Fx.SELECT); onChange(it) },
            colors = SwitchDefaults.colors(checkedTrackColor = Crimson, checkedThumbColor = Color.White)
        )
    }
}

@Composable
fun AppIcon(pkg: String, size: Dp) {
    val c = LocalContext.current
    val bmp = remember(pkg) {
        try {
            c.packageManager.getApplicationIcon(pkg).toBitmap(128, 128).asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }
    if (bmp != null) {
        Image(bitmap = bmp, contentDescription = null, modifier = Modifier.size(size).clip(RoundedCornerShape(14.dp)))
    } else {
        Box(Modifier.size(size).clip(RoundedCornerShape(14.dp)).background(Line))
    }
}

@Composable
fun Tile(
    label: String,
    value: String,
    sub: String,
    color: Color,
    frac: Float,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val tap = rememberTap()
    val shape = RoundedCornerShape(18.dp)
    val clickMod = if (onClick != null) Modifier.clickable { tap(Fx.CLICK); onClick() } else Modifier
    Column(
        modifier
            .clip(shape)
            .background(Ink2)
            .border(1.dp, Line, shape)
            .then(clickMod)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, fontSize = 13.sp, color = Mute, fontWeight = FontWeight.Bold)
        Text(value, fontSize = 24.sp, color = color, fontWeight = FontWeight.Black)
        LinearProgressIndicator(
            progress = { frac.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
            color = color,
            trackColor = Line
        )
        Text(sub, fontSize = 12.sp, color = Mute, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun ScoreRing(score: Int) {
    val color = when {
        score >= 80 -> Ok
        score >= 55 -> Warn
        else -> Bad
    }
    val anim by animateFloatAsState(score / 100f, tween(900), label = "score")
    Box(Modifier.size(70.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val w = 8.dp.toPx()
            val s = Size(size.width - w, size.height - w)
            val tl = Offset(w / 2f, w / 2f)
            drawArc(Line, -90f, 360f, false, topLeft = tl, size = s, style = Stroke(w))
            drawArc(color, -90f, 360f * anim, false, topLeft = tl, size = s, style = Stroke(w, cap = StrokeCap.Round))
        }
        Text("$score", fontSize = 20.sp, fontWeight = FontWeight.Black, color = color)
    }
}

// ------------------------------------------------------------ الجذر
@Composable
fun XpApp() {
    val ctx = LocalContext.current
    val tap = rememberTap()
    var tab by remember { mutableIntStateOf(0) }
    var m by remember { mutableStateOf(Metrics()) }
    var limit by remember { mutableFloatStateOf(Prefs.tempLimit) }
    val games = remember { mutableStateListOf<String>().apply { addAll(Prefs.games) } }
    var showSplash by remember { mutableStateOf(true) }
    var dnd by remember { mutableStateOf(dndOn(ctx)) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        Sfx.play(Fx.WHOOSH)
        delay(1900)
        showSplash = false
    }

    LaunchedEffect(Unit) {
        var n = 0
        while (true) {
            val base = withContext(Dispatchers.IO) { readMetrics(ctx) }
            m = base.copy(ping = m.ping, pingDone = m.pingDone)
            dnd = dndOn(ctx)
            if (n % 5 == 0) {
                val p = measurePing(2)
                m = m.copy(ping = if (p.isEmpty()) null else p.average().toInt(), pingDone = true)
            }
            n++
            delay(2000)
        }
    }

    val hot = m.temp >= limit
    LaunchedEffect(hot) { if (hot) tap(Fx.ERROR) }

    val doAct: (Act) -> Unit = { a ->
        when (a) {
            Act.STORAGE -> openSettings(ctx, Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
            Act.BATTERY -> openSettings(ctx, Settings.ACTION_BATTERY_SAVER_SETTINGS)
            Act.NET -> openSettings(ctx, Settings.ACTION_WIFI_SETTINGS)
            Act.DND -> {
                if (dndGranted(ctx)) {
                    setDnd(ctx, true)
                    dnd = true
                    toast(ctx, "تم تفعيل عدم الإزعاج")
                } else {
                    toast(ctx, "امنح التطبيق إذن عدم الإزعاج")
                    openSettings(ctx, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                }
            }
            Act.CLEAN -> scope.launch {
                val r = withContext(Dispatchers.IO) { cleanMemory(ctx, games.toSet()) }
                val freed = maxOf(0L, r.second - r.first)
                toast(ctx, "الذاكرة الحرة الآن ${r.second} MB (+$freed)")
                tap(Fx.SUCCESS)
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Ink)) {
        Scaffold(
            containerColor = Ink,
            bottomBar = { BottomBar(tab) { tab = it } }
        ) { pad ->
            Box(Modifier.padding(pad).statusBarsPadding()) {
                when (tab) {
                    0 -> HomeScreen(
                        m = m, limit = limit, games = games.toSet(),
                        onMetrics = { m = it }, onAct = doAct, onGoGames = { tab = 1 }
                    )
                    1 -> GamesScreen(games)
                    else -> ToolsScreen(
                        m = m, dnd = dnd, limit = limit,
                        onDnd = { dnd = it },
                        onLimit = { limit = it },
                        onClean = { doAct(Act.CLEAN) },
                        games = games.toSet()
                    )
                }
            }
        }
        AnimatedVisibility(visible = showSplash, exit = fadeOut(tween(500))) { Splash() }
    }
}

@Composable
fun BottomBar(tab: Int, onTab: (Int) -> Unit) {
    val tap = rememberTap()
    NavigationBar(containerColor = Ink2) {
        val items = listOf(
            Triple("الرئيسية", Icons.Filled.Home, 0),
            Triple("ألعابي", Icons.Filled.PlayArrow, 1),
            Triple("الأدوات", Icons.Filled.Build, 2)
        )
        items.forEach { (label, icon, i) ->
            NavigationBarItem(
                selected = tab == i,
                onClick = { if (tab != i) { tap(Fx.SELECT); onTab(i) } },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = Crimson,
                    indicatorColor = Crimson,
                    unselectedIconColor = Mute,
                    unselectedTextColor = Mute
                )
            )
        }
    }
}

// ------------------------------------------------------------ شاشة البداية بالشعار
@Composable
fun Splash() {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val sc by animateFloatAsState(if (go) 1f else 0.82f, tween(1200, easing = FastOutSlowInEasing), label = "sc")
    val al by animateFloatAsState(if (go) 1f else 0f, tween(900), label = "al")
    Box(Modifier.fillMaxSize().background(Ink), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.8f
            drawCircle(
                brush = Brush.radialGradient(listOf(Amber.copy(alpha = 0.35f * al), Color.Transparent), center = center, radius = r),
                radius = r,
                center = center
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Image(
                painter = painterResource(R.drawable.xp_logo),
                contentDescription = "شعار XP",
                modifier = Modifier.size(260.dp).graphicsLayer { scaleX = sc; scaleY = sc; alpha = al }
            )
            Text("XP GAME ZONE", fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp, color = Bone.copy(alpha = al))
            Text("مركز تجهيز الألعاب", color = Mute.copy(alpha = al))
        }
    }
}

// ------------------------------------------------------------ الرئيسية
@Composable
fun Hero(m: Metrics, score: Int) {
    val glow by animateColorAsState(heatColor(m.temp), tween(900), label = "glow")
    val inf = rememberInfiniteTransition(label = "inf")
    val pulse by inf.animateFloat(0.5f, 1f, infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    val floatY by inf.animateFloat(-5f, 5f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "floatY")
    val shape = RoundedCornerShape(26.dp)

    Box(
        Modifier
            .fillMaxWidth()
            .height(230.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF1B0E24), Ink)))
            .border(1.dp, Line, shape)
    ) {
        // توهّج خلف الشعار يتغيّر لونه مع حرارة الهاتف: أزرق بارد، ثم برتقالي، ثم أحمر
        Canvas(Modifier.matchParentSize()) {
            val c = Offset(size.width * 0.25f, size.height * 0.65f)
            val r = size.height * 0.95f
            drawCircle(
                brush = Brush.radialGradient(listOf(glow.copy(alpha = 0.55f * pulse), Color.Transparent), center = c, radius = r),
                radius = r,
                center = c
            )
        }
        Text(
            "XP",
            modifier = Modifier.align(Alignment.BottomEnd).offset(y = 24.dp),
            style = TextStyle(
                fontSize = 150.sp,
                fontWeight = FontWeight.Black,
                color = Color.White.copy(alpha = 0.14f),
                drawStyle = Stroke(width = 3f)
            )
        )
        // في الواجهة اليمين-إلى-اليسار: End هو اليسار
        Image(
            painter = painterResource(R.drawable.xp_logo),
            contentDescription = "شعار XP",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .height(236.dp)
                .offset(y = 14.dp)
                .graphicsLayer { translationY = floatY }
        )
        Column(
            Modifier.align(Alignment.CenterStart).padding(start = 20.dp).fillMaxWidth(0.5f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("XP GAME ZONE", fontSize = 21.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp, color = Bone, textAlign = TextAlign.Start)
            Text("مركز تجهيز الألعاب", fontSize = 14.sp, color = Mute)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ScoreRing(score)
                Column {
                    Text("جاهزية الجهاز", fontSize = 13.sp, color = Mute)
                    Text(
                        when {
                            score >= 80 -> "ممتازة"
                            score >= 55 -> "متوسطة"
                            else -> "ضعيفة"
                        },
                        fontWeight = FontWeight.Black, fontSize = 18.sp, color = Bone
                    )
                }
            }
        }
    }
}

@Composable
fun HomeScreen(
    m: Metrics,
    limit: Float,
    games: Set<String>,
    onMetrics: (Metrics) -> Unit,
    onAct: (Act) -> Unit,
    onGoGames: () -> Unit
) {
    val ctx = LocalContext.current
    val tap = rememberTap()
    val scope = rememberCoroutineScope()
    val (score, issues) = assess(m, limit)

    var prepStep by remember { mutableIntStateOf(-1) } // -1 خامل، 0..3 يعمل، 4 انتهى
    val report = remember { mutableStateListOf<String>() }
    val steps = listOf("فحص الجهاز", "تنظيف الذاكرة", "عدم الإزعاج", "اختبار الاتصال")

    val runPrep: () -> Unit = {
        scope.launch {
            report.clear()
            tap(Fx.BOOST)
            prepStep = 0
            delay(500)
            val s = withContext(Dispatchers.IO) { readMetrics(ctx) }
            onMetrics(s.copy(ping = m.ping, pingDone = m.pingDone))
            report.add("الحرارة ${f1(s.temp)}°C • البطارية ${s.battery}%")
            tap(Fx.CLICK)
            prepStep = 1
            val r = withContext(Dispatchers.IO) { cleanMemory(ctx, games) }
            report.add("الذاكرة الحرة: ${r.first} MB ← ${r.second} MB")
            tap(Fx.CLICK)
            prepStep = 2
            delay(350)
            if (dndGranted(ctx)) {
                setDnd(ctx, true)
                report.add("تم تفعيل عدم الإزعاج")
            } else {
                report.add("عدم الإزعاج غير مفعّل، امنح الإذن من تبويب الأدوات")
            }
            tap(Fx.CLICK)
            prepStep = 3
            val p = measurePing(3)
            if (p.isEmpty()) {
                report.add("تعذّر قياس زمن الاستجابة")
            } else {
                val a = p.average().toInt()
                report.add("زمن الاستجابة ${a}ms (${pingQuality(a)})")
            }
            prepStep = 4
            tap(Fx.SUCCESS)
        }
        Unit
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 14.dp, bottom = 24.dp)
    ) {
        item { Hero(m, score) }

        if (m.temp >= limit) {
            item {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Bad.copy(alpha = 0.18f))
                        .border(1.dp, Bad, RoundedCornerShape(14.dp)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = Bad)
                    Text("الحرارة ${f1(m.temp)}°C تجاوزت حدّك ${limit.toInt()}°C. خذ استراحة وخفّض الرسوميات.", color = Bone, fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Panel {
                SectionTitle("تجهيز جلسة اللعب")
                if (prepStep == -1) {
                    Text("فحص سريع، تنظيف الذاكرة، عدم الإزعاج، واختبار الاتصال في ضغطة واحدة.", color = Mute, fontSize = 14.sp)
                    XpButton("ابدأ التجهيز", Modifier.fillMaxWidth(), fx = Fx.CLICK) { runPrep() }
                } else {
                    steps.forEachIndexed { i, s ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            when {
                                prepStep > i -> Icon(Icons.Filled.Check, contentDescription = null, tint = Ok, modifier = Modifier.size(20.dp))
                                prepStep == i -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Amber)
                                else -> Box(Modifier.size(18.dp).border(1.dp, Line, CircleShape))
                            }
                            Text(s, color = if (prepStep >= i) Bone else Mute, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (prepStep == 4) {
                        report.forEach { Text("• $it", color = Mute, fontSize = 14.sp) }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            XpButton("افتح ألعابي", Modifier.weight(1f), fx = Fx.SELECT) { onGoGames() }
                            XpButton("إعادة", Modifier.weight(1f), ghost = true) { runPrep() }
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Tile(
                    "الحرارة", "${f1(m.temp)}°C",
                    if (m.temp >= limit) "مرتفعة" else if (m.temp >= limit - 4f) "دافئة" else "مناسبة",
                    heatColor(m.temp), (m.temp - 20f) / 30f, Modifier.weight(1f)
                )
                Tile(
                    "البطارية", "${m.battery}%",
                    if (m.charging) "تُشحن" else "على البطارية",
                    if (m.battery < 20 && !m.charging) Bad else Ok, m.battery / 100f, Modifier.weight(1f)
                )
            }
        }
        item {
            val ramPct = (m.ramFreeMb * 100 / m.ramTotalMb).toInt()
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Tile(
                    "الذاكرة الحرة", "${m.ramFreeMb} MB", "من ${m.ramTotalMb} MB",
                    if (ramPct < 15) Bad else if (ramPct < 25) Warn else Ok, ramPct / 100f, Modifier.weight(1f)
                )
                val stPct = (m.stFreeGb * 100f / m.stTotalGb).toInt()
                Tile(
                    "التخزين الحر", "${f1(m.stFreeGb)} GB", "من ${f1(m.stTotalGb)} GB",
                    if (stPct < 10) Bad else if (stPct < 20) Warn else Ok, stPct / 100f, Modifier.weight(1f)
                )
            }
        }
        item {
            val p = m.ping
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Tile(
                    "زمن الاستجابة", if (p != null) "$p ms" else if (m.pingDone) "—" else "...",
                    if (p != null) pingQuality(p) else "اضغط لإعادة القياس",
                    if (p == null) Mute else if (p <= 80) Ok else if (p <= 150) Warn else Bad,
                    if (p == null) 0f else 1f - (p / 300f), Modifier.weight(1f),
                    onClick = {
                        scope.launch {
                            val r = measurePing(3)
                            onMetrics(m.copy(ping = if (r.isEmpty()) null else r.average().toInt(), pingDone = true))
                        }
                    }
                )
                Tile(
                    "الحالة الحرارية", thermalNames.getOrElse(m.thermal) { "—" }, "من النظام",
                    if (m.thermal <= 1) Ok else if (m.thermal == 2) Warn else Bad, 1f - m.thermal / 6f, Modifier.weight(1f)
                )
            }
        }

        if (issues.isNotEmpty()) {
            item { SectionTitle("ما يستحق الانتباه") }
            items(issues) { it ->
                Panel {
                    Text(it.title, fontWeight = FontWeight.Bold, color = Bone)
                    Text(it.tip, color = Mute, fontSize = 14.sp)
                    if (it.act != null) {
                        XpButton(it.act.label, Modifier.fillMaxWidth(), ghost = true) { onAct(it.act) }
                    }
                }
            }
        } else {
            item {
                Panel {
                    Text("كل شيء جاهز. لا توجد مشاكل ظاهرة الآن.", color = Ok, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ------------------------------------------------------------ ألعابي
@Composable
fun GamesScreen(games: SnapshotStateList<String>) {
    val ctx = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    var dndOnLaunch by remember { mutableStateOf(Prefs.dndOnLaunch) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("ألعابي", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Bone, modifier = Modifier.weight(1f))
            XpButton("إضافة لعبة", fx = Fx.SELECT) { showAdd = true }
        }
        Panel {
            ToggleRow(
                "عدم الإزعاج عند التشغيل",
                "يكتم الإشعارات تلقائيًا قبل فتح اللعبة (يحتاج إذن عدم الإزعاج)",
                dndOnLaunch
            ) {
                dndOnLaunch = it
                Prefs.dndOnLaunch = it
                if (it && !dndGranted(ctx)) {
                    toast(ctx, "امنح التطبيق إذن عدم الإزعاج")
                    openSettings(ctx, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                }
            }
        }
        if (games.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(top = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.xp_logo),
                    contentDescription = null,
                    modifier = Modifier.size(160.dp).graphicsLayer { alpha = 0.45f }
                )
                Text("لم تضف أي لعبة بعد", fontWeight = FontWeight.Bold, color = Bone)
                Text("اضغط «إضافة لعبة» واختر من تطبيقاتك المثبتة.", color = Mute, fontSize = 14.sp)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)
            ) {
                gridItems(games.toList(), key = { it }) { pkg ->
                    GameCard(pkg) {
                        games.remove(pkg)
                        Prefs.games = games.toList()
                    }
                }
            }
        }
    }
    if (showAdd) AddGamesDialog(games) { showAdd = false }
}

@Composable
fun GameCard(pkg: String, onRemove: () -> Unit) {
    val ctx = LocalContext.current
    val tap = rememberTap()
    val label = remember(pkg) {
        try {
            val pm = ctx.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        } catch (_: Throwable) {
            pkg
        }
    }
    val shape = RoundedCornerShape(18.dp)
    val play = {
        if (Prefs.dndOnLaunch && dndGranted(ctx)) setDnd(ctx, true)
        if (!launchGame(ctx, pkg)) toast(ctx, "تعذّر تشغيل اللعبة، ربما حُذفت")
    }
    Column(
        Modifier.clip(shape).background(Ink2).border(1.dp, Line, shape).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Icon(
                Icons.Filled.Close, contentDescription = "إزالة",
                tint = Mute,
                modifier = Modifier.size(22.dp).clip(CircleShape).clickable { tap(Fx.CLICK); onRemove() }
            )
        }
        Box(Modifier.clickable { tap(Fx.SELECT); play() }) { AppIcon(pkg, 64.dp) }
        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold, color = Bone, fontSize = 14.sp)
        XpButton("تشغيل", Modifier.fillMaxWidth(), fx = Fx.SELECT) { play() }
    }
}

@Composable
fun AddGamesDialog(selected: SnapshotStateList<String>, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val tap = rememberTap()
    var apps by remember { mutableStateOf<List<AppItem>?>(null) }
    var q by remember { mutableStateOf("") }
    val picks = remember { mutableStateListOf<String>().apply { addAll(selected) } }
    LaunchedEffect(Unit) { apps = withContext(Dispatchers.IO) { loadApps(ctx) } }

    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Ink2,
        titleContentColor = Bone,
        textContentColor = Bone,
        title = { Text("اختر ألعابك", fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = q, onValueChange = { q = it }, singleLine = true,
                    placeholder = { Text("ابحث بالاسم") }, modifier = Modifier.fillMaxWidth()
                )
                val list = apps
                if (list == null) {
                    Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Amber)
                    }
                } else {
                    val f = list.filter { q.isBlank() || it.label.contains(q, ignoreCase = true) }
                    LazyColumn(Modifier.heightIn(max = 380.dp)) {
                        items(f, key = { it.pkg }) { a ->
                            val on = a.pkg in picks
                            Row(
                                Modifier.fillMaxWidth()
                                    .clickable {
                                        tap(Fx.SELECT)
                                        if (on) picks.remove(a.pkg) else picks.add(a.pkg)
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AppIcon(a.pkg, 40.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(a.label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                                    if (a.isGame) Text("لعبة", color = Amber, fontSize = 12.sp)
                                }
                                Checkbox(
                                    checked = on,
                                    onCheckedChange = null,
                                    colors = CheckboxDefaults.colors(checkedColor = Crimson)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            XpButton("حفظ", fx = Fx.SUCCESS) {
                selected.clear()
                selected.addAll(picks)
                Prefs.games = picks.toList()
                onClose()
            }
        },
        dismissButton = {
            TextButton(onClick = { tap(Fx.CLICK); onClose() }) { Text("إلغاء", color = Mute) }
        }
    )
}

// ------------------------------------------------------------ الأدوات
val checklistItems = listOf(
    "أغلقت التطبيقات المفتوحة",
    "فعّلت عدم الإزعاج",
    "الواي فاي مستقر والإشارة قوية",
    "البطارية فوق 30% وأنا لا أشحن أثناء اللعب",
    "ضبطت الرسوميات على متوسط أو أقل داخل اللعبة",
    "أخرجت غطاء الهاتف إن كان يسخن",
    "المساحة الحرة أكثر من 15%",
    "حدّثت اللعبة والنظام"
)

@Composable
fun ToolsScreen(
    m: Metrics,
    dnd: Boolean,
    limit: Float,
    onDnd: (Boolean) -> Unit,
    onLimit: (Float) -> Unit,
    onClean: () -> Unit,
    games: Set<String>
) {
    val ctx = LocalContext.current
    val tap = rememberTap()
    val scope = rememberCoroutineScope()
    var pingRes by remember { mutableStateOf<List<Int>?>(null) }
    var pingRunning by remember { mutableStateOf(false) }
    var sound by remember { mutableStateOf(Prefs.sound) }
    var haptics by remember { mutableStateOf(Prefs.haptics) }
    val checks = remember { mutableStateListOf<Int>().apply { addAll(Prefs.checks) } }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 14.dp, bottom = 24.dp)
    ) {
        item { Text("الأدوات", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Bone) }

        item {
            Panel {
                SectionTitle("عدم الإزعاج")
                ToggleRow("كتم الإشعارات أثناء اللعب", "يبقي المكالمات المهمة فقط ويمنع باقي المقاطعات", dnd) { on ->
                    if (!dndGranted(ctx)) {
                        toast(ctx, "امنح التطبيق إذن عدم الإزعاج أولًا")
                        openSettings(ctx, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    } else {
                        setDnd(ctx, on)
                        onDnd(on)
                    }
                }
            }
        }

        item {
            Panel {
                SectionTitle("تنظيف الذاكرة")
                Text("ينهي عمليات الخلفية القابلة للإنهاء ما عدا ألعابك. التأثير متوسط لأن أندرويد يعيد تشغيل بعضها.", color = Mute, fontSize = 14.sp)
                Text("الحرة الآن: ${m.ramFreeMb} MB من ${m.ramTotalMb} MB", color = Bone, fontWeight = FontWeight.Bold)
                XpButton("نظّف الآن", Modifier.fillMaxWidth(), fx = Fx.WHOOSH) { onClean() }
            }
        }

        item {
            Panel {
                SectionTitle("اختبار الاتصال")
                val r = pingRes
                if (pingRunning) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Amber)
                        Text("جارٍ القياس...", color = Mute)
                    }
                } else if (r == null) {
                    Text("يقيس زمن الاستجابة والتذبذب، وهما سبب أغلب حالات اللاق.", color = Mute, fontSize = 14.sp)
                } else if (r.isEmpty()) {
                    Text("تعذّر الاتصال. تحقق من الشبكة.", color = Bad, fontWeight = FontWeight.Bold)
                } else {
                    val avg = r.average().toInt()
                    Text("المتوسط $avg ms • ${pingQuality(avg)}", color = Bone, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    Text("الأقل ${r.min()} ms • الأعلى ${r.max()} ms • التذبذب ${r.max() - r.min()} ms", color = Mute, fontSize = 14.sp)
                }
                XpButton("ابدأ الاختبار", Modifier.fillMaxWidth(), enabled = !pingRunning) {
                    scope.launch {
                        pingRunning = true
                        val res = measurePing(6)
                        pingRes = res
                        pingRunning = false
                        tap(if (res.isEmpty()) Fx.ERROR else Fx.SUCCESS)
                    }
                }
            }
        }

        item {
            Panel {
                SectionTitle("تنبيه الحرارة")
                Text("ينبّهك داخل التطبيق عند الوصول إلى ${limit.toInt()}°C (يعمل أثناء فتح التطبيق).", color = Mute, fontSize = 14.sp)
                Slider(
                    value = limit,
                    onValueChange = { onLimit(it) },
                    onValueChangeFinished = { Prefs.tempLimit = limit; tap(Fx.SELECT) },
                    valueRange = 38f..48f,
                    steps = 9,
                    colors = SliderDefaults.colors(thumbColor = Amber, activeTrackColor = Amber, inactiveTrackColor = Line)
                )
            }
        }

        item {
            Panel {
                SectionTitle("اختصارات النظام")
                val shortcuts = listOf(
                    "التخزين" to Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
                    "توفير الطاقة" to Settings.ACTION_BATTERY_SAVER_SETTINGS,
                    "الشاشة والتحديث" to Settings.ACTION_DISPLAY_SETTINGS,
                    "خيارات المطور" to Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS,
                    "الواي فاي" to Settings.ACTION_WIFI_SETTINGS,
                    "تحسين البطارية" to Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS
                )
                shortcuts.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (label, act) ->
                            XpButton(label, Modifier.weight(1f), ghost = true) { openSettings(ctx, act) }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Text(
                    "نصيحة: في خيارات المطور اجعل مقياس الرسوم المتحركة 0.5x لواجهة أسرع. لتفعيلها اضغط 7 مرات على رقم الإصدار في «حول الهاتف».",
                    color = Mute, fontSize = 13.sp
                )
            }
        }

        item {
            Panel {
                SectionTitle("قائمة التجهيز قبل اللعب")
                checklistItems.forEachIndexed { i, label ->
                    val on = i in checks
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                            tap(Fx.SELECT)
                            if (on) checks.remove(i) else checks.add(i)
                            Prefs.checks = checks.toSet()
                        },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Checkbox(checked = on, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = Ok))
                        Text(label, color = if (on) Mute else Bone)
                    }
                }
                XpButton("إعادة التصفير", Modifier.fillMaxWidth(), ghost = true) {
                    checks.clear()
                    Prefs.checks = emptySet()
                }
            }
        }

        item {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.SettingsIcon, contentDescription = null, tint = Mute)
                    SectionTitle("الإعدادات")
                }
                ToggleRow("الأصوات", "أصوات احترافية عند الضغط على الأزرار", sound) {
                    sound = it
                    Prefs.sound = it
                    Sfx.enabled = it
                    if (it) Sfx.play(Fx.SUCCESS)
                }
                ToggleRow("الاهتزاز", "اهتزاز خفيف مع كل ضغطة", haptics) {
                    haptics = it
                    Prefs.haptics = it
                }
                Text("جرّب الأصوات", color = Mute, fontSize = 13.sp)
                val fxs = listOf(
                    "نقرة" to Fx.CLICK, "اختيار" to Fx.SELECT, "نجاح" to Fx.SUCCESS,
                    "خطأ" to Fx.ERROR, "تعزيز" to Fx.BOOST, "ووش" to Fx.WHOOSH
                )
                fxs.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (label, fx) ->
                            XpButton(label, Modifier.weight(1f), fx = fx, ghost = true) { }
                        }
                    }
                }
            }
        }

        item {
            Panel {
                SectionTitle("ما يفعله التطبيق وما لا يفعله")
                Text("يفعل: يراقب الحرارة والذاكرة والتخزين والاتصال، يكتم الإشعارات، ينهي عمليات الخلفية القابلة للإنهاء، ويوصلك لإعدادات النظام المؤثرة.", color = Mute, fontSize = 14.sp)
                Text("لا يفعل: لا يرفع سرعة المعالج ولا يزيد الإطارات. أندرويد لا يسمح بذلك لأي تطبيق عادي. أكبر تحسين يأتي من خفض الرسوميات داخل اللعبة ومن الشبكة والتبريد.", color = Mute, fontSize = 14.sp)
            }
        }
    }
}
