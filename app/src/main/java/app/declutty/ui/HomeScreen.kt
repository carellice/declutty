package app.declutty.ui

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.declutty.MainViewModel
import app.declutty.UpdateState
import app.declutty.data.AppSort
import app.declutty.data.Category
import app.declutty.data.sorted
import app.declutty.ui.theme.DF
import app.declutty.ui.theme.Motion
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    vm: MainViewModel,
    listState: LazyListState,
    headlineDelay: Long,
    openSettings: () -> Unit,
    openApps: (sortBySize: Boolean) -> Unit,
    openContacts: () -> Unit,
    openPhotos: () -> Unit,
    openCategory: (Category) -> Unit,
) {
    val context = LocalContext.current
    val apps = vm.visibleApps
    val now = remember { System.currentTimeMillis() }
    val unused = apps.count { it.unused(now) }
    val heavy = apps.sorted(AppSort.SIZE, true).take(8)
    val topCategories = apps.groupBy { it.category }.toList().sortedByDescending { it.second.size }.take(6)
    val update = (vm.update as? UpdateState.Available)?.info

    LazyColumn(Modifier.fillMaxSize(), listState, contentPadding = PaddingValues(bottom = TabBarSpace + 24.dp)) {
        item {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                AppMark(26.dp)
                Spacer(Modifier.width(10.dp))
                Text("D Clutty", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = DF.Text)
                Box {
                    RoundIconButton(Icons.Rounded.Settings, "Impostazioni", onClick = openSettings)
                    if (update != null) Box(Modifier.align(Alignment.TopEnd).padding(3.dp).size(9.dp).clip(CircleShape).background(DF.Error))
                }
            }
            AnimatedHeadline(listOf("Meno app,", "più spazio per te."), "spazio", Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 22.dp), headlineDelay)
            AnimatedVisibility(
                update != null,
                enter = expandVertically(spring(dampingRatio = 0.8f, stiffness = 300f)) + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) { UpdateBanner(update?.version.orEmpty(), openSettings) }
            UsageCard(apps.size, unused, vm.usageAccess) { openApps(!vm.usageAccess) }
            Spacer(Modifier.height(10.dp))
        }

        item {
            StatRow {
                StatCard(Icons.Rounded.Apps, "${apps.size}", "App installate", 2, Modifier.weight(1f)) { openApps(true) }
                StatCard(Icons.Rounded.Storage, formatSize(apps.sumOf { it.size }), "Spazio delle app", 3, Modifier.weight(1f)) { openApps(true) }
            }
        }
        item {
            StatRow {
                StatCard(Icons.Rounded.Bedtime, if (vm.usageAccess) "$unused" else "—", "Non usate da 30 giorni", 4, Modifier.weight(1f)) { openApps(false) }
                StatCard(
                    Icons.Rounded.People, vm.contacts?.let { "${vm.duplicates.size}" } ?: "—",
                    if (vm.contacts == null) "Cerca i doppioni" else "Gruppi di doppioni", 5, Modifier.weight(1f), onClick = openContacts,
                )
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) vm.photos?.let { p ->
            item {
                StatRow {
                    StatCard(
                        Icons.Rounded.PhotoLibrary, p.groups?.size?.toString() ?: "—",
                        "Gruppi di foto simili", 6, Modifier.weight(1f), onClick = openPhotos,
                    )
                    StatCard(Icons.Rounded.Savings, formatSize(p.freedBytes), "Liberati dalle foto", 7, Modifier.weight(1f), onClick = openPhotos)
                }
            }
        }
        if (!vm.usageAccess) item { UsageAccessCard(context, vm, Modifier.padding(horizontal = 20.dp, vertical = 5.dp).reveal(8)) }

        if (heavy.isNotEmpty()) {
            item { SectionHeader("Le più pesanti", "Chi occupa più spazio", action = "Vedi tutte") { openApps(true) } }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    itemsIndexed(heavy, key = { _, a -> a.pkg }) { i, app ->
                        Column(
                            Modifier.reveal(i).width(76.dp).pressScale(0.9f) { openApps(true) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AsyncBitmap(app.pkg, vm.apps.cachedIcon(app.pkg), 64.dp, fallback = app.label) { vm.apps.icon(app.pkg) }
                            Spacer(Modifier.height(8.dp))
                            Text(app.label, style = MaterialTheme.typography.labelMedium, color = DF.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatSize(app.size), style = MaterialTheme.typography.labelSmall, color = DF.Primary)
                        }
                    }
                }
            }
        }

        if (topCategories.isNotEmpty()) {
            item { SectionHeader("Categorie principali", "Dove si concentrano le tue app") }
            item {
                CardSurface(Modifier.fillMaxWidth().padding(horizontal = 20.dp).reveal(0), padding = PaddingValues(vertical = 10.dp)) {
                    Column {
                        topCategories.forEachIndexed { i, (category, list) ->
                            CategoryBar(category, list.size, topCategories.first().second.size, i) { openCategory(category) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatRow(content: @Composable RowScope.() -> Unit) =
    Row(Modifier.padding(horizontal = 20.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), content = content)

/** Fascia d'oro con un riflesso che scorre: c'è una versione nuova. */
@Composable
private fun UpdateBanner(version: String, onOpen: () -> Unit) {
    val shine = rememberInfiniteTransition(label = "shine")
    val x by shine.animateFloat(-0.5f, 1.5f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "x")
    Row(
        Modifier.padding(start = 20.dp, end = 20.dp, bottom = 14.dp).fillMaxWidth().pressScale(0.97f, onClick = onOpen).clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(DF.Primary, DF.PrimaryStrong)))
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent),
                        start = Offset(size.width * x - 120f, 0f), end = Offset(size.width * x + 120f, size.height),
                    ),
                )
            }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.SystemUpdate, null, tint = DF.OnPrimary, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("D Clutty $version è disponibile", style = MaterialTheme.typography.titleMedium, color = DF.OnPrimary)
            Text("Tocca per aggiornare", style = MaterialTheme.typography.bodySmall, color = DF.OnPrimary.copy(alpha = 0.8f))
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = DF.OnPrimary)
    }
}

/** Anello che si riempie con la quota di app usate di recente; il tocco porta alle app da rivedere. */
@Composable
private fun UsageCard(total: Int, unused: Int, usageAccess: Boolean, onClick: () -> Unit) {
    val target = if (!usageAccess || total == 0) 1f else (total - unused).toFloat() / total
    val ring = remember { Animatable(0f) }
    LaunchedEffect(target) { delay(150); ring.animateTo(target, tween(1400, easing = Motion.Reveal)) }
    CardSurface(Modifier.fillMaxWidth().padding(horizontal = 20.dp).reveal(1).pressScale(0.97f, onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                GoldRing({ ring.value }, 9.dp, Modifier.fillMaxSize())
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (usageAccess) "${(ring.value * 100).toInt()}%" else "$total", style = MaterialTheme.typography.headlineSmall, color = DF.Text)
                    Text(if (usageAccess) "in uso" else "app", style = MaterialTheme.typography.labelSmall, color = DF.Muted)
                }
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (!usageAccess) "Pronto a fare ordine" else if (unused == 0) "Telefono in ordine" else "$unused da rivedere",
                    style = MaterialTheme.typography.titleLarge, color = DF.Text,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (!usageAccess) "Seleziona, ordina e libera il telefono in pochi tocchi."
                    else if (unused == 0) "Usi tutte le tue app: il telefono è in ordine."
                    else "${plural(unused, "app non la apri", "app non le apri")} da più di un mese.",
                    style = MaterialTheme.typography.bodyMedium, color = DF.Muted,
                )
            }
        }
    }
}

/** Barra orizzontale che cresce fino alla quota della categoria rispetto alla più grande. */
@Composable
private fun CategoryBar(category: Category, count: Int, max: Int, index: Int, onClick: () -> Unit) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(count, max) { delay(200L + index * 70); p.animateTo(count.toFloat() / max.coerceAtLeast(1), tween(900, easing = Motion.Reveal)) }
    Row(
        Modifier.fillMaxWidth().pressScale(0.97f, onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(category.icon(), size = 38.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row {
                Text(category.title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = DF.Text)
                Text("$count", style = MaterialTheme.typography.labelLarge, color = DF.Primary)
            }
            Spacer(Modifier.height(8.dp))
            ProgressLine(p.value)
        }
    }
}
