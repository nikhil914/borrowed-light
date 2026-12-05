package app.borrowedlight.ui

import androidx.compose.runtime.Composable

/** Desktop has no portable reduce-motion setting; the in-game switch covers it. */
@Composable
actual fun systemReducedMotion(): Boolean = false
