package app.declutty.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.declutty.MainViewModel
import app.declutty.data.Category
import app.declutty.ui.theme.DF
import app.declutty.ui.theme.Motion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Panoramica", Icons.Rounded.AutoAwesome),
    APPS("App", Icons.Rounded.Apps),
    CATEGORIES("Categorie", Icons.Rounded.Category),
    PHOTOS("Foto", Icons.Rounded.PhotoLibrary),
    CONTACTS("Contatti", Icons.Rounded.Contacts),
}

/** Schermate che si aprono sopra le schede. */
sealed interface Page {
    data class CategoryApps(val category: Category) : Page
    data object Settings : Page
    data object Hidden : Page
    data class PhotoGroup(val id: Long) : Page
    data class PhotoSettings(val fromSettings: Boolean) : Page
    data object PhotoSwipe : Page
}

/** Profondità di una schermata: decide se la transizione va avanti o indietro. */
private fun Page?.depth() = when (this) {
    null -> 0
    Page.Hidden -> 2
    is Page.PhotoSettings -> if (fromSettings) 2 else 1
    else -> 1
}

@Composable
fun DeclutApp(vm: MainViewModel) {
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var page by remember { mutableStateOf<Page?>(null) }
    var unusedFilter by remember { mutableStateOf(false) }
    // Fuori dalle schermate: tornando da un gruppo la lista foto riprende da dove era.
    val photoList = rememberLazyListState()
    val homeList = rememberLazyListState()
    val still = animationsDisabled()
    var splashDone by rememberSaveable { mutableStateOf(still) }
    LifecycleResumeEffect(Unit) { vm.onResume(); onPauseOrDispose { } }

    BackHandler(page != null || tab != Tab.HOME) {
        page = when (val p = page) {
            Page.Hidden -> Page.Settings
            is Page.PhotoSettings -> if (p.fromSettings) Page.Settings else null
            null -> { tab = Tab.HOME; null }
            else -> null
        }
    }

    Box(Modifier.fillMaxSize()) {
        // Il fondale segue un poco lo scorrimento della Panoramica, finché si vede l'intestazione.
        AuroraBackground { if (homeList.firstVisibleItemIndex == 0) homeList.firstVisibleItemScrollOffset.toFloat().coerceAtMost(900f) else 900f }
        AnimatedContent(
            page to tab,
            transitionSpec = {
                val (fromPage, fromTab) = initialState
                val (toPage, toTab) = targetState
                when {
                    // Il dettaglio sale dal basso, la schermata sotto arretra un poco.
                    toPage.depth() > fromPage.depth() ->
                        (slideInVertically(tween(520, easing = Motion.Reveal)) { it / 14 } + fadeIn(tween(360, 60))) togetherWith
                            (fadeOut(tween(260)) + scaleOut(tween(360), 0.96f))
                    toPage.depth() < fromPage.depth() ->
                        (fadeIn(tween(320)) + scaleIn(tween(420, easing = Motion.Reveal), 0.96f)) togetherWith
                            (slideOutVertically(tween(380)) { it / 12 } + fadeOut(tween(220)))
                    else -> {
                        val dir = if (toTab.ordinal > fromTab.ordinal) 1 else -1
                        (slideInHorizontally(tween(460, easing = Motion.Reveal)) { dir * it / 12 } + fadeIn(tween(300, 80))) togetherWith
                            (slideOutHorizontally(tween(300)) { -dir * it / 12 } + fadeOut(tween(160)))
                    }
                }
            },
            label = "screens",
        ) { (p, t) ->
            when (p) {
                is Page.CategoryApps -> CategoryAppsScreen(vm, p.category) { page = null }
                Page.Settings -> SettingsScreen(vm, onHidden = { page = Page.Hidden }, onPhotos = { page = Page.PhotoSettings(true) }) { page = null }
                Page.Hidden -> HiddenScreen(vm) { page = Page.Settings }
                is Page.PhotoGroup -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) vm.photos?.let { PhotoGroupScreen(it, p.id) { page = null } }
                Page.PhotoSwipe -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) vm.photos?.let { PhotoSwipeScreen(it) { page = null } }
                is Page.PhotoSettings -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) vm.photos?.let {
                    PhotoSettingsScreen(it) { page = if (p.fromSettings) Page.Settings else null }
                }
                null -> when (t) {
                    Tab.HOME -> HomeScreen(
                        vm, homeList,
                        // La prima volta il titolo parte quando la splash si apre.
                        headlineDelay = if (splashDone) 150 else 1150,
                        openSettings = { page = Page.Settings },
                        openApps = { sortBySize -> unusedFilter = !sortBySize; tab = Tab.APPS },
                        openContacts = { tab = Tab.CONTACTS },
                        openPhotos = { tab = Tab.PHOTOS },
                        openCategory = { page = Page.CategoryApps(it) },
                    )
                    Tab.APPS -> AppsScreen(vm, unusedFilter) { unusedFilter = it }
                    Tab.CATEGORIES -> CategoriesScreen(vm) { page = Page.CategoryApps(it) }
                    Tab.PHOTOS -> {
                        val photos = vm.photos
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && photos != null) {
                            PhotosScreen(photos, photoList, openGroup = { page = Page.PhotoGroup(it) }, openSettings = { page = Page.PhotoSettings(false) }, openSwipe = { page = Page.PhotoSwipe })
                        } else PhotosUnsupported()
                    }
                    Tab.CONTACTS -> ContactsScreen(vm)
                }
            }
        }

        // Le righe che scorrono sfumano sotto la barra di stato.
        Box(
            Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars.add(WindowInsets(top = 12.dp)))
                .background(Brush.verticalGradient(listOf(DF.Bg.copy(alpha = 0.92f), DF.Bg.copy(alpha = 0f)))),
        )

        AnimatedVisibility(
            page == null,
            Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(380, easing = Motion.Reveal)) { it } + fadeIn(),
            exit = slideOutVertically(tween(260)) { it } + fadeOut(),
        ) { BottomBar(tab) { tab = it } }

        UninstallOverlay(vm)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) vm.photos?.let { PhotoDoneOverlay(it) { page = null; tab = Tab.PHOTOS } }
        Toast(vm.message, Modifier.align(Alignment.BottomCenter)) { vm.message = null }
        if (!splashDone) SplashOverlay { splashDone = true }
    }
}

// ---------- Barra in basso con indicatore che scivola ----------

/** Barra fluttuante: l'indicatore d'oro si allunga come una goccia, prima il bordo verso cui va, poi l'altro. */
@Composable
private fun BottomBar(selected: Tab, onSelect: (Tab) -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    BoxWithConstraints(
        Modifier.background(Brush.verticalGradient(listOf(Color.Transparent, DF.Bg.copy(alpha = 0.9f))))
            .fillMaxWidth().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp)
            .height(68.dp).clip(shape).background(DF.Nav).border(1.dp, DF.Line, shape).padding(6.dp),
    ) {
        val slot = maxWidth / Tab.entries.size
        val memory = remember { intArrayOf(selected.ordinal) }
        val forward = remember(selected) { (selected.ordinal >= memory[0]).also { memory[0] = selected.ordinal } }
        val fast = tween<Dp>(260, easing = Motion.Reveal)
        val slow = tween<Dp>(620, easing = Motion.Reveal)
        val left by animateDpAsState(slot * selected.ordinal, if (forward) slow else fast, label = "navL")
        val right by animateDpAsState(slot * (selected.ordinal + 1), if (forward) fast else slow, label = "navR")
        Box(
            Modifier.offset(x = left).width((right - left).coerceAtLeast(0.dp)).fillMaxHeight().clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(DF.Primary, DF.PrimaryStrong))),
        )
        Row(Modifier.fillMaxSize()) {
            Tab.entries.forEach { t -> NavItem(t, t == selected, Modifier.weight(1f)) { onSelect(t) } }
        }
    }
}

@Composable
private fun NavItem(tab: Tab, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val bounce = remember { Animatable(1f) }
    val tilt = remember { Animatable(0f) }
    LaunchedEffect(selected) {
        if (selected) {
            launch { bounce.snapTo(0.6f); bounce.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f)) }
            launch { tilt.snapTo(-14f); tilt.animateTo(0f, spring(dampingRatio = 0.3f, stiffness = 300f)) }
        }
    }
    val color by animateColorAsState(if (selected) DF.OnPrimary else DF.Muted, tween(260), label = "navFg")
    Column(
        modifier.fillMaxHeight().selectable(selected, remember { MutableInteractionSource() }, null, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Icon(tab.icon, null, tint = color, modifier = Modifier.size(24.dp).graphicsLayer { scaleX = bounce.value; scaleY = bounce.value; rotationZ = tilt.value })
        Spacer(Modifier.height(2.dp))
        FitText(tab.label, MaterialTheme.typography.labelSmall, color, Modifier.padding(horizontal = 4.dp))
    }
}

// ---------- Messaggi brevi ----------

@Composable
private fun Toast(text: String?, modifier: Modifier, onDone: () -> Unit) {
    LaunchedEffect(text) { if (text != null) { delay(2400); onDone() } }
    var last by remember { mutableStateOf("") }
    if (text != null) last = text
    val shape = RoundedCornerShape(18.dp)
    AnimatedVisibility(
        text != null, modifier.navigationBarsPadding().padding(bottom = 100.dp, start = 24.dp, end = 24.dp),
        enter = slideInVertically(spring(dampingRatio = 0.7f, stiffness = 400f)) { it } + fadeIn(),
        exit = slideOutVertically { it / 2 } + fadeOut(),
    ) {
        Text(
            last,
            Modifier.clip(shape).background(DF.SurfaceHigher).border(1.dp, DF.LineStrong, shape).padding(horizontal = 18.dp, vertical = 14.dp),
            style = MaterialTheme.typography.labelLarge, color = DF.Text,
        )
    }
}

// ---------- Disinstallazione in serie ----------

@Composable
private fun UninstallOverlay(vm: MainViewModel) {
    val run = vm.uninstall
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.onUninstallResult() }
    val current = run?.current
    LaunchedEffect(current?.pkg, run?.index) {
        if (current != null) {
            delay(350) // lascia vedere l'icona dell'app prima della finestra di sistema
            runCatching { launcher.launch(vm.apps.uninstallIntent(current.pkg)) }.onFailure { vm.onUninstallResult() }
        }
    }
    AnimatedVisibility(run != null, enter = fadeIn(tween(250)), exit = fadeOut(tween(250))) {
        val r = run ?: return@AnimatedVisibility
        Box(
            Modifier.fillMaxSize().background(DF.Bg.copy(alpha = 0.96f))
                .clickable(remember { MutableInteractionSource() }, null) { },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(r.finished, transitionSpec = { (scaleIn(spring(0.6f, 300f), 0.8f) + fadeIn()) togetherWith fadeOut(tween(150)) }, label = "run") { done ->
                if (!done) UninstallProgress(vm, r) else UninstallDone(r) { vm.closeUninstall() }
            }
        }
    }
}

@Composable
private fun UninstallProgress(vm: MainViewModel, run: app.declutty.UninstallRun) {
    val progress by androidx.compose.animation.core.animateFloatAsState(run.index.toFloat() / run.queue.size, tween(600, easing = Motion.Reveal), label = "p")
    Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(168.dp), contentAlignment = Alignment.Center) {
            GoldRing({ progress }, 10.dp, Modifier.fillMaxSize())
            val app = run.current
            AnimatedContent(app?.pkg, transitionSpec = { (scaleIn(spring(0.5f, 350f), 0.5f) + fadeIn()) togetherWith (scaleOut(tween(200), 0.6f) + fadeOut()) }, label = "icon") { pkg ->
                if (pkg != null) AsyncBitmap(pkg, vm.apps.cachedIcon(pkg), 84.dp) { vm.apps.icon(pkg) }
            }
        }
        Spacer(Modifier.height(26.dp))
        Text("Disinstallo ${minOf(run.index + 1, run.queue.size)} di ${run.queue.size}", style = MaterialTheme.typography.headlineSmall, color = DF.Text)
        Text(run.current?.label.orEmpty(), style = MaterialTheme.typography.bodyLarge, color = DF.Muted)
        Spacer(Modifier.height(8.dp))
        Text("Conferma nella finestra di Android", style = MaterialTheme.typography.bodySmall, color = DF.Muted)
        Spacer(Modifier.height(28.dp))
        GoldButton("Interrompi", null, filled = false) { vm.stopUninstall() }
    }
}

@Composable
private fun UninstallDone(run: app.declutty.UninstallRun, onClose: () -> Unit) {
    val freed = run.removed.sumOf { it.size }
    Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Burst(Icons.Rounded.AutoAwesome)
        Spacer(Modifier.height(18.dp))
        Text(
            if (run.removed.isEmpty()) "Nessuna app rimossa" else "Più leggero!",
            style = MaterialTheme.typography.displaySmall, color = DF.Text, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (run.removed.isEmpty()) "Hai annullato tutte le disinstallazioni."
            else "${plural(run.removed.size, "app rimossa", "app rimosse")} · ${formatSize(freed)} liberati",
            style = MaterialTheme.typography.bodyLarge, color = DF.Muted, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        GoldButton("Fatto", null, onClick = onClose)
    }
}

/** Medaglione d'oro con [icon] che compare con un rimbalzo, mentre le scintille esplodono dal centro una volta sola. */
@Composable
internal fun Burst(icon: ImageVector) {
    val p = remember { Animatable(0f) }
    val pop = remember { Animatable(0.3f) }
    LaunchedEffect(Unit) {
        launch { p.animateTo(1f, tween(1100, easing = Motion.Reveal)) }
        launch { pop.animateTo(1f, spring(0.4f, 300f)) }
    }
    Box(Modifier.size(180.dp).breathingGlow(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height / 2)
            for (i in 0 until 14) {
                val angle = i * 2 * PI / 14
                val dist = size.minDimension * (0.22f + 0.3f * p.value) * (if (i % 2 == 0) 1f else 0.78f)
                val pos = Offset(c.x + cos(angle).toFloat() * dist, c.y + sin(angle).toFloat() * dist)
                drawCircle((if (i % 3 == 0) DF.Secondary else DF.Primary).copy(alpha = 1f - p.value), (if (i % 2 == 0) 5f else 3.5f) * density, pos)
            }
        }
        Box(
            Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }.size(96.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(DF.Primary, DF.PrimaryStrong))),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = DF.OnPrimary, modifier = Modifier.size(46.dp)) }
    }
}
