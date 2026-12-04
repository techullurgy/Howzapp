package com.techullurgy.howzapp.root.navigation.scenes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.animateBounds
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalFlexBoxApi
import androidx.compose.foundation.layout.FlexAlignItems
import androidx.compose.foundation.layout.FlexBox
import androidx.compose.foundation.layout.FlexDirection
import androidx.compose.foundation.layout.FlexJustifyContent
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.navigation3.scene.Scene
import com.techullurgy.howzapp.core.navigation.AppNavKey
import com.techullurgy.howzapp.core.navigation.LocalAppNavigator
import com.techullurgy.howzapp.core.presentation.adaptive.AdaptiveBox
import com.techullurgy.howzapp.core.presentation.animation.bouncyClickable
import com.techullurgy.howzapp.core.presentation.components.AppIcon
import com.techullurgy.howzapp.core.presentation.components.AppPreview
import com.techullurgy.howzapp.core.presentation.components.AppText
import com.techullurgy.howzapp.core.presentation.effects.brandGradient
import com.techullurgy.howzapp.core.presentation.effects.glass
import com.techullurgy.howzapp.core.presentation.theme.AppThemeProvider
import com.techullurgy.howzapp.core.presentation.theme.icons.call
import com.techullurgy.howzapp.core.presentation.theme.icons.send
import com.techullurgy.howzapp.core.presentation.theme.icons.settings
import com.techullurgy.howzapp.root.navigation.core.LocalNavigationState

/**
 * Draws the tab bar over a top-level scene. Phones get a floating glass pill at the bottom; wide windows (tablets,
 * desktop) get a floating rail at the start edge and the scene moves over to make room.
 */
internal class HowzappBottomNavigationScene<T: AppNavKey>(
    private val tabs: List<BottomTab>,
    scene: Scene<T>
): Scene<T> by scene {
    override val content: @Composable (() -> Unit) = {
        val navigator = LocalAppNavigator.current
        val currentTopLevelRoute = LocalNavigationState.current.topLevelRoute

        val selectedTabIndex = tabs.indexOfFirst { it.route == currentTopLevelRoute }

        AdaptiveBox(modifier = Modifier.fillMaxSize()) { width ->
            val rail = width.atLeastMedium
            Box(Modifier.fillMaxSize().padding(start = if (rail) RailWidth else 0.dp)) {
                scene.content()
            }
            HowzappTabBar(
                tabs = tabs,
                selectedTabIndex = selectedTabIndex,
                vertical = rail,
                onTabClick = { navigator.navigate(it.route) },
                modifier = if (rail) {
                    Modifier.align(Alignment.CenterStart).statusBarsPadding().padding(start = 12.dp)
                } else {
                    Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp, start = 24.dp, end = 24.dp)
                }
            )
        }
    }
}

private val RailWidth = 104.dp

/** A top-level destination of the tab bar; [icon] defaults to one picked from the [label]. */
data class BottomTab(
    val label: String,
    val route: AppNavKey,
    val icon: ImageVector? = null,
)

private fun BottomTab.resolvedIcon(): ImageVector = icon ?: when {
    label.contains("call", ignoreCase = true) -> call
    label.contains("chat", ignoreCase = true) -> send
    else -> settings
}

/**
 * The tabs in a glass [FlexBox] that lays them out in a row (bottom bar) or a column (rail). A gradient blob marks
 * the selected tab: it is one movable piece of content inside a [LookaheadScope], so when the selection changes it
 * keeps its node and [animateBounds] glides it from the old tab to the new one while the labels expand and collapse.
 */
@OptIn(ExperimentalFlexBoxApi::class, ExperimentalSharedTransitionApi::class)
@Composable
internal fun HowzappTabBar(
    tabs: List<BottomTab>,
    selectedTabIndex: Int,
    vertical: Boolean,
    modifier: Modifier = Modifier,
    onTabClick: (BottomTab) -> Unit
) {
    val colors = AppThemeProvider.colors
    val motion = AppThemeProvider.motion
    val brand = brandGradient()
    LookaheadScope {
        val indicator = remember {
            movableContentOf { indicatorModifier: Modifier ->
                Box(indicatorModifier)
            }
        }
        FlexBox(
            config = {
                direction(if (vertical) FlexDirection.Column else FlexDirection.Row)
                justifyContent(FlexJustifyContent.SpaceBetween)
                alignItems(FlexAlignItems.Center)
                gap(6.dp)
            },
            modifier = modifier
                .glass(shape = AppThemeProvider.shapes.card, fill = colors.topBarBackgroundColor)
                .padding(8.dp)
                .testTag("tab_bar"),
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == selectedTabIndex
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .animateBounds(this@LookaheadScope, boundsTransform = { _, _ -> motion.spatial() })
                        .semantics { this.selected = selected }
                        .bouncyClickable(role = Role.Tab, onClickLabel = tab.label) { onTabClick(tab) },
                ) {
                    if (selected) {
                        indicator(
                            Modifier
                                .matchParentSize()
                                .animateBounds(this@LookaheadScope, boundsTransform = { _, _ -> motion.spatial() })
                                .background(brand, AppThemeProvider.shapes.chip)
                        )
                    }
                    TabContent(tab, selected, vertical)
                }
            }
        }
    }
}

@Composable
private fun TabContent(tab: BottomTab, selected: Boolean, vertical: Boolean) {
    val colors = AppThemeProvider.colors
    val motion = AppThemeProvider.motion
    val tint = if (selected) colors.onPrimaryColor else colors.contentColor
    val label = @Composable {
        AppText(tab.label, style = AppThemeProvider.typography.label.copy(color = tint), maxLines = 1)
    }
    if (vertical) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            AppIcon(tab.resolvedIcon(), contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            AnimatedVisibility(
                visible = selected,
                enter = fadeIn(motion.effects()) + expandVertically(motion.spatial()),
                exit = fadeOut(motion.effects()) + shrinkVertically(motion.spatial()),
            ) { label() }
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            AppIcon(tab.resolvedIcon(), contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            AnimatedVisibility(
                visible = selected,
                enter = fadeIn(motion.effects()) + expandHorizontally(motion.spatial()),
                exit = fadeOut(motion.effects()) + shrinkHorizontally(motion.spatial()),
            ) { label() }
        }
    }
}

private class TabBarPreviewProvider : PreviewParameterProvider<Triple<Int, Boolean, Boolean>> {
    // (selected tab, vertical, dark)
    override val values = sequenceOf(
        Triple(0, false, false),
        Triple(1, false, false),
        Triple(0, true, false),
        Triple(1, false, true),
    )
}

@Preview
@Composable
private fun HowzappTabBarPreview(@PreviewParameter(TabBarPreviewProvider::class) state: Triple<Int, Boolean, Boolean>) {
    AppPreview(isDarkTheme = state.third) {
        HowzappTabBar(
            tabs = listOf(BottomTab("Chats", PreviewKey), BottomTab("Calls", PreviewKey)),
            selectedTabIndex = state.first,
            vertical = state.second,
            onTabClick = {},
        )
    }
}

private data object PreviewKey : AppNavKey
