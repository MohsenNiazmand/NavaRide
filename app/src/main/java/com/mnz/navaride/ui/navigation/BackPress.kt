package com.mnz.navaride.ui.navigation

const val EXIT_CONFIRM_WINDOW_MS = 2000L

/** True when a second back press arrives inside the confirmation window. */
fun shouldExit(lastBackPressMs: Long, nowMs: Long, windowMs: Long = EXIT_CONFIRM_WINDOW_MS): Boolean =
    lastBackPressMs > 0L && nowMs - lastBackPressMs < windowMs
