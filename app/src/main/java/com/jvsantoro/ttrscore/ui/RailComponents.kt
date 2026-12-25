package com.jvsantoro.ttrscore.ui

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jvsantoro.ttrscore.model.TrainColor

// ---------------------------------------------------------------------------
// Screen scaffolding
// ---------------------------------------------------------------------------

/** Parchment with a faint map grid and a compass rose in the lower right. */
fun Modifier.paper(background: Color, line: Color, rose: Color): Modifier = drawBehind {
    drawRect(background)
    val step = 28.dp.toPx()
    var x = 0f
    while (x < size.width) { drawLine(line, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
    var y = 0f
    while (y < size.height) { drawLine(line, Offset(0f, y), Offset(size.width, y), 1f); y += step }

    // Compass rose, mostly off the right edge.
    val r = 130.dp.toPx()
    val c = Offset(size.width - r * 0.45f, size.height - r * 1.2f)
    val stroke = Stroke(width = 1.5.dp.toPx())
    drawCircle(rose, r, c, style = stroke)
    drawCircle(rose, r * 0.82f, c, style = stroke)
    val ns = Path().apply {
        moveTo(c.x, c.y - r); lineTo(c.x + r * 0.13f, c.y); lineTo(c.x, c.y + r); lineTo(c.x - r * 0.13f, c.y); close()
    }
    drawPath(ns, rose)
    val ew = Path().apply {
        moveTo(c.x - r, c.y); lineTo(c.x, c.y - r * 0.13f); lineTo(c.x + r, c.y); lineTo(c.x, c.y + r * 0.13f); close()
    }
    drawPath(ew, rose, style = stroke)
}

/** A screen with the vintage header, parchment background and optional bottom bar. */
@Composable
fun RailScreen(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val rail = Rail.colors
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxSize()
            .paper(scheme.background, rail.paperLine, scheme.primary.copy(alpha = 0.07f))
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = { RailTopBar(title, subtitle, onBack, actions) },
            bottomBar = bottomBar,
            content = content,
        )
    }
}

@Composable
fun RailTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val rail = Rail.colors
    Column {
        Row(
            Modifier
                .background(rail.header)
                .statusBarsPadding()
                .fillMaxWidth()
                .height(64.dp)
                .padding(start = if (onBack == null) 16.dp else 4.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = rail.onHeader)
                }
            }
            Column(Modifier.weight(1f)) {
                if (subtitle != null) {
                    Text(
                        subtitle.uppercase(),
                        color = rail.headerMuted,
                        fontFamily = SourceSans,
                        fontSize = 11.sp,
                        letterSpacing = 1.6.sp,
                    )
                }
                Text(title, color = rail.onHeader, fontFamily = Playfair, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        TrackStrip()
    }
}

/** Rails and sleepers under the header. */
@Composable
fun TrackStrip(modifier: Modifier = Modifier) {
    val rail = Rail.colors
    val bg = MaterialTheme.colorScheme.background
    Canvas(modifier.fillMaxWidth().height(10.dp)) {
        drawRect(bg)
        val tie = 4.dp.toPx()
        val gap = 9.dp.toPx()
        var x = 0f
        while (x < size.width) { drawRect(rail.track, Offset(x, 0f), Size(tie, size.height)); x += tie + gap }
        val h = 2.dp.toPx()
        drawRect(rail.rail, Offset.Zero, Size(size.width, h))
        drawRect(rail.rail, Offset(0f, size.height - h), Size(size.width, h))
    }
}

/** Header-style pill button (outlined brass) for top-bar actions like Undo. */
@Composable
fun HeaderPillButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    val rail = Rail.colors
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, rail.brass),
        modifier = Modifier.alpha(if (enabled) 1f else 0.45f),
    ) {
        Text(
            text,
            color = rail.onHeader,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
        )
    }
}

/** Big brass-rimmed main action in a parchment bottom bar. */
@Composable
fun RailBottomButton(text: String, onClick: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
        RailPrimaryButton(
            text, onClick,
            Modifier
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .fillMaxWidth()
        )
    }
}

@Composable
fun RailPrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val rail = Rail.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        border = BorderStroke(2.dp, rail.brass),
        colors = ButtonDefaults.buttonColors(containerColor = rail.header, contentColor = rail.onHeader),
        modifier = modifier.height(54.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp))
    }
}

// ---------------------------------------------------------------------------
// Cards
// ---------------------------------------------------------------------------

/** Parchment card with a band of the player's train color across the top. */
@Composable
fun PlayerCard(
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    val border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
    val inner: @Composable () -> Unit = {
        Column {
            Box(Modifier.fillMaxWidth().height(8.dp).background(color))
            content()
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, shape = shape, color = MaterialTheme.colorScheme.surface, border = border, modifier = modifier.fillMaxWidth(), content = inner)
    } else {
        Surface(shape = shape, color = MaterialTheme.colorScheme.surface, border = border, modifier = modifier.fillMaxWidth(), content = inner)
    }
}

/** Big serif score that rolls up or down to its new value. */
@Composable
fun ScoreText(value: Int, modifier: Modifier = Modifier, fontSize: Int = 40) {
    val shown by animateIntAsState(value, animationSpec = tween(450), label = "score")
    Text(
        "$shown",
        modifier = modifier,
        fontFamily = Playfair,
        fontWeight = FontWeight.ExtraBold,
        fontSize = fontSize.sp,
        lineHeight = fontSize.sp,
        color = MaterialTheme.colorScheme.primary,
    )
}

// ---------------------------------------------------------------------------
// Train pieces
// ---------------------------------------------------------------------------

/** Round badge in the player's color with a small locomotive drawn on it. */
@Composable
fun LocomotiveBadge(color: TrainColor, size: Dp = 40.dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .background(color.color, CircleShape)
            .border(1.dp, Color.Black.copy(alpha = 0.15f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size * 0.6f)) {
            val u = this.size.width / 24f
            val s = Stroke(width = 1.8f * u, cap = StrokeCap.Round)
            val w = Color.White
            drawRoundRect(w, Offset(4 * u, 4 * u), Size(16 * u, 12 * u), CornerRadius(3 * u), style = s)
            drawLine(w, Offset(4 * u, 10 * u), Offset(20 * u, 10 * u), s.width)
            drawCircle(w, 1.5f * u, Offset(8.5f * u, 18.5f * u), style = s)
            drawCircle(w, 1.5f * u, Offset(15.5f * u, 18.5f * u), style = s)
            drawLine(w, Offset(8 * u, 21 * u), Offset(6.5f * u, 23 * u), s.width, StrokeCap.Round)
            drawLine(w, Offset(16 * u, 21 * u), Offset(17.5f * u, 23 * u), s.width, StrokeCap.Round)
        }
    }
}

/** A row of [count] little train cars in [color]. */
@Composable
fun TrainCars(count: Int, color: Color, modifier: Modifier = Modifier) {
    val carW = 8.dp
    val gap = 2.dp
    Canvas(modifier.width(carW * count + gap * (count - 1)).height(12.dp)) {
        val w = carW.toPx()
        val g = gap.toPx()
        val r = CornerRadius(2.dp.toPx())
        for (i in 0 until count) {
            val left = i * (w + g)
            drawRoundRect(color, Offset(left, 0f), Size(w, size.height), r)
            drawRect(Color.Black.copy(alpha = 0.25f), Offset(left, size.height - 2.dp.toPx()), Size(w, 2.dp.toPx()))
        }
    }
}

/** Route button: little cars for the length, then "length · +points". */
@Composable
fun RouteButton(length: Int, points: Int, color: Color, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        color = Rail.colors.buttonFill,
        border = BorderStroke(1.dp, scheme.outline),
        modifier = modifier
            .height(56.dp)
            .alpha(if (enabled) 1f else 0.38f),
    ) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            TrainCars(length, color)
            Spacer(Modifier.height(5.dp))
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("$length") }
                    withStyle(SpanStyle(color = scheme.onSurfaceVariant)) { append(" · ") }
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = scheme.primary)) { append("+$points") }
                },
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurface,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Ticket stubs
// ---------------------------------------------------------------------------

/** Rectangle with a semicircle bitten out of the middle of each short side. */
class TicketStubShape(private val notch: Dp = 6.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { notch.toPx() }
        val body = Path().apply { addRect(Rect(Offset.Zero, size)) }
        val bites = Path().apply {
            addOval(Rect(Offset(0f, size.height / 2), r))
            addOval(Rect(Offset(size.width, size.height / 2), r))
        }
        return Outline.Generic(Path.combine(PathOperation.Difference, body, bites))
    }
}

/**
 * A ticket stub: a small label, a dashed tear line, then the value.
 * Tappable when [onClick] is set.
 */
@Composable
fun TicketStub(
    label: String,
    value: String,
    container: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    valueColor: Color = contentColor,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    fillWidth: Boolean = false,
) {
    val row: @Composable () -> Unit = {
        Row(
            Modifier.padding(start = 18.dp, end = 16.dp).height(40.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                color = contentColor,
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 0.8.sp,
                modifier = if (fillWidth) Modifier.weight(1f) else Modifier,
            )
            Spacer(Modifier.width(10.dp))
            DashedDivider(contentColor.copy(alpha = 0.55f))
            Spacer(Modifier.width(10.dp))
            Text(value, color = valueColor, fontFamily = Playfair, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            if (trailing != null) {
                Spacer(Modifier.width(6.dp))
                trailing()
            }
        }
    }
    val shape = TicketStubShape()
    val m = if (fillWidth) modifier.fillMaxWidth() else modifier
    if (onClick != null) {
        Surface(onClick = onClick, shape = shape, color = container, modifier = m) { row() }
    } else {
        Surface(shape = shape, color = container, modifier = m) { row() }
    }
}

@Composable
private fun DashedDivider(color: Color) {
    Canvas(Modifier.width(1.5.dp).height(24.dp)) {
        drawLine(
            color, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height),
            strokeWidth = size.width,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())),
        )
    }
}

/** Uppercase spaced eyebrow label in the secondary (brass/brown) color. */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier,
        color = MaterialTheme.colorScheme.secondary,
        style = MaterialTheme.typography.labelMedium,
        letterSpacing = 1.4.sp,
    )
}
