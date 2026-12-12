package com.techullurgy.howzapp.feature.chats.presentation.impl.conversationlist.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.effects.glass
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider

/**
 * A placeholder conversation card shown while the list loads: grey blocks with a light band sweeping across (an
 * infinite transition that only redraws).
 */
@Composable
internal fun ConversationCardSkeleton(modifier: Modifier = Modifier) {
    val motion = AppThemeProvider.motion
    val sweep: State<Float> = if (motion.enabled && !LocalInspectionMode.current) {
        rememberInfiniteTransition(label = "skeleton").animateFloat(
            initialValue = -1f,
            targetValue = 2f,
            animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
            label = "skeletonSweep",
        )
    } else {
        remember { mutableFloatStateOf(0.5f) }
    }
    val block = AppThemeProvider.colors.contentColor.copy(alpha = 0.10f)
    val blockShape = RoundedCornerShape(8.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .glass()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val x = sweep.value * size.width
                drawRect(
                    brush = Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent),
                        start = Offset(x - size.width / 3, 0f),
                        end = Offset(x + size.width / 3, size.height),
                    ),
                    blendMode = BlendMode.SrcAtop,
                )
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Box(Modifier.size(52.dp).background(block, AppThemeProvider.shapes.avatar))
        Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.fillMaxWidth(0.45f).height(14.dp).background(block, blockShape))
            Box(Modifier.fillMaxWidth(0.8f).height(12.dp).background(block, blockShape))
        }
    }
}

@Preview
@Composable
private fun ConversationCardSkeletonPreview() {
    AppPreview { ConversationCardSkeleton(Modifier.padding(4.dp)) }
}
