package app.borrowedlight.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

private fun prefersReducedMotion(): Boolean =
    js("!!(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches)")

@Composable
actual fun systemReducedMotion(): Boolean = remember { runCatching { prefersReducedMotion() }.getOrDefault(false) }
