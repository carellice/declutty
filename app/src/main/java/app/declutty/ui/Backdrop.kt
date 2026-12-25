package app.declutty.ui

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.declutty.R
import app.declutty.ui.theme.DF
import app.declutty.ui.theme.Motion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Animazioni spente in Android: Compose azzera già le durate, chi chiama salta anche le attese e la splash. */
@Composable
fun animationsDisabled(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/** Fondale vivo: nebulose oro e ambra che derivano in 32s e pulviscolo avorio che sale. [scroll] in pixel lo sposta un poco. */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier, scroll: () -> Float = { 0f }) {
    val t = rememberInfiniteTransition(label = "aurora")
    val a by t.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(32_000, easing = LinearEasing)), label = "a")
    Canvas(modifier.fillMaxSize()) {
        drawRect(DF.Bg)
        val w = size.width
        val h = size.height
        val s = scroll()
        fun blob(c: Offset, r: Float, color: Color) = drawCircle(Brush.radialGradient(listOf(color, Color.Transparent), c, r), r, c)
        blob(Offset(w * (0.18f + 0.14f * cos(a)), h * 0.06f + 50f * sin(a * 2) - s * 0.2f), w * 0.95f, Color(0x38FFB800))
        blob(Offset(w * (0.95f + 0.08f * sin(a)), h * (0.38f + 0.05f * cos(a)) - s * 0.1f), w * 0.75f, Color(0x24FFD84D))
        blob(Offset(w * (0.35f + 0.2f * sin(a + 1.3f)), h * (0.92f + 0.04f * sin(a * 3))), w * 1.05f, Color(0x1F8A5A00))
        val phase = a / (2 * PI).toFloat()
        for (i in 0 until 34) {
            val sx = seed(i * 3 + 1); val sy = seed(i * 7 + 2); val sp = 0.35f + seed(i * 11 + 3)
            val y = ((sy - phase * sp) % 1f + 1f) % 1f
            val tw = 0.5f + 0.5f * sin(a * 6 * sp + sx * 20)
            drawCircle(DF.Secondary.copy(alpha = 0.08f + 0.28f * tw * (1f - y * 0.6f)), (0.6f + seed(i * 5 + 4) * 1.8f) * density, Offset(sx * w, y * h))
        }
    }
}

private fun seed(i: Int): Float = ((sin(i * 12.9898) * 43758.5453) % 1.0).let { abs(it) }.toFloat()

/** Il marchio di D Clutty (la D con il pennello) in oro. L'icona monocromatica ha molto margine: si ingrandisce e si ritaglia. */
@Composable
fun AppMark(size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Image(
            painterResource(R.drawable.ic_launcher_mono), null,
            Modifier.requiredSize(size * 2.1f).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
                drawContent()
                drawRect(
                    Brush.linearGradient(listOf(DF.Secondary, DF.Primary, DF.PrimaryStrong), this.size.let { Offset(it.width * 0.3f, it.height * 0.25f) }, this.size.let { Offset(it.width * 0.7f, it.height * 0.75f) }),
                    blendMode = BlendMode.SrcIn,
                )
            },
        )
    }
}

/** Apertura: il marchio cade ruotando, il nome si compone lettera per lettera, poi un foro circolare rivela l'app. Circa un secondo e mezzo. */
@Composable
fun SplashOverlay(onFinished: () -> Unit) {
    val mark = remember { Animatable(0f) }
    val letters = remember { List(NAME.length) { Animatable(0f) } }
    val tagline = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }
    val hole = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { mark.animateTo(1f, tween(640, easing = Motion.Mark)) }
        letters.forEachIndexed { i, l -> launch { delay(220L + i * 35L); l.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 1680f)) } }
        launch { delay(595); tagline.animateTo(1f, tween(210, easing = Motion.Letter)) }
        delay(1075)
        launch { exit.animateTo(1f, tween(130, easing = Motion.Standard)) }
        delay(60)
        hole.animateTo(1f, tween(360, easing = Motion.Reveal))
        onFinished()
    }
    Box(
        Modifier.fillMaxSize()
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawRect(DF.Bg)
                val glow = size.minDimension * 0.7f
                drawCircle(Brush.radialGradient(listOf(DF.PrimaryStrong.copy(alpha = 0.28f * mark.value), Color.Transparent), center, glow), glow)
                drawContent()
                val r = hole.value * hypot(size.width, size.height) / 2f * 1.08f
                if (r > 0f) {
                    drawCircle(Color.Black, r, blendMode = BlendMode.Clear)
                    drawCircle(DF.Primary.copy(alpha = (1f - hole.value) * 0.9f), r, style = Stroke(3.dp.toPx()))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.graphicsLayer { alpha = 1f - exit.value; translationY = -10.dp.toPx() * exit.value }
                .clearAndSetSemantics { contentDescription = NAME },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppMark(
                92.dp,
                Modifier.graphicsLayer {
                    val m = mark.value
                    translationY = -48.dp.toPx() * (1f - m)
                    val s = 0.44f + 0.56f * m
                    scaleX = s; scaleY = s
                    rotationZ = -9f * (1f - m)
                    alpha = (m * 2f).coerceAtMost(1f)
                },
            )
            Spacer(Modifier.height(20.dp))
            Row {
                NAME.forEachIndexed { i, ch ->
                    Text(
                        ch.toString(), style = MaterialTheme.typography.displayLarge, color = if (i == 0) DF.Text else DF.Primary,
                        modifier = Modifier.graphicsLayer {
                            val v = letters[i].value
                            alpha = v.coerceIn(0f, 1f)
                            translationY = 32.dp.toPx() * (1f - v)
                            rotationZ = 5f * (1f - v)
                            transformOrigin = TransformOrigin(0.5f, 1f)
                        },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Meno app, più spazio", style = MaterialTheme.typography.titleMedium, color = DF.Muted,
                modifier = Modifier.graphicsLayer { alpha = tagline.value; translationY = (1f - tagline.value) * 10.dp.toPx() },
            )
        }
    }
}

private const val NAME = "D Clutty"

/** Titolo grande: le parole salgono una alla volta ruotando in avanti, poi [goldWord] riceve la sottolineatura disegnata a mano. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimatedHeadline(lines: List<String>, goldWord: String, modifier: Modifier = Modifier, startDelay: Long = 0, align: Alignment.Horizontal = Alignment.Start) {
    val words = lines.map { it.split(' ') }
    val still = animationsDisabled()
    var played by rememberSaveable { mutableStateOf(still) }
    val initial = remember { if (played) 1f else 0f }
    val anims = remember { List(words.sumOf { it.size }) { Animatable(initial) } }
    val underline = remember { Animatable(initial) }
    LaunchedEffect(Unit) {
        if (played) return@LaunchedEffect
        delay(startDelay)
        played = true
        anims.forEachIndexed { i, a -> launch { delay(i * 70L); a.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 260f)) } }
        delay(anims.size * 70L + 250)
        underline.animateTo(1f, tween(700, easing = Motion.Reveal))
    }
    Column(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = lines.joinToString(" "); heading() }) {
        var index = 0
        words.forEach { line ->
            // FlowRow: con i caratteri ingranditi le parole vanno a capo invece di uscire dallo schermo.
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, align)) {
                line.forEach { word ->
                    val a = anims[index++]
                    val gold = word.trim(',', '.') == goldWord
                    Text(
                        word, style = MaterialTheme.typography.displayMedium, color = if (gold) DF.Primary else DF.Text,
                        modifier = Modifier.graphicsLayer {
                            alpha = a.value.coerceIn(0f, 1f)
                            translationY = (1f - a.value) * 28.dp.toPx()
                            rotationX = (1f - a.value) * -50f
                        }.then(if (gold) Modifier.underline { underline.value } else Modifier),
                    )
                }
            }
        }
    }
}

/** Tratto ondulato in oro forte sotto la parola, disegnato fino a [progress]. */
private fun Modifier.underline(progress: () -> Float): Modifier = drawWithContent {
    drawContent()
    val p = progress()
    if (p <= 0f) return@drawWithContent
    val y = size.height * 0.96f
    val path = Path().apply {
        moveTo(0f, y)
        for (s in 1..24) {
            val f = s / 24f
            if (f > p) break
            lineTo(size.width * 0.96f * f, y + sin(f * PI.toFloat() * 2.2f) * 3.dp.toPx() - f * 4.dp.toPx())
        }
    }
    drawPath(path, DF.PrimaryStrong, style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round))
}
