package com.motionlab.tuning

import android.content.SharedPreferences
import android.os.Bundle
import android.view.animation.PathInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.util.Locale
import kotlin.math.roundToInt
import org.json.JSONObject

data class Labels(val en: String, val pt: String)
private fun labels(en: String, pt: String) = Labels(en, pt)
private val Portuguese = compositionLocalOf { false }
@Composable private fun Labels.text() = if (Portuguese.current) pt else en

private enum class Page(val title: Labels, val depth: Int) {
    Home(labels("Curvexo", "Curvexo"), 0),
    Gestures(labels("Gestures", "Gestos"), 1),
    Advanced(labels("Advanced tuning", "Ajustes avançados"), 2),
    Motion(labels("Icon movement", "Movimento do ícone"), 3),
    Scale(labels("Return scale", "Escala no retorno"), 3),
    Open(labels("Opening curve", "Curva de abertura"), 3),
    Fade(labels("Window transparency", "Transparência da janela"), 3),
    Wallpaper(labels("Wallpaper motion", "Movimento do papel de parede"), 3),
    Profiles(labels("Saved presets", "Presets salvos"), 2),
    Backup(labels("Backup and restore", "Backup e restauração"), 1),
    Appearance(labels("Appearance", "Aparência"), 2),
    InterfaceMotion(labels("Interface motion", "Movimento da interface"), 2),
    Language(labels("Language", "Idioma"), 2),
    Diagnostics(labels("Diagnostics", "Diagnóstico"), 2),
    About(labels("About", "Sobre"), 2),
    Changelog(labels("Changelog", "Histórico de alterações"), 3),
    Licenses(labels("Credits & licenses", "Créditos e licenças"), 3),
    Settings(labels("Settings", "Configurações"), 1),
}

private enum class Control(
    val key: String, val caption: Labels, val default: Float,
    val min: Float, val max: Float, val decimals: Int = 2
) {
    Dx("dx", labels("Horizontal damping", "Amortecimento horizontal"), .82f, .3f, 1f),
    Dy("dy", labels("Vertical damping", "Amortecimento vertical"), .78f, .3f, 1f),
    Sx("sx", labels("Horizontal stiffness", "Rigidez horizontal"), 170f, 60f, 600f, 0),
    Sy("sy", labels("Vertical stiffness", "Rigidez vertical"), 170f, 60f, 600f, 0),
    X1("x1", labels("First point · X", "Primeiro ponto · X"), .2f, 0f, 1f),
    Y1("y1", labels("First point · Y", "Primeiro ponto · Y"), 0f, 0f, 1f),
    X2("x2", labels("Second point · X", "Segundo ponto · X"), .65f, 0f, 1f),
    Y2("y2", labels("Second point · Y", "Segundo ponto · Y"), 1f, 0f, 1f),
    Dz("dz", labels("Scale damping", "Amortecimento da escala"), .82f, .3f, 1f),
    Sz("sz", labels("Scale stiffness", "Rigidez da escala"), 260f, 60f, 600f, 0),
    Duration("duration", labels("Opening duration (ms)", "Duração da abertura (ms)"), 500f, 220f, 950f, 0),
    Ax1("ax1", labels("First point · X", "Primeiro ponto · X"), .2f, 0f, 1f),
    Ay1("ay1", labels("First point · Y", "Primeiro ponto · Y"), 0f, 0f, 1f),
    Ax2("ax2", labels("Second point · X", "Segundo ponto · X"), .65f, 0f, 1f),
    Ay2("ay2", labels("Second point · Y", "Segundo ponto · Y"), 1f, 0f, 1f),
    Finish("alpha_end", labels("Fade completion", "Fim da transparência"), .85f, .25f, 1f),
    Velocity("swipe_response", labels("Swipe response", "Resposta ao swipe"), 0f, 0f, 1f),
    Zoom("wall_zoom", labels("Zoom intensity", "Intensidade do zoom"), 1f, 0f, 2f),
    Blur("wall_blur", labels("Background blur", "Desfoque do fundo"), 1f, 0f, 2f),
    WallDuration("wall_duration", labels("Opening duration override (ms)", "Duração personalizada na abertura (ms)"), 0f, 0f, 950f, 0),
    Wx1("wx1", labels("First point · X", "Primeiro ponto · X"), 0f, 0f, 1f),
    Wy1("wy1", labels("First point · Y", "Primeiro ponto · Y"), 0f, 0f, 1f),
    Wx2("wx2", labels("Second point · X", "Segundo ponto · X"), 1f, 0f, 1f),
    Wy2("wy2", labels("Second point · Y", "Segundo ponto · Y"), 1f, 0f, 1f),
}

private enum class PreviewMode(val caption: Labels, val grid: Int) {
    Opening(labels("Opening", "Abertura"), 5),
    Return(labels("Return to Home", "Retorno à Home"), 6),
    Full(labels("Full cycle", "Ciclo completo"), 4),
}

private val openingControls = setOf(Control.X1, Control.Y1, Control.X2, Control.Y2, Control.Duration)
private val wallpaperControls = listOf(Control.Zoom, Control.Blur, Control.WallDuration,
    Control.Wx1, Control.Wy1, Control.Wx2, Control.Wy2)

private enum class Preset(val speed: Float, val damping: Float, val stiffness: Float) {
    Classic(.56f, .82f, 170f),
    Elegance(.41f, .74f, 150f),
    Dynamic(.86f, .95f, 290f),
    Sweet(.23f, .84f, 115f),
}

private data class StylePreset(
    val title: String, val description: Labels, val fade: Boolean, val anchor: Int,
    val controls: Map<Control, Float>,
)

// Full styles inspired by other launchers. Each one sets every control at once:
// opening, return springs, swipe response, window fade, tracking and wallpaper.
private val stylePresets = listOf(
    StylePreset("One UI 9", labels(
        "Inspired by One UI 9: fast, composed opening and an elegant, high-damping landing.",
        "Inspirado na One UI 9: abertura rápida e composta, com pouso elegante e bem amortecido."),
        fade = false, anchor = -1, controls = mapOf(
            Control.Duration to 380f, Control.X1 to .22f, Control.Y1 to 0f, Control.X2 to 0f, Control.Y2 to 1f,
            Control.Dx to .94f, Control.Dy to .94f, Control.Sx to 230f, Control.Sy to 230f,
            Control.Dz to .92f, Control.Sz to 300f, Control.Velocity to .35f,
            Control.Finish to .85f, Control.Ax1 to .22f, Control.Ay1 to 0f, Control.Ax2 to 0f, Control.Ay2 to 1f,
            Control.Zoom to .55f, Control.Blur to .35f, Control.WallDuration to 340f,
            Control.Wx1 to .22f, Control.Wy1 to 0f, Control.Wx2 to 0f, Control.Wy2 to 1f,
        )),
    StylePreset("HyperOS 4", labels(
        "Inspired by HyperOS 4: glassy, theatrical expansion with strong wallpaper motion and a slight overshoot.",
        "Inspirado no HyperOS 4: expansão vítrea e teatral, papel de parede marcante e leve overshoot."),
        fade = true, anchor = 2, controls = mapOf(
            Control.Duration to 540f, Control.X1 to .16f, Control.Y1 to .72f, Control.X2 to .18f, Control.Y2 to 1f,
            Control.Dx to .72f, Control.Dy to .70f, Control.Sx to 185f, Control.Sy to 175f,
            Control.Dz to .68f, Control.Sz to 240f, Control.Velocity to .65f,
            Control.Finish to .72f, Control.Ax1 to .16f, Control.Ay1 to .72f, Control.Ax2 to .18f, Control.Ay2 to 1f,
            Control.Zoom to 1.45f, Control.Blur to 1.50f, Control.WallDuration to 520f,
            Control.Wx1 to .16f, Control.Wy1 to .72f, Control.Wx2 to .18f, Control.Wy2 to 1f,
        )),
    StylePreset("iOS 27", labels(
        "Inspired by iOS 27: a physical spring with no bounce and a long, soft settle.",
        "Inspirado no iOS 27: mola física sem bounce, com acomodação longa e suave."),
        fade = true, anchor = 1, controls = mapOf(
            Control.Duration to 460f, Control.X1 to .32f, Control.Y1 to .72f, Control.X2 to 0f, Control.Y2 to 1f,
            Control.Dx to .90f, Control.Dy to .90f, Control.Sx to 160f, Control.Sy to 160f,
            Control.Dz to .90f, Control.Sz to 210f, Control.Velocity to .80f,
            Control.Finish to .95f, Control.Ax1 to .32f, Control.Ay1 to .72f, Control.Ax2 to 0f, Control.Ay2 to 1f,
            Control.Zoom to .45f, Control.Blur to .25f, Control.WallDuration to 430f,
            Control.Wx1 to .32f, Control.Wy1 to .72f, Control.Wx2 to 0f, Control.Wy2 to 1f,
        )),
    StylePreset("OriginOS", labels(
        "Inspired by OriginOS: fluid and iOS-like, but springier, with medium-strong wallpaper motion.",
        "Inspirado no OriginOS: fluido, no estilo iOS, mas mais elástico e com papel de parede médio-forte."),
        fade = true, anchor = 2, controls = mapOf(
            Control.Duration to 490f, Control.X1 to .20f, Control.Y1 to .68f, Control.X2 to .12f, Control.Y2 to 1f,
            Control.Dx to .78f, Control.Dy to .76f, Control.Sx to 200f, Control.Sy to 190f,
            Control.Dz to .75f, Control.Sz to 260f, Control.Velocity to .60f,
            Control.Finish to .80f, Control.Ax1 to .20f, Control.Ay1 to .68f, Control.Ax2 to .12f, Control.Ay2 to 1f,
            Control.Zoom to 1.05f, Control.Blur to .95f, Control.WallDuration to 470f,
            Control.Wx1 to .20f, Control.Wy1 to .68f, Control.Wx2 to .12f, Control.Wy2 to 1f,
        )),
)

class MainActivity : ComponentActivity() {
    @Suppress("DEPRECATION")
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val shared = runCatching { getSharedPreferences("motion", MODE_WORLD_READABLE) }
        val prefs = shared.getOrElse { getSharedPreferences("motion", MODE_PRIVATE) }
        val ui = getSharedPreferences("appearance", MODE_PRIVATE)
        setContent {
            var revision by remember { mutableIntStateOf(0) }
            DisposableEffect(ui) {
                val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> revision++ }
                ui.registerOnSharedPreferenceChangeListener(listener)
                onDispose { ui.unregisterOnSharedPreferenceChangeListener(listener) }
            }
            val theme = remember(revision) { ui.getString("theme", "system") }
            val dynamic = remember(revision) { ui.getBoolean("dynamic", false) }
            val contrast = remember(revision) { ui.getBoolean("contrast", false) }
            val dark = when (theme) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
            val base = if (dynamic) {
                if (dark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)
            } else curvexoColors(dark)
            val scheme = if (contrast) base.copy(onSurface = if (dark) Color.White else Color.Black,
                onSurfaceVariant = if (dark) Color.White else Color.Black) else base
            MaterialExpressiveTheme(colorScheme = scheme, motionScheme = MotionScheme.expressive()) { Curvexo(prefs, ui, shared.isSuccess) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun Curvexo(prefs: SharedPreferences, ui: SharedPreferences, vectorReady: Boolean) {
    var page by rememberSaveable { mutableStateOf(Page.Home) }
    var language by remember { mutableStateOf(ui.getString("language", if (ui.getBoolean("portuguese", false)) "pt" else "system")) }
    val pt = language == "pt" || (language == "system" && Locale.getDefault().language == "pt")
    var appearanceRevision by remember { mutableIntStateOf(0) }
    DisposableEffect(ui) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> appearanceRevision++ }
        ui.registerOnSharedPreferenceChangeListener(listener)
        onDispose { ui.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val motionSettings = remember(appearanceRevision) {
        UiMotion(ui.getString("motion", "full") ?: "full",
            ui.getBoolean("elastic", true), ui.getString("preview", "auto") ?: "auto")
    }
    var enabled by remember { mutableStateOf(prefs.getBoolean("enabled", false)) }
    var anchor by remember { mutableIntStateOf(prefs.getInt("tracking_anchor", -1)) }
    var fade by remember { mutableStateOf(prefs.getBoolean("alpha_enabled", false)) }
    var openingPreset by remember { mutableStateOf(prefs.getString("opening_preset", prefs.getString("preset", null))) }
    var returnPreset by remember { mutableStateOf(prefs.getString("return_preset", prefs.getString("preset", null))) }
    val values = remember { mutableStateListOf<Float>().apply {
        addAll(Control.entries.map { prefs.getFloat(it.key, it.default).coerceIn(it.min, it.max) })
    } }
    val snackbar = remember { SnackbarHostState() }
    var message by remember { mutableStateOf<Labels?>(null) }
    val context = LocalContext.current
    val scrollStates = remember { Page.entries.associateWith { ScrollState(0) } }
    var lastGesture by remember { mutableStateOf<String?>(null) }
    var presetsJson by remember { mutableStateOf(ui.getString("saved_presets", "{}") ?: "{}") }
    var connected by remember { mutableStateOf(false) }
    LaunchedEffect(page, enabled) {
        while (page == Page.Home && enabled) {
            connected = LauncherStatusProvider.isConnected()
            lastGesture = if (connected) LauncherStatusProvider.lastGesture() else null
            delay(750)
        }
    }
    var shortcutParent by rememberSaveable { mutableStateOf<Page?>(null) }
    fun open(destination: Page) {
        shortcutParent = if (page == Page.Home && destination in listOf(Page.Profiles, Page.Wallpaper)) destination else null
        page = destination
    }
    val up = {
        page = if (shortcutParent == page) {
            shortcutParent = null
            Page.Home
        } else when (page) {
            Page.Motion, Page.Scale, Page.Open, Page.Fade, Page.Wallpaper -> Page.Advanced
            Page.Appearance, Page.InterfaceMotion, Page.Language, Page.Diagnostics, Page.About -> Page.Settings
            Page.Changelog, Page.Licenses -> Page.About
            Page.Advanced, Page.Profiles -> Page.Gestures
            else -> Page.Home
        }
    }
    BackHandler(page != Page.Home, up)
    fun applyControls(changes: Map<Control, Float>, preset: String? = null) {
        val edit = prefs.edit()
        changes.forEach { (control, value) ->
            val adjusted = if (control.decimals == 0) value.roundToInt().toFloat() else value
            values[control.ordinal] = adjusted
            edit.putFloat(control.key, adjusted)
        }
        if (changes.keys.any { it in openingControls }) openingPreset = preset
        if (changes.keys.any { it !in openingControls && it !in wallpaperControls }) returnPreset = preset
        edit.remove("preset").putString("opening_preset", openingPreset)
            .putString("return_preset", returnPreset).apply()
    }
    fun paceValues(opening: Boolean, speed: Float, preset: Preset? = null): Map<Control, Float> {
        if (opening) return mapOf(Control.Duration to (845 - speed * 610))
        val stiffness = preset?.stiffness ?: (105f + speed * 225f)
        val damping = preset?.damping ?: (.72f + speed * .2f)
        return mapOf(
            Control.Sx to stiffness, Control.Sy to stiffness,
            Control.Sz to (stiffness + 90),
            Control.Dx to damping, Control.Dy to damping, Control.Dz to damping,
        )
    }

    fun applyStyle(style: StylePreset) {
        applyControls(style.controls, style.title)
        fade = style.fade
        anchor = style.anchor
        prefs.edit().putBoolean("alpha_enabled", fade).putInt("tracking_anchor", anchor).apply()
        message = labels("${style.title} style applied", "Estilo ${style.title} aplicado")
    }
    fun surpriseMe() {
        val random = kotlin.random.Random.Default
        fun between(min: Float, max: Float) = min + random.nextFloat() * (max - min)
        val duration = between(340f, 580f)
        val x1 = between(.10f, .35f); val y1 = between(0f, .80f)
        val x2 = between(0f, .30f); val y2 = between(.90f, 1f)
        val damping = between(.68f, .95f)
        val stiffness = between(140f, 280f)
        applyControls(mapOf(
            Control.Duration to duration, Control.X1 to x1, Control.Y1 to y1, Control.X2 to x2, Control.Y2 to y2,
            Control.Dx to damping, Control.Dy to (damping + between(-.03f, .03f)).coerceIn(.68f, .95f),
            Control.Sx to stiffness, Control.Sy to (stiffness + between(-15f, 15f)).coerceIn(140f, 280f),
            Control.Dz to (damping + between(-.04f, .02f)).coerceIn(.68f, .95f),
            Control.Sz to stiffness + between(40f, 90f), Control.Velocity to between(.20f, .85f),
            Control.Finish to between(.70f, .95f),
            Control.Ax1 to x1, Control.Ay1 to y1, Control.Ax2 to x2, Control.Ay2 to y2,
            Control.Zoom to between(.30f, 1.50f), Control.Blur to between(0f, 1.50f),
            Control.WallDuration to (duration + between(-40f, 20f)).coerceIn(300f, 620f),
            Control.Wx1 to x1, Control.Wy1 to y1, Control.Wx2 to x2, Control.Wy2 to y2,
        ))
        fade = random.nextBoolean()
        anchor = random.nextInt(-1, 3)
        prefs.edit().putBoolean("alpha_enabled", fade).putInt("tracking_anchor", anchor).apply()
        message = labels("Surprise style applied — save it if you like it",
            "Estilo surpresa aplicado — salve se gostar")
    }

    val diagnosticExport = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            message = runCatching {
                val blur = context.getSystemService(android.view.WindowManager::class.java)?.isCrossWindowBlurEnabled == true
                checkNotNull(context.contentResolver.openOutputStream(uri)).use {
                    it.write(diagnosticReport(context, enabled, vectorReady, blur).toByteArray(Charsets.UTF_8))
                }
                labels("Report saved", "Relatório salvo")
            }.getOrElse { labels("Couldn't save report", "Não foi possível salvar o relatório") }
        }
    }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            message = runCatching {
                val json = JSONObject().put("version", 1).put("transparency", fade).put("anchor", anchor)
                Control.entries.forEach { json.put(it.key, values[it.ordinal].toDouble()) }
                checkNotNull(context.contentResolver.openOutputStream(uri)).use {
                    it.write(json.toString(2).toByteArray(Charsets.UTF_8))
                }
                labels("Backup saved", "Backup salvo")
            }.getOrElse { labels("Couldn't save backup", "Não foi possível salvar o backup") }
        }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            message = runCatching {
                val json = checkNotNull(context.contentResolver.openInputStream(uri)).use {
                    val data = ByteArray(16_385)
                    var size = 0
                    while (size < data.size) {
                        val count = it.read(data, size, data.size - size)
                        if (count < 0) break
                        size += count
                    }
                    require(size < data.size)
                    JSONObject(String(data, 0, size, Charsets.UTF_8))
                }
                require(json.getInt("version") == 1)
                val restored = Control.entries.associateWith {
                    val value = json.optDouble(it.key, it.default.toDouble()).toFloat()
                    require(value.isFinite() && value in it.min..it.max)
                    value
                }
                val restoredAnchor = json.optInt("anchor", -1)
                require(restoredAnchor in -1..2)
                applyControls(restored)
                anchor = restoredAnchor
                fade = json.optBoolean("transparency", false)
                prefs.edit().putBoolean("alpha_enabled", fade).putInt("tracking_anchor", anchor).apply()
                labels("Backup restored", "Backup restaurado")
            }.getOrElse { labels("This backup is invalid", "Este backup é inválido") }
        }
    }
    CompositionLocalProvider(Portuguese provides pt, MotionOptions provides motionSettings, LocalOverscrollFactory provides null) {
        LaunchedEffect(message) {
            message?.let { snackbar.showSnackbar(if (pt) it.pt else it.en) }
            message = null
        }
        val homeBar = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(canScroll = { page == Page.Home })
        var logoPulse by remember { mutableIntStateOf(0) }
        val launcherOn = enabled && vectorReady
        val bx1 = values[Control.X1.ordinal]
        val by1 = values[Control.Y1.ordinal]
        val bx2 = values[Control.X2.ordinal]
        val by2 = values[Control.Y2.ordinal]
        val heroCurve = remember(bx1, by1, bx2, by2) { PathInterpolator(bx1, by1, bx2, by2) }
        Scaffold(
            modifier = Modifier.nestedScroll(homeBar.nestedScrollConnection),
            topBar = {
                if (page == Page.Home || page == Page.About) {
                    LargeTopAppBar(
                        title = { Text(page.title.text()) },
                        navigationIcon = {
                            if (page == Page.About) IconButton(onClick = up) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, labels("Back", "Voltar").text())
                            }
                        },
                        actions = {
                            ExpressiveLogo(logoPulse) { logoPulse++ }
                            Spacer(Modifier.width(14.dp))
                        },
                        scrollBehavior = homeBar,
                    )
                } else {
                    TopAppBar(title = {
                        AnimatedContent(targetState = page, label = "Page title",
                            transitionSpec = {
                                val direction = if (targetState.depth > initialState.depth) 1 else -1
                                (slideInVertically(tween(260)) { it * direction } + fadeIn(tween(140))) togetherWith
                                    (slideOutVertically(tween(180)) { -it * direction } + fadeOut(tween(110)))
                            }) { destination ->
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                DestinationIcon(destination)
                                Text(destination.title.text(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }, navigationIcon = {
                        IconButton(onClick = up) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, labels("Back", "Voltar").text())
                        }
                    })
                }
            },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            AnimatedContent(
                targetState = page,
                modifier = Modifier.fillMaxSize().padding(padding),
                transitionSpec = {
                    if (motionSettings.intensity == "off") return@AnimatedContent (
                        androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None)
                    val forward = targetState.depth > initialState.depth
                    val enter = slideInVertically(tween(320, easing = FastOutSlowInEasing)) {
                        if (motionSettings.intensity == "reduced") 0 else if (forward) it / 12 else -it / 22
                    } + fadeIn(tween(190, delayMillis = 45))
                    val exit = slideOutVertically(tween(210, easing = FastOutSlowInEasing)) {
                        if (motionSettings.intensity == "reduced") 0 else if (forward) -it / 22 else it / 12
                    } + fadeOut(tween(150))
                    (enter togetherWith exit).using(SizeTransform(clip = false)).apply {
                        targetContentZIndex = targetState.depth.toFloat()
                    }
                },
                label = "Curvexo navigation",
            ) { screen ->
                Column(
                    Modifier.fillMaxSize().elasticEdges()
                        .verticalScroll(scrollStates.getValue(screen)).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (screen) {
                        Page.Home -> {
                            LauncherCard(launcherOn, vectorReady, connected, lastGesture, homeEntrance(0)) {
                                enabled = it
                                if (!it) LauncherStatusProvider.clear()
                                connected = false
                                prefs.edit().putBoolean("enabled", it).apply()
                                if (it) logoPulse++
                            }
                            Route(Page.Gestures, labels(
                                "Opening · ${openingPreset ?: "Custom"}\nReturn · ${returnPreset ?: "Custom"}",
                                "Abertura · ${openingPreset ?: "Personalizado"}\nRetorno · ${returnPreset ?: "Personalizado"}"),
                                modifier = homeEntrance(1), heroTiming = values[Control.Duration.ordinal].roundToInt(),
                                heroDamping = values[Control.Dz.ordinal], heroStiffness = values[Control.Sz.ordinal],
                                heroCurve = heroCurve,
                            ) { open(Page.Gestures) }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                HomeShortcut(Page.Profiles, labels("Save and switch styles", "Salve e troque de estilo"),
                                    Modifier.weight(1f).then(homeEntrance(2))) { open(Page.Profiles) }
                                HomeShortcut(Page.Wallpaper, labels("Zoom, curves and blur", "Zoom, curvas e desfoque"),
                                    Modifier.weight(1f).then(homeEntrance(3))) { open(Page.Wallpaper) }
                            }
                            Spacer(Modifier.height(12.dp))
                            SectionTitle(labels("Preferences", "Preferências"))
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Route(Page.Backup, labels("Export and import animation settings", "Exporte e importe os ajustes de animação"),
                                    groupIndex = 0, groupSize = 2, modifier = homeEntrance(4)) { open(Page.Backup) }
                                Route(Page.Settings, labels("App language and reset", "Idioma do app e restauração"),
                                    groupIndex = 1, groupSize = 2, modifier = homeEntrance(5)) { open(Page.Settings) }
                            }
                        }
                        Page.Gestures -> {
                            var mode by rememberSaveable { mutableStateOf(PreviewMode.Full) }
                            var adjustOpening by rememberSaveable { mutableStateOf(true) }
                            var previewSpeed by remember(mode, adjustOpening) { mutableStateOf<Float?>(null) }
                            val selected = if (adjustOpening) openingPreset else returnPreset
                            val current = Preset.entries.firstOrNull { it.name == selected }?.speed
                                ?: (if (adjustOpening) (845f - values[Control.Duration.ordinal]) / 610f
                                    else (values[Control.Sx.ordinal] - 105f) / 225f).coerceIn(0f, 1f)
                            val draft = values.toFloatArray()
                            previewSpeed?.let { speed ->
                                paceValues(adjustOpening, speed).forEach { (control, value) -> draft[control.ordinal] = value }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PreviewMode.entries.forEach { option ->
                                    FilterChip(selected = mode == option, onClick = { mode = option },
                                        label = { Text(option.caption.text()) })
                                }
                            }
                            key(mode) {
                                LiveGrid(mode.grid, draft, page == screen, mode.caption.text(), 180, fade)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(labels("Reference", "Referência").text(), color = MaterialTheme.colorScheme.tertiary)
                                Text(labels("Your adjustment", "Seu ajuste").text(), color = MaterialTheme.colorScheme.primary)
                            }
                            SectionTitle(labels("Style presets", "Presets de estilo"))
                            Text(labels(
                                "Complete styles inspired by other systems. One tap sets opening, return, fade and wallpaper together.",
                                "Estilos completos inspirados em outros sistemas. Um toque ajusta abertura, retorno, transparência e papel de parede juntos.").text(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            stylePresets.forEach { style ->
                                StylePresetCard(style,
                                    selected = openingPreset == style.title && returnPreset == style.title) {
                                    applyStyle(style)
                                }
                            }
                            OutlinedButton(onClick = { surpriseMe() }) {
                                Text(labels("Surprise me", "Surpreenda-me").text())
                            }
                            SectionTitle(labels("Animation profiles", "Perfis de animação"))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(PreviewMode.Opening, PreviewMode.Return).forEach { option ->
                                    val opening = option == PreviewMode.Opening
                                    FilterChip(selected = adjustOpening == opening, onClick = {
                                        adjustOpening = opening
                                        if (mode != PreviewMode.Full) mode = option
                                    }, label = { Text(option.caption.text()) })
                                }
                            }
                            PresetButtons(if (previewSpeed == null) selected else null) { preset ->
                                applyControls(paceValues(adjustOpening, preset.speed, preset), preset.name)
                            }
                            ElevatedCard(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(labels("Animation pace", "Ritmo da animação").text(), style = MaterialTheme.typography.titleMedium)
                                    MotionSlider(value = previewSpeed ?: current, range = 0f..1f,
                                        onChange = { previewSpeed = it },
                                        onFinish = { previewSpeed?.let { applyControls(paceValues(adjustOpening, it)) }; previewSpeed = null })
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(labels("Soft", "Suave").text())
                                        Text(labels("Fast", "Rápido").text())
                                    }
                                }
                            }
                            TextButton(onClick = {
                                applyControls(Control.entries.filter {
                                    it !in wallpaperControls && (it in openingControls) == adjustOpening
                                }.associateWith { it.default })
                                if (!adjustOpening) {
                                    fade = false
                                    anchor = -1
                                    prefs.edit().putBoolean("alpha_enabled", false)
                                        .putInt("tracking_anchor", -1).apply()
                                }
                            }) {
                                Text(labels("Reset this profile", "Restaurar este perfil").text())
                            }
                            Route(Page.Profiles, labels("Save, rename and reuse your settings", "Salve, renomeie e reutilize seus ajustes")) { open(Page.Profiles) }
                            Route(Page.Advanced, labels("Motion, scale and curves", "Movimento, escala e curvas")) { open(Page.Advanced) }
                        }
                        Page.Advanced -> {
                            SectionTitle(labels("Transition controls", "Controles de transição"))
                            val routes = listOf(
                                Page.Motion to labels("Spring response on each axis", "Resposta da mola em cada eixo"),
                                Page.Scale to labels("How the window shrinks", "Como a janela encolhe"),
                                Page.Open to labels("Timing and easing", "Duração e curva"),
                                Page.Fade to labels("Fade into the app icon", "Transparência ao voltar ao ícone"),
                                Page.Wallpaper to labels("Zoom, timing and background blur", "Zoom, duração e desfoque do fundo"),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                routes.forEachIndexed { index, (destination, caption) ->
                                    Route(destination, caption, index, routes.size) { open(destination) }
                                }
                            }
                        }
                        Page.Profiles -> SavedPresets(presetsJson, onUpdate = {
                            presetsJson = it
                            ui.edit().putString("saved_presets", it).apply()
                        }, capture = {
                            JSONObject().put("fade", fade).put("anchor", anchor).also { preset ->
                                Control.entries.forEach { preset.put(it.key, values[it.ordinal].toDouble()) }
                            }
                        }, load = { preset ->
                            applyControls(Control.entries.associateWith {
                                preset.optDouble(it.key, it.default.toDouble()).toFloat().coerceIn(it.min, it.max)
                            })
                            fade = preset.optBoolean("fade")
                            anchor = preset.optInt("anchor", -1)
                            prefs.edit().putBoolean("alpha_enabled", fade).putInt("tracking_anchor", anchor).apply()
                            message = labels("Preset applied", "Preset aplicado")
                        }, onMessage = { message = it })
                        Page.Wallpaper -> {
                            Text(labels("Zoom and blur follow the launcher’s depth. Blur requires system support. Set duration to 0 to use launcher timing.",
                                "Zoom e desfoque seguem a profundidade do launcher. O desfoque depende do sistema. Use duração 0 para manter o tempo do launcher.").text())
                            val windowManager = remember(context) {
                                context.getSystemService(android.view.WindowManager::class.java)
                            }
                            var systemBlur by remember(windowManager) {
                                mutableStateOf(windowManager?.isCrossWindowBlurEnabled == true)
                            }
                            DisposableEffect(windowManager) {
                                val listener = java.util.function.Consumer<Boolean> { systemBlur = it }
                                windowManager?.addCrossWindowBlurEnabledListener(context.mainExecutor, listener)
                                onDispose { windowManager?.removeCrossWindowBlurEnabledListener(listener) }
                            }
                            if (!systemBlur) {
                                Text(labels("System background blur is unavailable right now. The preview still works.",
                                    "O desfoque de fundo do sistema está indisponível no momento. A prévia continua funcionando.").text(),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            val points = listOf(Control.Wx1, Control.Wy1, Control.Wx2, Control.Wy2)
                            CurveEditor(points.map { values[it.ordinal] }) { index, point ->
                                applyControls(mapOf(points[index * 2] to point.x, points[index * 2 + 1] to point.y))
                            }
                            WallpaperSample(
                                points.map { values[it.ordinal] },
                                values[Control.Zoom.ordinal], values[Control.Blur.ordinal],
                                values[Control.WallDuration.ordinal].roundToInt(), page == screen,
                            )
                            wallpaperControls.forEach { control ->
                                SettingSlider(control, values[control.ordinal], { values[control.ordinal] = it },
                                    { applyControls(mapOf(control to values[control.ordinal])) })
                            }
                            TextButton(onClick = {
                                applyControls(wallpaperControls.associateWith { it.default })
                            }) { Text(labels("Restore defaults", "Restaurar padrões").text()) }
                        }
                        Page.Motion, Page.Scale, Page.Open, Page.Fade -> {
                            val mode = when (screen) { Page.Motion -> 0; Page.Scale -> 1; Page.Open -> 2; else -> 3 }
                            val description = if (screen == Page.Motion)
                                labels("Tap to replay the spring response", "Toque para repetir a resposta da mola")
                            else labels("Reference and custom animation", "Animação de referência e personalizada")
                            val colors = MaterialTheme.colorScheme
                            LiveGrid(mode, values.toFloatArray(), page == screen, description.text(), 205)
                            if (mode == 0) Text(description.text(), color = colors.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall)
                            if (mode != 0) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(labels("Reference", "Referência").text(), color = colors.tertiary)
                                Text(labels("Your adjustment", "Seu ajuste").text(), color = colors.primary)
                            }
                            if (screen == Page.Fade) SwitchCard(
                                labels("Override window fade", "Personalizar transparência"),
                                labels("Quickstep return animation", "Animação de retorno do Quickstep"),
                                fade, true
                            ) { fade = it; prefs.edit().putBoolean("alpha_enabled", it).apply() }
                            if (screen == Page.Motion) {
                                Text(labels("Vertical tracking anchor", "Âncora vertical do gesto").text(),
                                    style = MaterialTheme.typography.titleMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(labels("Automatic", "Automática"), labels("Top", "Topo"),
                                        labels("Center", "Centro"), labels("Bottom", "Base")).forEachIndexed { index, title ->
                                        val id = index - 1
                                        FilterChip(anchor == id, {
                                            anchor = id
                                            prefs.edit().putInt("tracking_anchor", id).apply()
                                        }, { Text(title.text()) })
                                    }
                                }
                            }
                            if (screen == Page.Open || screen == Page.Fade) {
                                val points = if (screen == Page.Open) listOf(Control.X1, Control.Y1, Control.X2, Control.Y2)
                                    else listOf(Control.Ax1, Control.Ay1, Control.Ax2, Control.Ay2)
                                CurveEditor(points.map { values[it.ordinal] }) { index, point ->
                                    applyControls(mapOf(points[index * 2] to point.x, points[index * 2 + 1] to point.y))
                                }
                            }
                            val controls = when (screen) {
                                Page.Motion -> listOf(Control.Dx, Control.Dy, Control.Sx, Control.Sy, Control.Velocity)
                                Page.Scale -> listOf(Control.Dz, Control.Sz)
                                Page.Open -> listOf(Control.Duration, Control.X1, Control.Y1, Control.X2, Control.Y2)
                                else -> listOf(Control.Finish, Control.Ax1, Control.Ay1, Control.Ax2, Control.Ay2)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                controls.forEachIndexed { index, control ->
                                    Surface(shape = connectedShape(index, controls.size),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                            SettingSlider(control, values[control.ordinal],
                                            { values[control.ordinal] = it },
                                                { applyControls(mapOf(control to values[control.ordinal])) })
                                        }
                                    }
                                }
                            }
                            TextButton(onClick = { applyControls(controls.associateWith { it.default }) }) {
                                Text(labels("Restore defaults", "Restaurar padrões").text())
                            }
                        }
                        Page.Backup -> {
                            Button(onClick = { export.launch("Curvexo-settings.json") }) {
                                Text(labels("Export settings", "Exportar ajustes").text())
                            }
                            OutlinedButton(onClick = { restore.launch(arrayOf("application/json", "text/plain")) }) {
                                Text(labels("Import settings", "Importar ajustes").text())
                            }
                        }
                        Page.Appearance -> {
                            PreferenceChoices(labels("Theme", "Tema"), ui, "theme", "system",
                                listOf("system" to labels("System", "Sistema"), "light" to labels("Light", "Claro"), "dark" to labels("Dark", "Escuro")))
                            PreferenceSwitch(labels("Dynamic colors", "Cores dinâmicas"), labels("Use your Android wallpaper palette", "Usar a paleta do papel de parede"), ui, "dynamic", false)
                            PreferenceSwitch(labels("Higher contrast", "Maior contraste"), labels("Stronger text contrast", "Mais contraste no texto"), ui, "contrast", false)
                            var resetAppearance by remember { mutableStateOf(false) }
                            OutlinedButton(onClick = { resetAppearance = true }) { Text(labels("Reset appearance", "Restaurar aparência").text()) }
                            if (resetAppearance) AlertDialog(onDismissRequest = { resetAppearance = false },
                                title = { Text(labels("Reset appearance?", "Restaurar aparência?").text()) },
                                confirmButton = { TextButton(onClick = {
                                    ui.edit().remove("theme").remove("dynamic").remove("contrast").apply()
                                    resetAppearance = false
                                }) { Text(labels("Reset", "Restaurar").text()) } },
                                dismissButton = { TextButton(onClick = { resetAppearance = false }) { Text(labels("Cancel", "Cancelar").text()) } })
                        }
                        Page.InterfaceMotion -> {
                            PreferenceChoices(labels("Animation intensity", "Intensidade das animações"), ui, "motion", "full",
                                listOf("full" to labels("Expressive", "Expressivo"), "reduced" to labels("Reduced", "Reduzido"), "off" to labels("Off", "Desativado")))
                            PreferenceSwitch(labels("Elastic scrolling", "Rolagem elástica"), labels("Spring response at scroll edges", "Mola nos limites da rolagem"), ui, "elastic", true)
                            PreferenceChoices(labels("Preview playback", "Reprodução das prévias"), ui, "preview", "auto",
                                listOf("auto" to labels("Automatic", "Automática"), "tap" to labels("On tap", "Ao tocar"), "paused" to labels("Paused", "Pausada")))
                            Text(labels("Android’s animation duration scale is respected by the interface. Interface controls affect Curvexo.",
                                "A interface respeita a escala de duração de animações do Android. Estes controles afetam o Curvexo.").text(),
                                style = MaterialTheme.typography.bodySmall)
                        }
                        Page.Language -> {
                            listOf("system" to labels("System language", "Idioma do sistema"),
                                "en" to labels("English", "English"), "pt" to labels("Português", "Português")).forEach { (id, title) ->
                                FilterChip(language == id, {
                                    language = id
                                    ui.edit().putString("language", id).apply()
                                }, label = { Text(title.text()) })
                            }
                        }
                        Page.Diagnostics -> {
                            val manager = context.getSystemService(android.view.WindowManager::class.java)
                            var blurAvailable by remember { mutableStateOf(manager?.isCrossWindowBlurEnabled == true) }
                            DisposableEffect(manager) {
                                val listener = java.util.function.Consumer<Boolean> { blurAvailable = it }
                                manager?.addCrossWindowBlurEnabledListener(context.mainExecutor, listener)
                                onDispose { manager?.removeCrossWindowBlurEnabledListener(listener) }
                            }
                            val report = diagnosticReport(context, enabled, vectorReady, blurAvailable)
                            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                Text(report, Modifier.padding(18.dp), style = MaterialTheme.typography.bodyMedium)
                            }
                            Text(labels("Hook status confirms a launcher callback. A blur request still needs visual verification.",
                                "O estado do hook confirma uma resposta do launcher. O pedido de blur ainda precisa de verificação visual.").text(),
                                style = MaterialTheme.typography.bodySmall)
                            Button(onClick = { diagnosticExport.launch("Curvexo-diagnostics.txt") }) {
                                Text(labels("Export report", "Exportar relatório").text())
                            }
                        }
                        Page.About -> {
                            ElevatedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(36.dp)) {
                                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    MorphingBrand()
                                    Text("Curvexo", style = MaterialTheme.typography.headlineLarge)
                                    SuggestionChip(onClick = { open(Page.Changelog) }, label = { Text("1.1.0 · #17") })
                                    Text(labels("Shape the way your launcher moves.", "Dê forma ao movimento do seu launcher.").text(),
                                        style = MaterialTheme.typography.bodyMedium)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        listOf(Page.Changelog, Page.Diagnostics).forEachIndexed { index, target ->
                                            Surface(onClick = { open(target) }, modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(topStart = if (index == 0) 30.dp else 5.dp,
                                                    bottomStart = if (index == 0) 30.dp else 5.dp,
                                                    topEnd = 5.dp, bottomEnd = 5.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer) {
                                                Column(Modifier.padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Icon(routeIcon(target), null, Modifier.size(21.dp))
                                                    Text(if (target == Page.Changelog) labels("Changes", "Novidades").text()
                                                        else labels("Diagnostics", "Diagnóstico").text(), style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                        Surface(onClick = {
                                            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                                                android.net.Uri.parse("https://github.com/ferrdishx")))
                                        }, modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp,
                                                topEnd = 30.dp, bottomEnd = 30.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer) {
                                            Column(Modifier.padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(painterResource(R.drawable.github_mark), null, Modifier.size(21.dp))
                                                Text("GitHub", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                            Route(Page.Changelog, labels("Style presets and more", "Presets de estilo e mais")) { open(Page.Changelog) }
                            SectionTitle(labels("Created by", "Criado por"))
                            CreatorProfile()
                            Route(Page.Licenses, labels("Libraries and acknowledgements", "Bibliotecas e agradecimentos")) { open(Page.Licenses) }
                        }
                        Page.Changelog -> {
                            Text("1.1.0", style = MaterialTheme.typography.headlineMedium)
                            Text(labels("Style presets", "Presets de estilo").text(),
                                style = MaterialTheme.typography.titleLarge)
                            Text(labels("Complete styles inspired by One UI 9, HyperOS 4, iOS 27 and OriginOS — one tap sets opening, return, fade, tracking and wallpaper together.",
                                "Estilos completos inspirados na One UI 9, no HyperOS 4, no iOS 27 e no OriginOS — um toque ajusta abertura, retorno, transparência, rastreamento e papel de parede juntos.").text())
                            Text(labels("Surprise me generates a random style within safe ranges, and saved presets can now be exported and imported as a shareable preset pack.",
                                "O Surpreenda-me gera um estilo aleatório dentro de faixas seguras, e os presets salvos agora podem ser exportados e importados como um pacote compartilhável.").text())
                            Text(labels("Interface and documentation in English and Portuguese. The signed release updates directly over 1.0.0.",
                                "Interface e documentação em inglês e português. A versão assinada atualiza diretamente sobre a 1.0.0.").text())
                            Text("1.0.0", style = MaterialTheme.typography.headlineMedium)
                            Text(labels("First stable release", "Primeira versão estável").text(),
                                style = MaterialTheme.typography.titleLarge)
                            Text(labels("Independent opening and return profiles, spring controls, visual Bézier editors and live previews.",
                                "Perfis independentes de abertura e retorno, controles de mola, editores Bézier visuais e prévias animadas.").text())
                            Text(labels("Wallpaper zoom and blur controls, saved presets and settings backup.",
                                "Controles de zoom e desfoque do papel de parede, presets salvos e backup dos ajustes.").text())
                            Text(labels("Material 3 Expressive interface with themes, motion preferences, English and Portuguese, and diagnostic export.",
                                "Interface Material 3 Expressive com temas, preferências de movimento, inglês e português e exportação de diagnóstico.").text())
                        }
                        Page.Licenses -> {
                            Text(labels("Built with", "Desenvolvido com").text(), style = MaterialTheme.typography.headlineSmall)
                            Text("AndroidX · Jetpack Compose · Material 3\nApache License 2.0")
                            TextButton(onClick = { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse("https://www.apache.org/licenses/LICENSE-2.0"))) }) {
                                Text(labels("Read Apache License 2.0", "Ler Apache License 2.0").text())
                            }
                            Text("Xposed API · rovo89\nApache License 2.0")
                            Text(labels("Interface references\nMaterial Design 3 Expressive\nPixel Launcher Enhanced",
                                "Referências de interface\nMaterial Design 3 Expressive\nPixel Launcher Enhanced").text())
                        }
                        Page.Settings -> {
                            SectionTitle(labels("Make it yours", "Do seu jeito"))
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Route(Page.Appearance, labels("Theme, palette and contrast", "Tema, paleta e contraste"), 0, 3) { open(Page.Appearance) }
                                Route(Page.InterfaceMotion, labels("Motion and live previews", "Movimento e prévias"), 1, 3) { open(Page.InterfaceMotion) }
                                Route(Page.Language, labels("System, English or Portuguese", "Sistema, inglês ou português"), 2, 3) { open(Page.Language) }
                            }
                            SectionTitle(labels("Tools & information", "Ferramentas e informações"))
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Route(Page.Diagnostics, labels("Launcher status and test report", "Estado do launcher e relatório"), 0, 2) { open(Page.Diagnostics) }
                                Route(Page.About, labels("Curvexo, releases and credits", "Curvexo, versões e créditos"), 1, 2) { open(Page.About) }
                            }
                            var reset by remember { mutableStateOf(false) }
                            OutlinedButton(onClick = { reset = true }) { Text(labels("Reset animation settings", "Redefinir ajustes de animação").text()) }
                            if (reset) AlertDialog(
                                onDismissRequest = { reset = false },
                                title = { Text(labels("Reset animation settings?", "Redefinir ajustes de animação?").text()) },
                                confirmButton = {
                                    TextButton(onClick = {
                                        applyControls(Control.entries.associateWith { it.default })
                                        fade = false
                                        anchor = -1
                                        prefs.edit().putBoolean("alpha_enabled", false).remove("tracking_anchor").apply()
                                        reset = false
                                    }) { Text(labels("Reset", "Redefinir").text()) }
                                },
                                dismissButton = {
                                    TextButton(onClick = { reset = false }) { Text(labels("Cancel", "Cancelar").text()) }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperSample(points: List<Float>, zoom: Float, blur: Float, duration: Int, active: Boolean) {
    val curve = remember(points) { PathInterpolator(points[0], points[1], points[2], points[3]) }
    val playhead = remember { Animatable(0f) }
    val density = LocalDensity.current.density
    val blurLevels = remember(density) {
        (1..12).map { BlurEffect(it * density, it * density) }
    }
    val colors = MaterialTheme.colorScheme
    val playback = MotionOptions.current.preview
    var replay by remember { mutableIntStateOf(0) }
    LaunchedEffect(duration, active, playback, replay) {
        if (!active || playback == "paused" || (playback == "tap" && replay == 0)) return@LaunchedEffect
        val time = if (duration == 0) 450 else duration.coerceAtLeast(120)
        while (true) {
            playhead.animateTo(1f, tween(time, easing = LinearEasing))
            delay(210)
            playhead.animateTo(0f, tween(time, easing = LinearEasing))
            delay(400)
            if (playback == "tap") break
        }
    }
    val description = labels("Simulated wallpaper preview", "Prévia simulada do papel de parede").text()
    Box(Modifier.fillMaxWidth().height(126.dp).clip(RoundedCornerShape(24.dp))
        .semantics { contentDescription = description }.clickable(enabled = playback == "tap") { replay++ }) {
        Canvas(Modifier.matchParentSize().graphicsLayer {
            val strength = curve.getInterpolation(playhead.value)
            scaleX = 1f + .16f * zoom * strength
            scaleY = scaleX
            val level = (6 * blur * playhead.value).roundToInt().coerceIn(0, 12)
            renderEffect = blurLevels.getOrNull(level - 1)
        }) {
            drawRect(colors.primaryContainer)
            val span = size.width
            drawCircle(colors.tertiary, span * .31f, Offset(span * .18f, size.height * .86f))
            drawCircle(colors.secondary, span * .26f, Offset(span * .72f, -size.height * .18f))
            drawCircle(colors.primary, span * .21f, Offset(span * .88f, size.height * 1.12f))
        }
        Text(description, Modifier.align(Alignment.BottomStart).padding(10.dp)
            .background(colors.surface, RoundedCornerShape(20.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun CurveEditor(points: List<Float>, onMove: (Int, Offset) -> Unit) {
    val current by rememberUpdatedState(points)
    val move by rememberUpdatedState(onMove)
    val colors = MaterialTheme.colorScheme
    val description = labels("Drag the two Bézier control points", "Arraste os dois pontos de controle Bézier").text()
    Text(description, style = MaterialTheme.typography.bodySmall)
    Canvas(Modifier.fillMaxWidth().height(156.dp)
        .background(colors.surfaceContainerLow, RoundedCornerShape(20.dp))
        .semantics { contentDescription = description }
        .pointerInput(Unit) {
            val inset = 18.dp.toPx()
            var handle = 0
            detectDragGestures(onDragStart = { start ->
                val w = (size.width - 2 * inset).coerceAtLeast(1f)
                val h = (size.height - 2 * inset).coerceAtLeast(1f)
                val p = Offset((start.x - inset) / w, 1f - (start.y - inset) / h)
                handle = (0..1).minBy { (p - Offset(current[it * 2], current[it * 2 + 1])).getDistanceSquared() }
            }) { change, _ ->
                change.consume()
                val w = (size.width - 2 * inset).coerceAtLeast(1f)
                val h = (size.height - 2 * inset).coerceAtLeast(1f)
                move(handle, Offset(((change.position.x - inset) / w).coerceIn(0f, 1f),
                    (1f - (change.position.y - inset) / h).coerceIn(0f, 1f)))
            }
        }) {
        val inset = 18.dp.toPx()
        fun point(x: Float, y: Float) = Offset(inset + x * (size.width - 2 * inset),
            size.height - inset - y * (size.height - 2 * inset))
        val start = point(0f, 0f)
        val end = point(1f, 1f)
        val first = point(points[0], points[1])
        val second = point(points[2], points[3])
        drawLine(colors.outlineVariant, start, end, 1.dp.toPx())
        drawLine(colors.outline, start, first, 1.dp.toPx())
        drawLine(colors.outline, end, second, 1.dp.toPx())
        drawPath(Path().apply {
            moveTo(start.x, start.y)
            cubicTo(first.x, first.y, second.x, second.y, end.x, end.y)
        }, colors.primary, style = Stroke(3.dp.toPx()))
        drawCircle(colors.tertiary, 7.dp.toPx(), first)
        drawCircle(colors.primary, 7.dp.toPx(), second)
    }
}

@Composable
private fun StylePresetCard(style: StylePreset, selected: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurface) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(style.title, style = MaterialTheme.typography.titleMedium)
                Text(style.description.text(), style = MaterialTheme.typography.bodySmall)
            }
            if (selected) {
                Icon(Icons.Filled.Star, labels("Active style", "Estilo ativo").text())
                Text(labels("Active", "Ativo").text(), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun SavedPresets(raw: String, onUpdate: (String) -> Unit,
    capture: () -> JSONObject, load: (JSONObject) -> Unit, onMessage: (Labels) -> Unit,
) {
    val presets = remember(raw) { runCatching { JSONObject(raw) }.getOrElse { JSONObject() } }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val exportPack = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            onMessage(runCatching {
                val pack = JSONObject().put("type", "curvexo-preset-pack").put("version", 1)
                    .put("presets", JSONObject(raw))
                checkNotNull(context.contentResolver.openOutputStream(uri)).use {
                    it.write(pack.toString(2).toByteArray(Charsets.UTF_8))
                }
                labels("Preset pack exported", "Pacote de presets exportado")
            }.getOrElse { labels("Couldn't export preset pack", "Não foi possível exportar o pacote de presets") })
        }
    }
    val importPack = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onMessage(runCatching {
                val root = checkNotNull(context.contentResolver.openInputStream(uri)).use {
                    val data = ByteArray(262_145)
                    var size = 0
                    while (size < data.size) {
                        val count = it.read(data, size, data.size - size)
                        if (count < 0) break
                        size += count
                    }
                    require(size < data.size)
                    JSONObject(String(data, 0, size, Charsets.UTF_8))
                }
                val incoming = root.optJSONObject("presets") ?: root
                require(incoming.length() in 1..100)
                val merged = JSONObject(raw)
                var imported = 0
                incoming.keys().forEach { key ->
                    val name = key.trim()
                    val preset = incoming.optJSONObject(key)
                    require(name.isNotEmpty() && name.length <= 40 && preset != null)
                    Control.entries.forEach { control ->
                        if (preset.has(control.key)) {
                            val value = preset.getDouble(control.key).toFloat()
                            require(value.isFinite() && value in control.min..control.max)
                        }
                    }
                    require(preset.optInt("anchor", -1) in -1..2)
                    var target = name
                    var index = 2
                    while (merged.has(target)) target = "$name (${index++})"
                    merged.put(target, preset)
                    imported++
                }
                onUpdate(merged.toString())
                labels("$imported preset(s) imported", "$imported preset(s) importado(s)")
            }.getOrElse { labels("This preset pack is invalid", "Este pacote de presets é inválido") })
        }
    }
    Button(onClick = { editing = ""; name = "" }) { Text(labels("Save current settings", "Salvar ajustes atuais").text()) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(enabled = presets.length() > 0,
            onClick = { exportPack.launch("Curvexo-presets.json") }) {
            Text(labels("Export preset pack", "Exportar pacote").text())
        }
        OutlinedButton(onClick = { importPack.launch(arrayOf("application/json", "text/plain")) }) {
            Text(labels("Import preset pack", "Importar pacote").text())
        }
    }
    if (presets.length() == 0) {
        Text(labels("Your saved presets will appear here.", "Seus presets salvos aparecerão aqui.").text())
    }
    presets.keys().asSequence().sorted().forEach { key ->
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text(key, style = MaterialTheme.typography.titleMedium)
                Row {
                    TextButton(onClick = { load(presets.getJSONObject(key)) }) {
                        Text(labels("Apply", "Aplicar").text())
                    }
                    TextButton(onClick = { editing = key; name = key }) {
                        Text(labels("Rename", "Renomear").text())
                    }
                    TextButton(onClick = {
                        val copy = JSONObject(raw)
                        var index = 2
                        while (copy.has("$key ($index)")) index++
                        copy.put("$key ($index)", presets.getJSONObject(key))
                        onUpdate(copy.toString())
                    }) { Text(labels("Duplicate", "Duplicar").text()) }
                }
            }
        }
    }
    editing?.let { original ->
        val candidate = name.trim()
        AlertDialog(onDismissRequest = { editing = null },
            title = { Text(if (original.isEmpty()) labels("Save preset", "Salvar preset").text()
                else labels("Rename preset", "Renomear preset").text()) },
            text = { OutlinedTextField(name, { name = it.take(40) }, singleLine = true,
                label = { Text(labels("Name", "Nome").text()) }) },
            confirmButton = {
                TextButton(enabled = candidate.isNotEmpty() && (!presets.has(candidate) || candidate == original),
                    onClick = {
                        val copy = JSONObject(raw)
                        val snapshot = if (original.isEmpty()) capture() else copy.remove(original)
                        copy.put(candidate, snapshot)
                        onUpdate(copy.toString())
                        editing = null
                    }) { Text(labels("Save", "Salvar").text()) }
            }, dismissButton = {
                TextButton(onClick = { editing = null }) { Text(labels("Cancel", "Cancelar").text()) }
            })
    }
}

@Composable
private fun SettingSlider(control: Control, value: Float, onChange: (Float) -> Unit, onFinish: () -> Unit) {
    val format = "%.${control.decimals}f"
    val locale = if (Portuguese.current) Locale.forLanguageTag("pt-BR") else Locale.US
    val title = control.caption.text()
    val interaction = remember { MutableInteractionSource() }
    val dragging by interaction.collectIsDraggedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val engaged = dragging || pressed
    val emphasis by animateFloatAsState(if (engaged) 1.08f else 1f,
        spring(dampingRatio = .65f, stiffness = 380f), label = "Slider value")
    val colors = MaterialTheme.colorScheme
    val chip by animateColorAsState(
        if (engaged) colors.primaryContainer else colors.surfaceContainerHigh,
        tween(140), label = "Value container",
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Surface(Modifier.graphicsLayer { scaleX = emphasis; scaleY = emphasis },
            color = chip, shape = CircleShape) {
            Text(String.format(locale, format, value),
                Modifier.padding(horizontal = 10.dp, vertical = 4.dp), color = colors.primary)
        }
    }
    MotionSlider(value, control.min..control.max, onChange, onFinish, interaction,
        Modifier.semantics { contentDescription = title })
}

@Composable
private fun MotionSlider(value: Float, range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit, onFinish: () -> Unit,
    interaction: MutableInteractionSource = remember { MutableInteractionSource() },
    modifier: Modifier = Modifier,
) {
    val dragged by interaction.collectIsDraggedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val settled by animateFloatAsState(value,
        if (dragged || pressed) snap() else spring(dampingRatio = .82f, stiffness = 460f),
        label = "Slider settle")
    Slider(value = (if (dragged || pressed) value else settled).coerceIn(range),
        onValueChange = onChange, valueRange = range, modifier = modifier,
        onValueChangeFinished = onFinish, interactionSource = interaction)
}

private fun curvexoColors(dark: Boolean): ColorScheme = if (dark) darkColorScheme(
    primary = Color(0xffa1d7c4), onPrimary = Color(0xff07372d),
    primaryContainer = Color(0xff1b4e41), onPrimaryContainer = Color(0xffbdf4df),
    secondary = Color(0xffb2ccc4), secondaryContainer = Color(0xff2a4941),
    onSecondaryContainer = Color(0xffcee8df),
    tertiary = Color(0xfff4bf9f), onTertiary = Color(0xff492914),
    background = Color(0xff101614), surface = Color(0xff101614), onSurface = Color(0xffe0e9e3),
    onSurfaceVariant = Color(0xffb8cac2), outline = Color(0xff81968d),
    outlineVariant = Color(0xff3b4d45), surfaceContainerLow = Color(0xff18211e),
    surfaceContainer = Color(0xff1e2a25), surfaceContainerHigh = Color(0xff26352e),
) else lightColorScheme(
    primary = Color(0xff216555), onPrimary = Color.White,
    primaryContainer = Color(0xffb5efdb), onPrimaryContainer = Color(0xff052b22),
    secondary = Color(0xff48645b), secondaryContainer = Color(0xffcce7dd),
    onSecondaryContainer = Color(0xff172f28),
    tertiary = Color(0xff875233), onTertiary = Color.White,
    background = Color(0xfff5fbf7), surface = Color(0xfff5fbf7), onSurface = Color(0xff18221d),
    onSurfaceVariant = Color(0xff40534a), outline = Color(0xff6b8076),
    outlineVariant = Color(0xffbdcfc5), surfaceContainerLow = Color(0xffedf5ef),
    surfaceContainer = Color(0xffe5efe8), surfaceContainerHigh = Color(0xffdce9e1),
)

private fun connectedShape(index: Int, count: Int): RoundedCornerShape {
    val top = if (index == 0) 24.dp else 6.dp
    val bottom = if (index == count - 1) 24.dp else 6.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
private fun SectionTitle(title: Labels) {
    Text(title.text(), style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp))
}

@Composable
private fun LiveGrid(mode: Int, values: FloatArray, active: Boolean, description: String, height: Int, fadeReturn: Boolean = false) {
    val playback = MotionOptions.current.preview
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = colors.surfaceContainerLow) {
        AndroidView(
            factory = { GridPreview(it, mode, values, colors.surfaceContainerLow.toArgb(),
                colors.outlineVariant.copy(alpha = .62f).toArgb(), colors.primary.toArgb(),
                colors.tertiary.toArgb(), description).also { preview -> preview.replay() } },
            modifier = Modifier.fillMaxWidth().height(height.dp).padding(horizontal = 9.dp, vertical = 6.dp),
            update = {
                it.setReturnFade(fadeReturn)
                it.setPreviewPlayback(playback)
                it.setPlaybackActive(active)
                it.update(values)
            },
        )
    }
}

private fun routeIcon(page: Page): ImageVector = when (page) {
    Page.Gestures -> Icons.Filled.PlayArrow
    Page.Advanced -> Icons.Filled.Build
    Page.Motion -> Icons.Filled.Star
    Page.Scale -> Icons.Filled.Home
    Page.Open -> Icons.Filled.PlayArrow
    Page.Fade -> Icons.Filled.Favorite
    Page.Changelog -> Icons.Filled.Refresh
    Page.Diagnostics -> Icons.Filled.Build
    Page.Licenses -> Icons.Filled.Favorite
    Page.Backup -> Icons.Filled.Refresh
    else -> Icons.Filled.Settings
}

@Composable
private fun DestinationIcon(page: Page) {
    val settle = remember(page) { Animatable(0f) }
    LaunchedEffect(page) {
        settle.animateTo(1f, spring(dampingRatio = .58f, stiffness = 390f))
    }
    val colors = MaterialTheme.colorScheme
    Surface(
        Modifier.size(30.dp).graphicsLayer {
            val progress = settle.value
            rotationZ = -22f * (1f - progress)
            scaleX = .78f + .22f * progress
            scaleY = scaleX
        },
        shape = CircleShape, color = colors.secondaryContainer,
        contentColor = colors.onSecondaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(routeIcon(page), null, Modifier.size(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Route(page: Page, summary: Labels, groupIndex: Int = 0, groupSize: Int = 1,
    modifier: Modifier = Modifier, heroTiming: Int? = null, heroDamping: Float = .82f,
    heroStiffness: Float = 260f, heroCurve: PathInterpolator? = null, onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val primary = page == Page.Gestures
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    var opening by remember { mutableStateOf(false) }
    val engaging = pressed || opening
    val scale by animateFloatAsState(if (engaging && MotionOptions.current.intensity == "full") .965f else 1f,
        spring(dampingRatio = .75f, stiffness = 650f), label = "Route press")
    val iconTurn by animateFloatAsState(if (engaging && MotionOptions.current.intensity == "full") -16f else 0f,
        spring(dampingRatio = .61f, stiffness = 560f), label = "Route icon rotation")
    val iconScale by animateFloatAsState(if (engaging && MotionOptions.current.intensity == "full") 1.16f else 1f,
        spring(dampingRatio = .66f, stiffness = 560f), label = "Route icon scale")
    val cardColor by animateColorAsState(
        when {
            primary && engaging -> colors.primaryContainer
            primary -> colors.tertiaryContainer
            engaging -> colors.primaryContainer
            else -> colors.surfaceContainerLow
        },
        tween(125), label = "Route highlight",
    )
    val currentClick by rememberUpdatedState(onClick)
    LaunchedEffect(opening) {
        if (opening) {
            delay(110)
            opening = false
            currentClick()
        }
    }
    Surface(onClick = { opening = true }, interactionSource = interaction,
        modifier = modifier.fillMaxWidth().graphicsLayer { scaleX = scale; scaleY = scale },
        shape = if (primary) RoundedCornerShape(32.dp) else connectedShape(groupIndex, groupSize),
        color = cardColor,
        contentColor = if (primary) colors.onTertiaryContainer else colors.onSurface) {
        if (primary) {
            Box {
                Canvas(Modifier.matchParentSize()) {
                    rotate(-24f, pivot = Offset(size.width, size.height / 2)) {
                        for (index in 0..2) {
                            drawRoundRect(colors.onTertiaryContainer.copy(alpha = .075f),
                                topLeft = Offset(size.width * (.68f + index * .14f), -size.height * .45f),
                                size = Size(size.width * .11f, size.height * 1.9f),
                                cornerRadius = CornerRadius(34.dp.toPx()))
                        }
                    }
                }
                Column(Modifier.fillMaxWidth().heightIn(min = 148.dp).padding(18.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Surface(Modifier.size(44.dp).graphicsLayer {
                            rotationZ = iconTurn
                            scaleX = iconScale
                            scaleY = iconScale
                        }, shape = MaterialShapes.Cookie9Sided.toShape(), color = colors.tertiary,
                            contentColor = colors.onTertiary) {
                            Box(contentAlignment = Alignment.Center) {
                                if (heroTiming != null) HeroMotion(heroTiming, heroDamping, heroStiffness, heroCurve)
                                else Icon(routeIcon(page), null, Modifier.size(20.dp))
                            }
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(22.dp))
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(page.title.text(), style = MaterialTheme.typography.headlineSmall)
                    Text(summary.text(), style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.spacedBy(13.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(modifier = Modifier.graphicsLayer {
                    rotationZ = iconTurn
                    scaleX = iconScale
                    scaleY = iconScale
                }, shape = CircleShape, color = colors.secondaryContainer,
                    contentColor = colors.onSecondaryContainer) {
                    Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                        Icon(routeIcon(page), null, Modifier.size(19.dp))
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(page.title.text(), style = MaterialTheme.typography.titleMedium)
                    Text(summary.text(), style = MaterialTheme.typography.bodySmall)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun LauncherCard(active: Boolean, available: Boolean, confirmed: Boolean, lastGesture: String?,
    modifier: Modifier, onChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val status = when {
        !available -> labels("Vector unavailable", "Vector indisponível")
        !active -> labels("Animations off", "Animações desativadas")
        confirmed -> labels("Hook confirmed", "Hook confirmado")
        else -> labels("Awaiting confirmation", "Aguardando confirmação")
    }
    val tint = when {
        !available -> colors.onErrorContainer
        active -> colors.onPrimaryContainer
        else -> colors.onSurface
    }
    val container by animateColorAsState(
        when {
            !available -> colors.errorContainer
            active -> colors.primaryContainer
            else -> colors.surfaceContainerHigh
        }, tween(240), label = "Launcher card color",
    )
    val corner by animateDpAsState(if (active) 36.dp else 28.dp,
        spring(dampingRatio = .77f, stiffness = 350f), label = "Launcher card corners")
    val pulse = remember { Animatable(1f) }
    val switchLabel = labels("Apply to launcher", "Aplicar no launcher").text()
    val scope = rememberCoroutineScope()
    Surface(modifier.fillMaxWidth().graphicsLayer {
        scaleX = pulse.value
        scaleY = pulse.value
    }, shape = RoundedCornerShape(corner), color = container, contentColor = tint) {
        Column(Modifier.padding(18.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).background(tint, CircleShape))
                        Text(status.text(), style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Trebuchet", style = MaterialTheme.typography.headlineSmall)
                    Text("Android ${android.os.Build.VERSION.RELEASE}", style = MaterialTheme.typography.bodyMedium)
                    if (confirmed) {
                        val last = when (lastGesture) {
                            "opening" -> labels("Last test · Opening applied", "Último teste · Abertura aplicada")
                            "return" -> labels("Last test · Return applied", "Último teste · Retorno aplicado")
                            else -> null
                        }
                        last?.let { Text(it.text(), style = MaterialTheme.typography.bodySmall) }
                    }
                    if (active && !confirmed) {
                        Text(labels("Open an app from Home to verify",
                            "Abra um app pela tela inicial para verificar").text(),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
                LauncherIllustration(tint, active)
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = tint.copy(alpha = .16f))
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(switchLabel, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Switch(checked = active, enabled = available, onCheckedChange = {
                    onChange(it)
                    scope.launch {
                        pulse.snapTo(1.02f)
                        pulse.animateTo(1f, spring(dampingRatio = .55f, stiffness = 380f))
                    }
                }, modifier = Modifier.semantics { contentDescription = switchLabel })
            }
        }
    }
}

@Composable
private fun LauncherIllustration(tint: Color, active: Boolean) {
    val tilt by animateFloatAsState(if (active) 7f else -7f,
        spring(dampingRatio = .65f, stiffness = 270f), label = "Launcher illustration")
    Canvas(Modifier.width(60.dp).height(104.dp).graphicsLayer { rotationZ = tilt }) {
        val radius = CornerRadius(15.dp.toPx())
        drawRoundRect(tint.copy(alpha = .09f), cornerRadius = radius)
        drawRoundRect(tint.copy(alpha = .28f), cornerRadius = radius,
            style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
        drawRoundRect(tint.copy(alpha = .35f),
            topLeft = Offset(size.width * .35f, size.height * .09f),
            size = Size(size.width * .30f, 3.dp.toPx()), cornerRadius = CornerRadius(2.dp.toPx()))
        for (row in 0..2) {
            for (column in 0..1) {
                drawRoundRect(tint.copy(alpha = if (row == 0 && column == 0) .54f else .20f),
                    topLeft = Offset(size.width * (.22f + .33f * column), size.height * (.25f + .19f * row)),
                    size = Size(13.dp.toPx(), 13.dp.toPx()), cornerRadius = CornerRadius(4.dp.toPx()))
            }
        }
        drawRoundRect(tint.copy(alpha = .34f), topLeft = Offset(size.width * .27f, size.height * .88f),
            size = Size(size.width * .46f, 3.dp.toPx()), cornerRadius = CornerRadius(2.dp.toPx()))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeShortcut(page: Page, summary: Labels, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .96f else 1f,
        spring(dampingRatio = .7f, stiffness = 450f), label = "Shortcut press")
    val rotation by animateFloatAsState(if (pressed) -15f else 0f,
        spring(dampingRatio = .6f, stiffness = 380f), label = "Shortcut icon")
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onClick, interactionSource = interaction,
        modifier = modifier.graphicsLayer { scaleX = scale; scaleY = scale },
        shape = RoundedCornerShape(28.dp),
        color = if (page == Page.Profiles) colors.secondaryContainer else colors.surfaceContainerHigh) {
        Column(Modifier.fillMaxWidth().heightIn(min = 162.dp).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(Modifier.size(40.dp).graphicsLayer { rotationZ = rotation },
                shape = MaterialShapes.Cookie9Sided.toShape(), color = colors.secondary,
                contentColor = colors.onSecondary) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(if (page == Page.Profiles) Icons.Filled.Star else Icons.Filled.Home,
                        null, Modifier.size(20.dp))
                }
            }
            Text(page.title.text(), style = MaterialTheme.typography.titleMedium)
            Text(summary.text(), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SwitchCard(title: Labels, summary: Labels, state: Boolean, enabled: Boolean,
    modifier: Modifier = Modifier, expressive: Boolean = false, onChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val radius by animateDpAsState(if (expressive && state) 32.dp else 20.dp,
        spring(dampingRatio = .82f, stiffness = 350f), label = "Switch shape")
    val color by animateColorAsState(if (expressive && state) colors.secondaryContainer else colors.surfaceContainer,
        spring(dampingRatio = 1f, stiffness = 350f), label = "Switch color")
    val pulse = remember { Animatable(1f) }
    var initialized by remember { mutableStateOf(false) }
    LaunchedEffect(state, expressive) {
        if (initialized && expressive) {
            pulse.snapTo(1.02f)
            pulse.animateTo(1f, spring(dampingRatio = .55f, stiffness = 350f))
        }
        initialized = true
    }
    Card(modifier.fillMaxWidth().graphicsLayer { scaleX = pulse.value; scaleY = pulse.value },
        shape = RoundedCornerShape(radius), colors = CardDefaults.cardColors(containerColor = color)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title.text(), style = MaterialTheme.typography.titleMedium)
                Text(summary.text(), style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = state, enabled = enabled, onCheckedChange = onChange)
        }
    }
}

@Composable
private fun homeEntrance(index: Int): Modifier {
    if (MotionOptions.current.intensity != "full") return Modifier
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 45L)
        progress.animateTo(1f, spring(dampingRatio = .72f, stiffness = 350f))
    }
    return Modifier.graphicsLayer {
        translationY = 22.dp.toPx() * (1f - progress.value)
        alpha = progress.value.coerceIn(0f, 1f)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveLogo(pulses: Int, onPulse: () -> Unit) {
    if (MotionOptions.current.intensity != "full") {
        IconButton(onClick = onPulse) {
            Image(painterResource(R.drawable.curvexo_foreground), "Curvexo", Modifier.size(38.dp))
        }
        return
    }
    val rotation by rememberInfiniteTransition(label = "Logo rotation").animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(28000, easing = LinearEasing)), label = "Rotation",
    )
    val scale = remember { Animatable(1f) }
    LaunchedEffect(pulses) {
        if (pulses > 0) {
            scale.snapTo(.87f)
            scale.animateTo(1f, spring(dampingRatio = .52f, stiffness = 340f))
        }
    }
    IconButton(onClick = onPulse) {
        val shape = MaterialShapes.Cookie9Sided.toShape()
        Surface(
            Modifier.size(38.dp).graphicsLayer {
                rotationZ = rotation
                scaleX = scale.value
                scaleY = scale.value
            },
            shape = shape, color = Color(0xff0c292a),
        ) {
            Image(painterResource(R.drawable.curvexo_foreground),
                labels("Animate Curvexo logo", "Animar ícone do Curvexo").text(),
                Modifier.graphicsLayer { rotationZ = -rotation },
            )
        }
    }
}

@Composable
private fun HeroMotion(openMs: Int, damping: Float, stiffness: Float, curve: PathInterpolator?) {
    if (MotionOptions.current.intensity != "full" || MotionOptions.current.preview != "auto") {
        Icon(Icons.Filled.PlayArrow, null, Modifier.size(20.dp))
        return
    }
    val elapsed by rememberInfiniteTransition(label = "Gesture sample").animateFloat(
        initialValue = 0f, targetValue = 2400f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "Gesture phase",
    )
    Surface(Modifier.size(16.dp).graphicsLayer {
        val travel = if (elapsed < openMs) curve?.getInterpolation(elapsed / openMs)
            ?: FastOutSlowInEasing.transform(elapsed / openMs)
        else if (elapsed < 1050f) 1f
        else {
            val seconds = (elapsed - 1050f) / 1000f
            val omega = kotlin.math.sqrt(stiffness)
            val decay = omega * damping
            if (damping >= .999f) kotlin.math.exp(-omega * seconds) * (1 + omega * seconds)
            else {
                val frequency = omega * kotlin.math.sqrt(1f - damping * damping)
                kotlin.math.exp(-decay * seconds) *
                    (kotlin.math.cos(frequency * seconds) + decay / frequency * kotlin.math.sin(frequency * seconds))
            }
        }
        scaleX = .6f + .4f * travel
        scaleY = scaleX
        translationX = 8.dp.toPx() * (travel - .5f)
        translationY = 12.dp.toPx() * (.5f - travel)
    }, shape = RoundedCornerShape(5.dp), color = LocalContentColor.current) {}
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Suppress("DEPRECATION")
@Composable
private fun PresetButtons(selected: String?, onPreset: (Preset) -> Unit) {
    ButtonGroup(Modifier.fillMaxWidth(), expandedRatio = .08f,
        horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Preset.entries.forEach { preset ->
            val active = preset.name == selected
            val weight by animateFloatAsState(if (active) 1.16f else 1f,
                spring(dampingRatio = .75f, stiffness = 350f), label = "Preset width")
            val corner by animateDpAsState(if (active) 24.dp else 10.dp,
                spring(dampingRatio = .75f, stiffness = 350f), label = "Preset corners")
            val interaction = remember { MutableInteractionSource() }
            val colors = MaterialTheme.colorScheme
            Surface(selected = active, onClick = { onPreset(preset) }, interactionSource = interaction,
                modifier = Modifier.weight(weight).animateWidth(interaction).heightIn(min = 48.dp),
                shape = RoundedCornerShape(corner),
                color = if (active) colors.primaryContainer else colors.surfaceContainerHigh,
                contentColor = if (active) colors.onPrimaryContainer else colors.onSurface) {
                Box(Modifier.padding(horizontal = 2.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text(preset.name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}


internal data class UiMotion(val intensity: String, val elastic: Boolean, val preview: String)
internal val MotionOptions = compositionLocalOf { UiMotion("full", true, "auto") }

@Composable
private fun PreferenceChoices(title: Labels, prefs: SharedPreferences, key: String,
    default: String, choices: List<Pair<String, Labels>>,
) {
    var selected by remember { mutableStateOf(prefs.getString(key, default)) }
    DisposableEffect(prefs, key) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changed ->
            if (changed == key || changed == null) selected = prefs.getString(key, default)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Text(title.text(), style = MaterialTheme.typography.titleMedium)
            choices.forEach { (id, label) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected == id, onClick = { prefs.edit().putString(key, id).apply() })
                    TextButton(onClick = { prefs.edit().putString(key, id).apply() }) { Text(label.text()) }
                }
            }
        }
    }
}

@Composable
private fun PreferenceSwitch(title: Labels, summary: Labels, prefs: SharedPreferences, key: String, default: Boolean) {
    var checked by remember { mutableStateOf(prefs.getBoolean(key, default)) }
    DisposableEffect(prefs, key) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changed ->
            if (changed == key || changed == null) checked = prefs.getBoolean(key, default)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    SwitchCard(title, summary, checked, true, expressive = true) { prefs.edit().putBoolean(key, it).apply() }
}

private fun diagnosticReport(context: android.content.Context, enabled: Boolean, readable: Boolean, blur: Boolean): String {
    val launcherIntent = android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_HOME)
    val launcher = context.packageManager.resolveActivity(launcherIntent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
    val name = launcher?.activityInfo?.packageName ?: "Unknown"
    val version = runCatching { context.packageManager.getPackageInfo(name, 0).versionName }.getOrNull() ?: "Unknown"
    return listOf("Curvexo 1.1.0 (#17)",
        "Android ${android.os.Build.VERSION.RELEASE} · API ${android.os.Build.VERSION.SDK_INT}",
        "Launcher: $name", "Launcher version: $version",
        "Apply to launcher: $enabled", "Shared preferences available: $readable",
        "Hook connected: ${LauncherStatusProvider.isConnected()}",
        "Last gesture: ${LauncherStatusProvider.lastGesture() ?: "Awaiting test"}",
        "System background blur enabled: $blur").joinToString("\n")
}

@Composable
private fun CreatorProfile() {
    val turn = remember { Animatable(0f) }
    val weight = remember { Animatable(500f) }
    var taps by remember { mutableIntStateOf(0) }
    val expressive = MotionOptions.current.intensity == "full"
    LaunchedEffect(taps) {
        if (taps == 0 || !expressive) return@LaunchedEffect
        kotlinx.coroutines.coroutineScope {
            launch {
                turn.animateTo(turn.value + 360f, tween(850, easing = FastOutSlowInEasing))
            }
            launch {
                weight.animateTo(200f, tween(220))
                delay(340)
                weight.animateTo(500f, spring(dampingRatio = .8f, stiffness = 260f))
            }
        }
    }
    val context = LocalContext.current
    Surface(shape = RoundedCornerShape(30.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.ferrdishx_avatar),
                    labels("Animate ferrdishx’s avatar", "Animar avatar de ferrdishx").text(),
                    Modifier.size(64.dp).clip(CircleShape).clickable { taps++ }
                        .graphicsLayer { rotationZ = turn.value }, contentScale = ContentScale.Crop)
                Column(Modifier.weight(1f)) {
                    Text("ferrdishx", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight(weight.value.roundToInt().coerceIn(100, 900)))
                    Text("feerd", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(labels("Android tools and Linux utilities", "Ferramentas Android e utilitários Linux").text(),
                style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = {
                context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://github.com/ferrdishx")))
            }) { Text(labels("View GitHub profile", "Ver perfil no GitHub").text()) }
        }
    }
}

@Composable
private fun MorphingBrand() {
    val progress = remember { Animatable(0f) }
    var shapeIndex by remember { mutableIntStateOf(0) }
    val expressive = MotionOptions.current.intensity == "full"
    LaunchedEffect(expressive, shapeIndex) {
        if (!expressive) return@LaunchedEffect
        progress.animateTo(shapeIndex.toFloat(), spring(dampingRatio = .8f, stiffness = 90f))
        delay(2300)
        shapeIndex++
    }
    val shape = remember {
        object : androidx.compose.ui.graphics.Shape {
            override fun createOutline(size: Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                density: androidx.compose.ui.unit.Density): androidx.compose.ui.graphics.Outline {
                val phase = progress.value
                val mix = (1f - kotlin.math.cos(phase * kotlin.math.PI.toFloat())) * .5f
                val radius = minOf(size.width, size.height) * .46f
                val path = Path()
                for (step in 0..180) {
                    val angle = step * (2f * kotlin.math.PI.toFloat() / 180)
                    val wave = (1f - mix) * kotlin.math.cos(angle * 9f) + mix * kotlin.math.cos(angle * 4f)
                    val r = radius * (.94f + .06f * wave)
                    val x = size.width / 2f + r * kotlin.math.cos(angle)
                    val y = size.height / 2f + r * kotlin.math.sin(angle)
                    if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                return androidx.compose.ui.graphics.Outline.Generic(path)
            }
        }
    }
    Box(Modifier.size(104.dp).graphicsLayer {
        // Reading progress here invalidates the outline on each animation frame.
        rotationZ = progress.value * 8f
        this.shape = object : androidx.compose.ui.graphics.Shape {
            override fun createOutline(size: Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                density: androidx.compose.ui.unit.Density) = shape.createOutline(size, layoutDirection, density)
        }
        clip = true
    }.background(Color(0xff0c292a)).clickable { shapeIndex++ }, contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.curvexo_foreground), "Curvexo", Modifier.fillMaxSize().padding(12.dp)
            .graphicsLayer { rotationZ = -progress.value * 8f })
    }
}
