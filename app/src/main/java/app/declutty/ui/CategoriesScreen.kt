package app.declutty.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.declutty.CategorySort
import app.declutty.MainViewModel
import app.declutty.data.AppItem
import app.declutty.data.Category
import app.declutty.ui.theme.DF

@Composable
fun CategoriesScreen(vm: MainViewModel, open: (Category) -> Unit) {
    val groups = vm.visibleApps.groupBy { it.category }.toList().let { list ->
        when (vm.categorySort) {
            CategorySort.DEFAULT -> list.sortedBy { it.first.ordinal }
            CategorySort.NAME -> list.sortedBy { it.first.title }
            CategorySort.COUNT -> list.sortedByDescending { it.second.size }
            CategorySort.SIZE -> list.sortedByDescending { g -> g.second.sumOf { it.size } }
        }
    }
    LazyVerticalGrid(
        GridCells.Fixed(2),
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = TabBarSpace + 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(span = { GridItemSpan(2) }) {
            Column(Modifier.bleed(20.dp)) {
                Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                Spacer(Modifier.height(12.dp))
                ScreenHeader("Categorie", "${plural(groups.size, "categoria", "categorie")} · divise in automatico")
                Spacer(Modifier.height(14.dp))
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategorySort.entries.forEach { s ->
                        item { DfChip(s.label, vm.categorySort == s, icon = if (vm.categorySort == s) Icons.AutoMirrored.Rounded.Sort else null) { vm.changeCategorySort(s) } }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
        if (vm.appsLoading) {
            items(6) { Box(Modifier.height(150.dp).clip(RoundedCornerShape(26.dp)).shimmer()) }
        } else {
            itemsIndexed(groups, key = { _, g -> g.first.name }) { i, (category, apps) ->
                CategoryCard(vm, category, apps, Modifier.animateItem().reveal(i)) { open(category) }
            }
        }
        item(span = { GridItemSpan(2) }) {
            Text(
                "Tieni premuta un'app per spostarla in un'altra categoria.",
                Modifier.padding(top = 10.dp), style = MaterialTheme.typography.bodySmall, color = DF.Muted,
            )
        }
    }
}

/** Riporta l'intestazione a tutta larghezza dentro una griglia con margini: i filtri scorrono fino ai bordi dello schermo. */
private fun Modifier.bleed(side: Dp) = layout { measurable, constraints ->
    val px = side.roundToPx()
    val width = constraints.maxWidth + 2 * px
    val p = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, p.height) { p.place(-px, 0) }
}

@Composable
private fun CategoryCard(vm: MainViewModel, category: Category, apps: List<AppItem>, modifier: Modifier, onClick: () -> Unit) {
    val color = category.color()
    CardSurface(modifier.pressScale(onClick = onClick), padding = PaddingValues(0.dp)) {
        // Alone nella tinta della categoria, dall'angolo dell'icona: l'accento diverso resta dentro la scheda.
        Column(
            Modifier.fillMaxWidth().drawBehind { drawRect(Brush.radialGradient(listOf(color.copy(alpha = 0.2f), Color.Transparent), Offset.Zero, size.width)) }
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(category.icon(), color, 44.dp)
                Spacer(Modifier.weight(1f))
                AnimatedNumber("${apps.size}", MaterialTheme.typography.headlineMedium)
            }
            Spacer(Modifier.height(14.dp))
            FitText(category.title, MaterialTheme.typography.titleMedium, DF.Text)
            Text(formatSize(apps.sumOf { it.size }), style = MaterialTheme.typography.bodySmall, color = DF.Muted)
            Spacer(Modifier.height(12.dp))
            // Le prime icone sovrapposte come un piccolo mazzo di carte.
            Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                apps.sortedByDescending { it.lastUsed ?: it.updated }.take(4).forEach { app ->
                    Box(Modifier.background(DF.Surface, RoundedCornerShape(9.dp)).padding(1.5.dp)) {
                        AsyncBitmap(app.pkg, vm.apps.cachedIcon(app.pkg), 27.dp, fallback = app.label) { vm.apps.icon(app.pkg) }
                    }
                }
                if (apps.size > 4) Box(
                    Modifier.size(30.dp).clip(CircleShape).background(DF.SurfaceHigher).border(1.dp, DF.Line, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text("+${apps.size - 4}", style = MaterialTheme.typography.labelSmall, color = DF.Muted) }
            }
        }
    }
}
