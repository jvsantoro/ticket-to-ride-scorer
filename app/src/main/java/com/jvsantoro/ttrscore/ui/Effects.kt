package com.jvsantoro.ttrscore.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jvsantoro.ttrscore.R
import com.jvsantoro.ttrscore.model.TrainColor
import kotlin.random.Random

// ---------------------------------------------------------------------------
// Motion settings
// ---------------------------------------------------------------------------

/** False when the phone's "Remove animations" setting is on. */
@Composable
fun animationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
}

// ---------------------------------------------------------------------------
// Player icon: a train car in side profile
// ---------------------------------------------------------------------------

/** A boxcar seen from the side, painted in the player's train color. [size] is its width. */
@Composable
fun TrainCarBadge(color: TrainColor, size: Dp = 48.dp, modifier: Modifier = Modifier) {
    val wheel = MaterialTheme.colorScheme.onSurface
    val body = color.color
    Canvas(modifier.width(size).height(size * 0.6f)) { drawBoxcar(body, wheel, Offset.Zero, this.size.width) }
}

/** Draws a boxcar [w] wide (and 0.6×[w] tall) with its top-left at [at]. */
private fun DrawScope.drawBoxcar(body: Color, wheel: Color, at: Offset, w: Float) {
    val u = w / 40f
    fun o(x: Float, y: Float) = Offset(at.x + x * u, at.y + y * u)
    val shade = lerp(body, Color.Black, 0.35f)
    // couplers
    drawRect(wheel, o(0f, 15f), Size(2.5f * u, 1.6f * u))
    drawRect(wheel, o(37.5f, 15f), Size(2.5f * u, 1.6f * u))
    // body, roof and underframe
    drawRoundRect(body, o(2f, 2.5f), Size(36f * u, 15f * u), CornerRadius(1.5f * u))
    drawRect(shade, o(1f, 1f), Size(38f * u, 2.2f * u))
    drawRect(wheel, o(3f, 17f), Size(34f * u, 2f * u))
    // sliding door and panel seams
    drawRect(shade, o(15f, 4.5f), Size(10f * u, 11.5f * u))
    drawRect(body, o(16f, 5.5f), Size(8f * u, 9.5f * u))
    drawLine(shade, o(20f, 5.5f), o(20f, 15f), 0.6f * u)
    drawLine(shade, o(8.5f, 4.5f), o(8.5f, 16f), 0.6f * u)
    drawLine(shade, o(31.5f, 4.5f), o(31.5f, 16f), 0.6f * u)
    // two trucks of two wheels
    for (x in listOf(8f, 13f, 27f, 32f)) {
        drawCircle(wheel, 2.6f * u, o(x, 21f))
        drawCircle(body, 0.9f * u, o(x, 21f))
    }
}

// ---------------------------------------------------------------------------
// A little train that runs across a player's card when they claim a route
// ---------------------------------------------------------------------------

/**
 * Runs a locomotive pulling [cars] cars across the full width each time [trigger] goes up.
 * Draws nothing while idle.
 */
@Composable
fun PassingTrain(trigger: Int, cars: Int, color: Color, modifier: Modifier = Modifier) {
    if (!animationsEnabled()) return
    val progress = remember { Animatable(1f) }
    val last = remember { intArrayOf(trigger) }
    LaunchedEffect(trigger) {
        if (trigger > last[0]) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1300, easing = FastOutSlowInEasing))
        }
        last[0] = trigger
    }
    val loco = Rail.colors.stubDark
    val brass = Rail.colors.stubAccent
    val wheel = MaterialTheme.colorScheme.onSurface
    Canvas(modifier.fillMaxWidth().height(16.dp)) {
        val p = progress.value
        if (p >= 1f) return@Canvas
        val carW = 22.dp.toPx()
        val gap = 3.dp.toPx()
        val locoW = 30.dp.toPx()
        val trainW = locoW + cars * (carW + gap)
        // Head starts just off the left edge and the tail leaves past the right edge.
        val head = -locoW + p * (size.width + trainW + locoW)
        val h = size.height
        val u = locoW / 30f
        // Locomotive faces right: boiler, chimney, cab at the back.
        drawRoundRect(loco, Offset(head - 30 * u, h - 10 * u), Size(19 * u, 7 * u), CornerRadius(2 * u))
        drawRect(loco, Offset(head - 14 * u, h - 15 * u), Size(3 * u, 5 * u))
        drawRect(loco, Offset(head - 30 * u, h - 15 * u), Size(9 * u, 12 * u))
        drawRect(brass, Offset(head - 28 * u, h - 13.5f * u), Size(5 * u, 3.5f * u))
        drawRect(brass, Offset(head - 30 * u, h - 3.5f * u), Size(30 * u, 1.2f * u))
        for (x in listOf(-25f, -17f, -9f)) drawCircle(wheel, 2.2f * u, Offset(head + x * u, h - 2.2f * u))
        // Cars behind it, in the player's color.
        for (i in 0 until cars) {
            val left = head - locoW - gap - (i + 1) * carW - i * gap
            drawBoxcar(color, wheel, Offset(left, h - carW * 0.6f), carW)
        }
    }
}

// ---------------------------------------------------------------------------
// Confetti for the winner
// ---------------------------------------------------------------------------

private class Piece(
    val x: Float, val drift: Float, val delay: Float, val speed: Float,
    val w: Float, val h: Float, val spin: Float, val color: Color,
)

/** One burst of falling confetti in the train colors, replayed whenever [key] changes. */
@Composable
fun ConfettiBurst(key: Any, modifier: Modifier = Modifier) {
    if (!animationsEnabled()) return
    val brass = Rail.colors.stubAccent
    val colors = TrainColor.entries.map { it.color } + brass + Color(0xFFFBF5E6)
    val pieces = remember(key) {
        val r = Random(key.hashCode())
        List(110) {
            Piece(
                x = r.nextFloat(),
                drift = (r.nextFloat() - 0.5f) * 0.3f,
                delay = r.nextFloat() * 0.35f,
                speed = 0.7f + r.nextFloat() * 0.6f,
                w = 6f + r.nextFloat() * 6f,
                h = 9f + r.nextFloat() * 8f,
                spin = (r.nextFloat() - 0.5f) * 1440f,
                color = colors[r.nextInt(colors.size)],
            )
        }
    }
    val time = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { time.animateTo(1f, tween(3600, easing = LinearEasing)) }
    Canvas(modifier.fillMaxSize()) {
        val t = time.value
        if (t >= 1f) return@Canvas
        val d = density
        pieces.forEach { pc ->
            val local = ((t - pc.delay) / (1f - pc.delay)).coerceIn(0f, 1f)
            if (local <= 0f) return@forEach
            val y = (-0.08f + local * pc.speed * 1.25f) * size.height
            val x = (pc.x + pc.drift * local + 0.02f * kotlin.math.sin(local * 18f + pc.x * 10f)) * size.width
            val alpha = if (local > 0.8f) (1f - local) / 0.2f else 1f
            rotate(pc.spin * local, Offset(x, y)) {
                drawRect(
                    pc.color.copy(alpha = alpha),
                    Offset(x - pc.w * d / 2, y - pc.h * d / 2),
                    Size(pc.w * d, pc.h * d * (0.35f + 0.65f * kotlin.math.abs(kotlin.math.cos(local * 9f + pc.x * 6f)))),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Whistle
// ---------------------------------------------------------------------------

/** Plays the steam whistle once at media volume; silent when the phone is on silent or vibrate. */
fun playWhistle(context: Context) {
    val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    if (audio != null && audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
    val attrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    val sessionId = audio?.generateAudioSessionId() ?: 0
    val player = MediaPlayer.create(context, R.raw.whistle, attrs, sessionId) ?: return
    player.setOnCompletionListener { it.release() }
    player.start()
}
