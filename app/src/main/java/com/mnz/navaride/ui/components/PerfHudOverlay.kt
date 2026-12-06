package com.mnz.navaride.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mnz.navaride.core.perf.PerfMonitor
import java.util.Locale

/**
 * Zero-animation diagnostic HUD for measuring real-world frame pacing and memory on head units
 * without ADB. Only composed when [PerfMonitor.enabled] is true.
 */
@Composable
fun PerfHudOverlay(modifier: Modifier = Modifier) {
    val enabled by PerfMonitor.enabled.collectAsState()
    if (!enabled) return
    val snap by PerfMonitor.snapshot.collectAsState()
    val text = String.format(
        Locale.US,
        "%s | %dfps | jank %d%% | p95 %.0fms | max %.0fms | %dMB | start %dms",
        snap.profileLabel.ifBlank { "PERF" },
        snap.fps,
        snap.jankyPercent,
        snap.p95Ms,
        snap.maxMs,
        snap.pssMb,
        snap.startupMs
    )
    Text(
        text = text,
        color = Color(0xFF00FF88),
        fontFamily = FontFamily.Monospace,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}
