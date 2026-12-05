package app.borrowedlight.ui

import androidx.compose.runtime.Composable

/** The device's own "reduce motion" / "remove animations" setting, where the platform has one. */
@Composable
expect fun systemReducedMotion(): Boolean
