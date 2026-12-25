package app.declutty.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.declutty.BuildConfig
import app.declutty.MainViewModel
import app.declutty.UpdateState
import app.declutty.ui.theme.DF

@Composable
fun SettingsScreen(vm: MainViewModel, onHidden: () -> Unit, onPhotos: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    fun open(intent: Intent) = runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    LazyColumn(Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item { Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars)) }
        item {
            ScreenHeader("Impostazioni", "Aggiornamenti, permessi e dati", Modifier.padding(top = 12.dp), onBack)
            Spacer(Modifier.height(20.dp))
        }
        item {
            CardSurface(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp).reveal(0)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppMark(58.dp, Modifier.breathingGlow())
                    Spacer(Modifier.width(18.dp))
                    Column(Modifier.weight(1f)) {
                        Text("D Clutty", style = MaterialTheme.typography.headlineMedium, color = DF.Text)
                        Text("Decluttering digitale per Android", style = MaterialTheme.typography.bodyMedium, color = DF.Muted)
                        Spacer(Modifier.height(8.dp))
                        Pill("Versione ${BuildConfig.VERSION_NAME}")
                    }
                }
            }
        }
        item { UpdateCard(vm, Modifier.reveal(1)) }
        item {
            CardSurface(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp).reveal(2), padding = PaddingValues(vertical = 6.dp)) {
                Column {
                    SettingRow(
                        Icons.Rounded.Insights, "Accesso ai dati di utilizzo",
                        if (vm.usageAccess) "Attivo: ultimo utilizzo e spazio reale delle app" else "Spento: tocca per attivarlo",
                    ) { open(vm.apps.usageAccessIntent()) }
                    if (vm.photos != null) SettingRow(Icons.Rounded.PhotoLibrary, "Foto simili", "Somiglianza, periodo ed eliminazione", onPhotos)
                    SettingRow(Icons.Rounded.VisibilityOff, "App nascoste", if (vm.hidden.isEmpty()) "Nessuna" else plural(vm.hidden.size, "app nascosta", "app nascoste"), onHidden)
                    SettingRow(Icons.Rounded.Code, "Codice sorgente", "github.com/${BuildConfig.GITHUB_REPO}") {
                        open(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${BuildConfig.GITHUB_REPO}")))
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateCard(vm: MainViewModel, modifier: Modifier) {
    val state = vm.update
    CardSurface(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Rounded.SystemUpdate)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Aggiornamenti", style = MaterialTheme.typography.titleMedium, color = DF.Text)
                    AnimatedContent(state, transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) }, contentKey = { it::class }, label = "upd") { s ->
                        Text(
                            when (s) {
                                UpdateState.Idle -> "Versione ${BuildConfig.VERSION_NAME}"
                                UpdateState.Checking -> "Controllo in corso…"
                                UpdateState.UpToDate -> "Hai già l'ultima versione"
                                is UpdateState.Available -> "Nuova versione ${s.info.version} · ${formatSize(s.info.size)}"
                                is UpdateState.Downloading -> "Scarico ${s.info.version}…"
                                is UpdateState.Ready -> "Pronta da installare"
                                is UpdateState.Failed -> "Errore: ${s.message}"
                            },
                            style = MaterialTheme.typography.bodySmall, color = when (s) { is UpdateState.Failed -> DF.Error; UpdateState.UpToDate -> DF.Success; else -> DF.Muted },
                        )
                    }
                }
            }
            (state as? UpdateState.Available)?.info?.notes?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = DF.Muted, maxLines = 8, overflow = TextOverflow.Ellipsis)
            }
            if (state is UpdateState.Downloading) {
                val p by animateFloatAsState(state.progress, label = "dl")
                Spacer(Modifier.height(14.dp))
                ProgressLine(p)
            }
            Spacer(Modifier.height(14.dp))
            when (state) {
                is UpdateState.Available -> GoldButton("Scarica e installa", Icons.Rounded.SystemUpdate, Modifier.fillMaxWidth()) { vm.downloadUpdate(state.info) }
                is UpdateState.Ready -> GoldButton("Installa", Icons.Rounded.SystemUpdate, Modifier.fillMaxWidth()) { vm.installUpdate() }
                is UpdateState.Downloading, UpdateState.Checking -> Unit
                else -> GoldButton("Controlla aggiornamenti", null, Modifier.fillMaxWidth(), filled = false) { vm.checkUpdate(manual = true) }
            }
        }
    }
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().pressScale(0.97f, onClick = onClick).padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = DF.Text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = DF.Muted)
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = DF.Muted, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun HiddenScreen(vm: MainViewModel, onBack: () -> Unit) {
    val hidden = vm.allApps.filter { it.pkg in vm.hidden }.sortedBy { it.label.lowercase() }
    LazyColumn(Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item { Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars)) }
        item {
            ScreenHeader("App nascoste", "Non compaiono in D Clutty, ma sono installate", Modifier.padding(top = 12.dp), onBack)
            Spacer(Modifier.height(12.dp))
        }
        if (hidden.isEmpty()) item { EmptyState("Nessuna app nascosta", "Tieni premuta un'app e scegli \"Nascondi da D Clutty\".") }
        itemsIndexed(hidden, key = { _, a -> a.pkg }) { i, app ->
            Row(
                Modifier.animateItem().reveal(i).fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncBitmap(app.pkg, vm.apps.cachedIcon(app.pkg), 48.dp, fallback = app.label) { vm.apps.icon(app.pkg) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(app.label, style = MaterialTheme.typography.titleMedium, color = DF.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(app.category.title, style = MaterialTheme.typography.bodySmall, color = DF.Muted)
                }
                GoldButton("Mostra", Icons.Rounded.Visibility, filled = false, dense = true) { vm.unhide(app.pkg) }
            }
        }
    }
}
