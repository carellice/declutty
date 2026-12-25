package app.declutty.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.declutty.data.Category
import app.declutty.ui.theme.DF
import app.declutty.ui.theme.DisplayFont
import app.declutty.ui.theme.Motion
import java.time.Duration
import java.time.Instant
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.delay

// ---------- Movimento ----------

/** Click con molla: l'elemento si comprime mentre è premuto e rimbalza al rilascio. */
fun Modifier.pressScale(pressedScale: Float = 0.95f, onLongClick: (() -> Unit)? = null, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) pressedScale else 1f,
        spring(dampingRatio = if (pressed) 1f else 0.42f, stiffness = if (pressed) 900f else 380f),
        label = "press",
    )
    graphicsLayer { scaleX = scale; scaleY = scale }
        .combinedClickable(interactionSource = source, indication = null, role = Role.Button, onLongClick = onLongClick, onClick = onClick)
}

/**
 * Entrata a cascata: dissolvenza, salita e leggero zoom con ritardo per indice, fino al decimo elemento.
 * Gli altri entrano subito e ciò che è già entrato non si rianima: scorrendo un elenco lungo le righe non restano vuote.
 */
fun Modifier.reveal(index: Int, step: Long = 55): Modifier = composed {
    val still = animationsDisabled()
    var shown by rememberSaveable { mutableStateOf(still) }
    val p = remember { Animatable(if (shown) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (shown) return@LaunchedEffect
        shown = true
        if (index <= 10) delay(index * step)
        p.animateTo(1f, tween(620, easing = Motion.Letter))
    }
    graphicsLayer {
        alpha = p.value
        translationY = (1f - p.value) * 42.dp.toPx()
        val s = 0.94f + 0.06f * p.value
        scaleX = s; scaleY = s
    }
}

/** Riflesso che scorre, segnaposto di caricamento. */
fun Modifier.shimmer(): Modifier = composed {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(-1f, 2f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "x")
    drawBehind {
        val w = size.width
        drawRect(Brush.linearGradient(listOf(DF.SurfaceHigh, DF.SurfaceHigher, DF.SurfaceHigh), start = Offset(w * x - w, 0f), end = Offset(w * x, size.height)))
    }
}

/** Alone nel colore dato che respira lentamente dietro un elemento decorativo. */
@Composable
fun Modifier.breathingGlow(color: Color = DF.PrimaryStrong): Modifier {
    val t = rememberInfiniteTransition(label = "breath")
    val b by t.animateFloat(0f, 1f, infiniteRepeatable(tween(3200, easing = Motion.Standard), RepeatMode.Reverse), label = "b")
    return drawBehind {
        val r = size.minDimension * (0.95f + 0.2f * b)
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.2f + 0.12f * b), Color.Transparent), center, r), r)
    }
}

// ---------- Elementi di base ----------

private val gold = Brush.linearGradient(listOf(DF.Primary, DF.PrimaryStrong))

/** Una riga che si rimpicciolisce finché entra, invece di essere tagliata: etichette di tasti e schede. */
@Composable
fun FitText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    Text(
        text, modifier, color = color, style = style, maxLines = 1, softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 5.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
    )
}

@Composable
fun DfChip(text: String, selected: Boolean, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) DF.Primary else DF.Surface, tween(260), label = "chipBg")
    val fg by animateColorAsState(if (selected) DF.OnPrimary else DF.Text, tween(260), label = "chipFg")
    val border by animateColorAsState(if (selected) DF.Primary else DF.Line, tween(260), label = "chipBorder")
    Row(
        modifier.semantics { this.selected = selected }.pressScale(0.92f, onClick = onClick).height(40.dp).clip(CircleShape).background(bg).border(1.dp, border, CircleShape).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
    }
}

/** Tasto: pieno con il gradiente dell'[accent] verso l'oro forte, oppure superficie con linea forte. [dense] per righe e barre. */
@Composable
fun GoldButton(
    text: String,
    icon: ImageVector?,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    accent: Color = DF.Primary,
    dense: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(if (dense) 14.dp else 18.dp)
    Row(
        modifier.pressScale(0.95f, onClick = onClick).clip(shape)
            .then(
                if (filled) Modifier.background(Brush.linearGradient(listOf(accent, lerp(accent, DF.PrimaryStrong, 0.35f))))
                else Modifier.background(DF.Surface).border(1.dp, DF.LineStrong, shape),
            )
            .padding(horizontal = if (dense) 14.dp else 18.dp, vertical = if (dense) 11.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val fg = if (filled) DF.OnPrimary else DF.Text
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(if (dense) 18.dp else 20.dp))
            Spacer(Modifier.width(if (dense) 6.dp else 8.dp))
        }
        FitText(text, MaterialTheme.typography.labelLarge.copy(fontSize = if (dense) 14.sp else 15.sp), fg)
    }
}

@Composable
fun CardSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    padding: PaddingValues = PaddingValues(18.dp),
    content: @Composable () -> Unit,
) {
    Box(modifier.clip(shape).background(Brush.verticalGradient(listOf(DF.SurfaceHigh, DF.Surface))).border(1.dp, DF.Line, shape).padding(padding)) { content() }
}

/** Riga di un elenco che si può selezionare: tinta al 14% e bordo al 32% dell'[accent]. */
@Composable
fun Modifier.rowSelection(selected: Boolean, accent: Color = DF.Primary): Modifier {
    val bg by animateColorAsState(accent.copy(alpha = if (selected) 0.14f else 0f), tween(240), label = "rowBg")
    val border by animateColorAsState(accent.copy(alpha = if (selected) 0.32f else 0f), tween(240), label = "rowBorder")
    val shape = RoundedCornerShape(22.dp)
    return semantics { this.selected = selected }.clip(shape).background(bg).border(1.dp, border, shape)
}

@Composable
fun Pill(text: String, modifier: Modifier = Modifier, color: Color = DF.Primary) {
    Text(
        text,
        modifier.clip(CircleShape).background(color.copy(alpha = 0.14f)).border(1.dp, color.copy(alpha = 0.32f), CircleShape).padding(horizontal = 9.dp, vertical = 3.dp),
        style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}

/** Icona in uno squircle tinto del suo colore. */
@Composable
fun IconBadge(icon: ImageVector, color: Color = DF.Primary, size: Dp = 40.dp) {
    val shape = RoundedCornerShape(size * 0.27f)
    Box(
        Modifier.size(size).clip(shape).background(color.copy(alpha = 0.14f)).border(1.dp, color.copy(alpha = 0.32f), shape),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = color, modifier = Modifier.size(size * 0.52f)) }
}

/** Anello d'oro che si riempie fino a [progress] (0..1). */
@Composable
fun GoldRing(progress: () -> Float, stroke: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = stroke.toPx()
        // Il tratto sta dentro i bordi: metà spessore di margine per lato.
        val box = Size(size.width - w, size.height - w)
        val at = Offset(w / 2, w / 2)
        drawArc(DF.SurfaceHigher, 0f, 360f, false, at, box, style = Stroke(w))
        drawArc(
            Brush.sweepGradient(listOf(DF.PrimaryStrong, DF.Primary, DF.Secondary, DF.PrimaryStrong)), -90f, 360f * progress(), false, at, box,
            style = Stroke(w, cap = StrokeCap.Round),
        )
    }
}

/** Barra di avanzamento sottile con le estremità tonde. */
@Composable
fun ProgressLine(fraction: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(DF.SurfaceHigher)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0.02f, 1f)).height(4.dp).clip(CircleShape).background(gold))
    }
}

/** Card piccola con un numero che conta. */
@Composable
fun StatCard(icon: ImageVector, value: String, label: String, index: Int, modifier: Modifier, onClick: (() -> Unit)? = null) {
    CardSurface(modifier.reveal(index).then(if (onClick != null) Modifier.pressScale(onClick = onClick) else Modifier), RoundedCornerShape(20.dp), PaddingValues(14.dp)) {
        Column {
            IconBadge(icon, size = 36.dp)
            Spacer(Modifier.height(14.dp))
            AnimatedNumber(value, MaterialTheme.typography.headlineMedium)
            FitText(label, MaterialTheme.typography.bodySmall, DF.Muted)
        }
    }
}

/** Titolo della schermata con riga secondaria animata; [onBack] aggiunge il tasto indietro. */
@Composable
fun ScreenHeader(title: String, subtitle: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null, trailing: @Composable (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            RoundIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Indietro", onClick = onBack)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.displaySmall, color = DF.Text)
            AnimatedContent(subtitle, transitionSpec = { (fadeIn(tween(220)) + slideInVertically { it / 2 }) togetherWith fadeOut(tween(150)) }, label = "sub") {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = DF.Muted)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

/** Intestazione di sezione: a destra un'azione oro con la freccia. */
@Composable
fun SectionHeader(title: String, subtitle: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 26.dp, bottom = 14.dp), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, color = DF.Text)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = DF.Muted)
        }
        if (action != null) Row(Modifier.pressScale(0.9f, onClick = onAction).padding(horizontal = 8.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(action, style = MaterialTheme.typography.labelLarge, color = DF.Primary)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = DF.Primary, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun RoundIconButton(icon: ImageVector, description: String, modifier: Modifier = Modifier, tint: Color = DF.Text, onClick: () -> Unit) {
    Box(
        modifier.pressScale(0.88f, onClick = onClick).size(44.dp).clip(CircleShape).background(DF.Surface).border(1.dp, DF.Line, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = tint, modifier = Modifier.size(21.dp)) }
}

/** Presentazione centrata di una scheda che ha bisogno di un permesso. */
@Composable
fun PermissionIntro(icon: ImageVector, lines: List<String>, goldWord: String, text: String, button: String, note: String? = null, onGrant: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 28.dp).padding(bottom = TabBarSpace),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.reveal(0).breathingGlow()) { IconBadge(icon, size = 104.dp) }
        Spacer(Modifier.height(30.dp))
        AnimatedHeadline(lines, goldWord, startDelay = 120, align = Alignment.CenterHorizontally)
        Spacer(Modifier.height(16.dp))
        Text(text, Modifier.reveal(4), style = MaterialTheme.typography.bodyLarge, color = DF.Muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(26.dp))
        GoldButton(button, icon, Modifier.fillMaxWidth().reveal(6), onClick = onGrant)
        if (note != null) {
            Spacer(Modifier.height(10.dp))
            Text(note, style = MaterialTheme.typography.bodySmall, color = DF.Muted, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val border by animateColorAsState(if (focused) DF.Primary else DF.LineStrong, tween(260), label = "searchBorder")
    Row(
        modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(shape).background(DF.Bg).border(1.dp, border, shape).padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = if (focused) DF.Primary else DF.Muted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = DF.Muted)
            BasicTextField(
                value, onChange, singleLine = true, cursorBrush = SolidColor(DF.Primary), interactionSource = source,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = DF.Text), modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) Icon(Icons.Rounded.Close, "Cancella", tint = DF.Muted, modifier = Modifier.size(20.dp).pressScale(0.8f) { onChange("") })
    }
}

/** Cerchio di selezione: si riempie con un rimbalzo e disegna la spunta. */
@Composable
fun SelectCheck(selected: Boolean, modifier: Modifier = Modifier) {
    val p by animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow), label = "check")
    Box(modifier.size(26.dp).border(1.5.dp, DF.LineStrong, CircleShape), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize().graphicsLayer { scaleX = p; scaleY = p; alpha = p.coerceIn(0f, 1f) }.clip(CircleShape).background(gold),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Check, null, tint = DF.OnPrimary, modifier = Modifier.size(17.dp).graphicsLayer { rotationZ = (1f - p) * -40f }) }
    }
}

/** Numero che scorre in verticale quando cambia. */
@Composable
fun AnimatedNumber(text: String, style: TextStyle, color: Color = DF.Text, modifier: Modifier = Modifier) {
    AnimatedContent(
        text, modifier,
        transitionSpec = { (slideInVertically(spring(0.7f, 400f)) { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut()) },
        label = "num",
    ) { Text(it, style = style, color = color, maxLines = 1) }
}

/** Icona di un'app caricata in modo asincrono, con segnaposto luccicante. */
@Composable
fun AsyncBitmap(key: String, cached: ImageBitmap?, size: Dp, corner: Dp = size * 0.27f, fallback: String = "", load: suspend () -> ImageBitmap?) {
    val bitmap by produceState(cached, key) { if (value == null) value = load() }
    val shape = RoundedCornerShape(corner)
    Box(Modifier.size(size).clip(shape).background(DF.SurfaceHigh).border(1.dp, DF.Line, shape), contentAlignment = Alignment.Center) {
        val b = bitmap
        if (b != null) Image(b, null, Modifier.fillMaxSize())
        else if (fallback.isNotEmpty()) Monogram(fallback, size)
        else Box(Modifier.fillMaxSize().shimmer())
    }
}

@Composable
fun Monogram(name: String, size: Dp) {
    val hue = (abs(name.hashCode()) % 360).toFloat()
    Box(
        Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.hsv(hue, 0.55f, 0.55f), Color.hsv((hue + 40f) % 360f, 0.7f, 0.22f)))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "#",
            fontFamily = DisplayFont, fontWeight = FontWeight.ExtraBold, fontSize = (size.value * 0.46f).sp, color = DF.Text,
        )
    }
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, danger: Boolean = false, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.border(1.dp, DF.LineStrong, shape),
        containerColor = DF.BgElevated,
        tonalElevation = 0.dp,
        shape = shape,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall, color = DF.Text) },
        text = { Text(text, style = MaterialTheme.typography.bodyMedium, color = DF.Muted) },
        confirmButton = { GoldButton(confirm, null, accent = if (danger) DF.Error else DF.Primary, dense = true) { onDismiss(); onConfirm() } },
        dismissButton = { GoldButton("Annulla", null, filled = false, dense = true, onClick = onDismiss) },
    )
}

// ---------- Categorie ----------

fun Category.icon(): ImageVector = when (this) {
    Category.COMUNICAZIONE -> Icons.Rounded.Forum
    Category.SOCIAL -> Icons.Rounded.Groups
    Category.FOTO -> Icons.Rounded.CameraAlt
    Category.VIDEO -> Icons.Rounded.Movie
    Category.MUSICA -> Icons.Rounded.Headphones
    Category.GIOCHI -> Icons.Rounded.SportsEsports
    Category.PRODUTTIVITA -> Icons.Rounded.Checklist
    Category.FINANZA -> Icons.Rounded.AccountBalance
    Category.SHOPPING -> Icons.Rounded.ShoppingBag
    Category.CIBO -> Icons.Rounded.Restaurant
    Category.VIAGGI -> Icons.Rounded.Map
    Category.SALUTE -> Icons.Rounded.FavoriteBorder
    Category.ISTRUZIONE -> Icons.Rounded.School
    Category.NOTIZIE -> Icons.Rounded.AutoStories
    Category.STRUMENTI -> Icons.Rounded.Build
    Category.ACCESSIBILITA -> Icons.Rounded.AccessibilityNew
    Category.ALTRO -> Icons.Rounded.Apps
}

/** Ogni categoria ha una tinta sua, chiara e satura come l'oro da cui parte: vale solo dentro la sua scheda. */
fun Category.color(): Color = Color.hsv((45f + ordinal * 360f / Category.entries.size * 7) % 360f, 0.55f, 0.95f)

// ---------- Formati ----------

private val italian = Locale.ITALIAN

fun formatSize(bytes: Long): String = when {
    bytes <= 0 -> "0 MB"
    bytes < 1024L * 1024 -> String.format(italian, "%.0f KB", bytes / 1024.0)
    bytes < 1024L * 1024 * 1024 -> String.format(italian, "%.0f MB", bytes / 1024.0 / 1024.0)
    else -> String.format(italian, "%.1f GB", bytes / 1024.0 / 1024.0 / 1024.0)
}

fun relativeDate(millis: Long): String {
    if (millis <= 0) return "mai"
    val days = Duration.between(Instant.ofEpochMilli(millis), Instant.now()).toDays()
    return when {
        days < 1 -> "oggi"
        days < 2 -> "ieri"
        days < 7 -> "$days giorni fa"
        days < 30 -> "${days / 7} sett. fa"
        days < 365 -> if (days / 30 == 1L) "1 mese fa" else "${days / 30} mesi fa"
        else -> if (days / 365 == 1L) "1 anno fa" else "${days / 365} anni fa"
    }
}

fun plural(n: Int, one: String, many: String) = if (n == 1) "1 $one" else "$n $many"
