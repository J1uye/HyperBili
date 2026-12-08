package com.j1uye.hyperbili.ui.transition

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp

/**
 * SharedView Kit inspired motion tokens & shared-element key registry.
 *
 * Uses critically-tuned spring curves so feed cards expand into the full player
 * and shrink back to their exact scroll slot without overshoot or frame jumps.
 */
object SharedViewMotion {
    val CardCornerRadius = 16.dp
    val DismissCornerRadius = 24.dp
    val DragDismissThreshold = 140.dp
    const val BackgroundMinScale = 0.94f

    @OptIn(ExperimentalSharedTransitionApi::class)
    val boundsTransform: BoundsTransform = BoundsTransform { _, _ ->
        spring(
            dampingRatio = 0.86f,
            stiffness = 420f,
            visibilityThreshold = Rect.VisibilityThreshold
        )
    }

    val exitSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun containerKey(bvid: String): String = "sv-container-$bvid"

    fun coverKey(bvid: String): String = "sv-cover-$bvid"
}
