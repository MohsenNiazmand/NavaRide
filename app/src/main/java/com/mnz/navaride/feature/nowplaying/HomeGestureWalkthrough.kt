package com.mnz.navaride.feature.nowplaying

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mnz.navaride.R

private enum class GuideStep(val titleRes: Int, val descRes: Int) {
    TRACK_SWIPE(R.string.gesture_guide_swipe_title, R.string.gesture_guide_swipe_desc),
    FOLDER_SWIPE(R.string.gesture_guide_folder_title, R.string.gesture_guide_folder_desc),
    TWO_FINGER_VOLUME(R.string.gesture_guide_volume_title, R.string.gesture_guide_volume_desc),
    TWO_FINGER_SEEK(R.string.gesture_guide_seek_title, R.string.gesture_guide_seek_desc),
    DOUBLE_TAP_PLAY_PAUSE(R.string.gesture_guide_double_tap_title, R.string.gesture_guide_double_tap_desc)
}

/**
 * Interactive 3-step animated onboarding walkthrough shown on first launch right inside the
 * active Home gesture zone (above the Seek Bar).
 */
@Composable
fun HomeGestureWalkthroughOverlay(
    accent: Color,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val steps = GuideStep.entries
    var currentStepIndex by rememberSaveable { mutableIntStateOf(0) }
    val step = steps[currentStepIndex.coerceIn(steps.indices)]
    val isLastStep = currentStepIndex >= steps.lastIndex

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF060C16).copy(alpha = 0.90f))
            .border(1.5.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header row: Badge + Step counter + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.gesture_guide_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.gesture_guide_skip),
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }

            // Center animated demonstration stage (step-by-step)
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 5 }) togetherWith
                        (fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { -it / 5 })
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                label = "gestureWalkthroughStep"
            ) { activeStep ->
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Animated Canvas visual demonstration
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        when (activeStep) {
                            GuideStep.TRACK_SWIPE -> TrackSwipeAnimation(accent = accent)
                            GuideStep.FOLDER_SWIPE -> OneFingerFolderAnimation(accent = accent)
                            GuideStep.TWO_FINGER_VOLUME -> TwoFingerVolumeAnimation(accent = accent)
                            GuideStep.TWO_FINGER_SEEK -> TwoFingerSeekAnimation(accent = accent)
                            GuideStep.DOUBLE_TAP_PLAY_PAUSE -> DoubleTapPlayPauseAnimation(accent = accent)
                        }
                    }

                    // Step title & description
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.gesture_guide_step_counter, currentStepIndex + 1, steps.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = accent.copy(alpha = 0.85f),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(activeStep.titleRes),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = stringResource(activeStep.descRes),
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.80f)
                        )
                    }
                }
            }

            // Bottom row: Page dots + Next / Got It button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.indices.forEach { idx ->
                        val active = idx == currentStepIndex
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (active) 24.dp else 8.dp)
                                .clip(CircleShape)
                                .background(if (active) accent else Color.White.copy(alpha = 0.25f))
                        )
                    }
                }

                Button(
                    onClick = {
                        if (isLastStep) {
                            onDismiss()
                        } else {
                            currentStepIndex++
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier.height(44.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (isLastStep) R.string.gesture_guide_got_it else R.string.gesture_guide_next
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackSwipeAnimation(accent: Color) {
    val transition = rememberInfiniteTransition(label = "trackSwipe")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "swipeX"
    )

    Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
        val cy = size.height * 0.52f
        val startX = size.width * 0.22f
        val endX = size.width * 0.78f
        val curX = startX + (endX - startX) * progress

        // Stylized track card shifting gently with swipe
        val cardW = size.width * 0.34f
        val cardH = size.height * 0.50f
        val cardOffset = (progress - 0.5f) * 26.dp.toPx()
        drawRoundRect(
            color = accent.copy(alpha = 0.14f),
            topLeft = Offset((size.width - cardW) / 2f + cardOffset, (size.height - cardH) / 2f - 8.dp.toPx()),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
        )
        drawRoundRect(
            color = accent.copy(alpha = 0.45f),
            topLeft = Offset((size.width - cardW) / 2f + cardOffset, (size.height - cardH) / 2f - 8.dp.toPx()),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx())
        )

        // Motion trail line
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, accent.copy(alpha = 0.75f), Color.Transparent),
                startX = startX,
                endX = endX
            ),
            start = Offset(startX, cy),
            end = Offset(endX, cy),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Single glowing finger orb
        drawFingerOrb(center = Offset(curX, cy), accent = accent)
    }
}

@Composable
private fun TwoFingerVolumeAnimation(accent: Color) {
    val transition = rememberInfiniteTransition(label = "volumeDrag")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "volY"
    )

    Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
        val topY = size.height * 0.22f
        val bottomY = size.height * 0.78f
        val curY = bottomY - (bottomY - topY) * progress

        // Animated vertical volume bar on the right side
        val barX = size.width * 0.72f
        val barW = 14.dp.toPx()
        val barH = bottomY - topY
        drawRoundRect(
            color = Color.White.copy(alpha = 0.14f),
            topLeft = Offset(barX, topY),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
        )
        val fillH = (barH * (0.2f + 0.75f * progress)).coerceIn(barW, barH)
        drawRoundRect(
            color = accent,
            topLeft = Offset(barX, bottomY - fillH),
            size = Size(barW, fillH),
            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
        )

        // Two side-by-side finger orbs gliding vertically
        val f1X = size.width * 0.30f
        val f2X = size.width * 0.48f
        drawLine(
            color = accent.copy(alpha = 0.35f),
            start = Offset(f1X, topY),
            end = Offset(f1X, bottomY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = accent.copy(alpha = 0.35f),
            start = Offset(f2X, topY),
            end = Offset(f2X, bottomY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawFingerOrb(center = Offset(f1X, curY), accent = accent)
        drawFingerOrb(center = Offset(f2X, curY), accent = accent)
    }
}

@Composable
private fun OneFingerFolderAnimation(accent: Color) {
    val transition = rememberInfiniteTransition(label = "folderVerticalSwipe")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "folderY"
    )

    Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
        val topY = size.height * 0.20f
        val bottomY = size.height * 0.80f
        val curY = bottomY - (bottomY - topY) * progress

        // Two stacked stylized folders on the left switching active highlight
        val fw = size.width * 0.28f
        val fh = size.height * 0.30f
        val fx = size.width * 0.16f
        val topAlpha = 0.35f + progress * 0.65f
        val botAlpha = 1f - progress * 0.65f
        drawMiniFolder(Offset(fx, size.height * 0.14f), Size(fw, fh), accent.copy(alpha = topAlpha))
        drawMiniFolder(Offset(fx, size.height * 0.56f), Size(fw, fh), accent.copy(alpha = botAlpha))

        // Single glowing finger orb gliding vertically on the right
        val fingerX = size.width * 0.70f
        drawLine(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, accent.copy(alpha = 0.75f), Color.Transparent),
                startY = topY,
                endY = bottomY
            ),
            start = Offset(fingerX, topY),
            end = Offset(fingerX, bottomY),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawFingerOrb(center = Offset(fingerX, curY), accent = accent)
    }
}

@Composable
private fun TwoFingerSeekAnimation(accent: Color) {
    val transition = rememberInfiniteTransition(label = "seekDrag")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "seekX"
    )

    Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
        val startX = size.width * 0.16f
        val endX = size.width * 0.84f
        val curX = startX + (endX - startX) * progress

        // Mini animated seek bar at the top
        val barY = size.height * 0.28f
        val barH = 8.dp.toPx()
        drawRoundRect(
            color = Color.White.copy(alpha = 0.16f),
            topLeft = Offset(startX, barY - barH / 2f),
            size = Size(endX - startX, barH),
            cornerRadius = CornerRadius(barH / 2f, barH / 2f)
        )
        drawRoundRect(
            color = accent,
            topLeft = Offset(startX, barY - barH / 2f),
            size = Size((curX - startX).coerceAtLeast(barH), barH),
            cornerRadius = CornerRadius(barH / 2f, barH / 2f)
        )
        drawCircle(
            color = Color.White,
            radius = 8.dp.toPx(),
            center = Offset(curX, barY)
        )

        // Two vertically-paired finger orbs gliding horizontally
        val y1 = size.height * 0.56f
        val y2 = size.height * 0.76f
        drawLine(accent.copy(alpha = 0.35f), Offset(startX, y1), Offset(endX, y1), 2.dp.toPx(), StrokeCap.Round)
        drawLine(accent.copy(alpha = 0.35f), Offset(startX, y2), Offset(endX, y2), 2.dp.toPx(), StrokeCap.Round)
        drawFingerOrb(center = Offset(curX, y1), accent = accent, radiusDp = 10f)
        drawFingerOrb(center = Offset(curX, y2), accent = accent, radiusDp = 10f)
    }
}

@Composable
private fun DoubleTapPlayPauseAnimation(accent: Color) {
    val transition = rememberInfiniteTransition(label = "doubleTap")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tapPulse"
    )

    Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        // Two expanding ripple rings simulating a crisp double-tap
        val r1 = (12f + phase * 42f).dp.toPx()
        val a1 = (1f - phase).coerceIn(0f, 1f) * 0.75f
        drawCircle(
            color = accent.copy(alpha = a1),
            radius = r1,
            center = center,
            style = Stroke(width = 2.5.dp.toPx())
        )

        val p2 = ((phase - 0.25f) / 0.75f).coerceIn(0f, 1f)
        if (phase > 0.25f) {
            val r2 = (12f + p2 * 42f).dp.toPx()
            val a2 = (1f - p2).coerceIn(0f, 1f) * 0.85f
            drawCircle(
                color = accent.copy(alpha = a2),
                radius = r2,
                center = center,
                style = Stroke(width = 2.5.dp.toPx())
            )
        }

        // Center finger orb
        drawFingerOrb(center = center, accent = accent, radiusDp = 13f)
    }
}

private fun DrawScope.drawFingerOrb(center: Offset, accent: Color, radiusDp: Float = 12f) {
    val r = radiusDp.dp.toPx()
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.55f), Color.Transparent),
            center = center,
            radius = r * 2.2f
        ),
        radius = r * 2.2f,
        center = center
    )
    drawCircle(
        color = accent,
        radius = r,
        center = center,
        style = Stroke(width = 2.dp.toPx())
    )
    drawCircle(
        color = Color.White,
        radius = r * 0.42f,
        center = center
    )
}

private fun DrawScope.drawMiniFolder(topLeft: Offset, size: Size, color: Color) {
    val tabW = size.width * 0.42f
    val tabH = size.height * 0.22f
    drawRoundRect(
        color = color.copy(alpha = color.alpha * 0.22f),
        topLeft = Offset(topLeft.x, topLeft.y + tabH * 0.5f),
        size = Size(size.width, size.height - tabH * 0.5f),
        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
    )
    drawRoundRect(
        color = color,
        topLeft = topLeft,
        size = Size(tabW, tabH),
        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
        style = Stroke(width = 1.5.dp.toPx())
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(topLeft.x, topLeft.y + tabH * 0.5f),
        size = Size(size.width, size.height - tabH * 0.5f),
        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        style = Stroke(width = 1.8.dp.toPx())
    )
}
