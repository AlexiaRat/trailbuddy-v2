package ro.pub.cs.systems.eim.trailbuddy.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ro.pub.cs.systems.eim.trailbuddy.AppContainer
import ro.pub.cs.systems.eim.trailbuddy.data.remote.SessionState
import ro.pub.cs.systems.eim.trailbuddy.data.remote.UserSession
import ro.pub.cs.systems.eim.trailbuddy.ui.auth.AuthScreen
import ro.pub.cs.systems.eim.trailbuddy.ui.history.HistoryScreen
import ro.pub.cs.systems.eim.trailbuddy.ui.navigation.HistoryRoute
import ro.pub.cs.systems.eim.trailbuddy.ui.onboarding.OnboardingScreen
import ro.pub.cs.systems.eim.trailbuddy.ui.navigation.ProfileRoute
import ro.pub.cs.systems.eim.trailbuddy.ui.navigation.RecordRoute
import ro.pub.cs.systems.eim.trailbuddy.ui.local.LocalGroupScreen
import ro.pub.cs.systems.eim.trailbuddy.ui.navigation.LocalGroupRoute
import ro.pub.cs.systems.eim.trailbuddy.ui.navigation.WatchLinkRoute
import ro.pub.cs.systems.eim.trailbuddy.ui.watch.WatchScreen
import ro.pub.cs.systems.eim.trailbuddy.ui.profile.ProfileScreen
import ro.pub.cs.systems.eim.trailbuddy.ui.record.RecordScreen
import ro.pub.cs.systems.eim.trailbuddy.ui.components.pressScale
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbElevation
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbIcons
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSize
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbSpacing
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TbTheme

private enum class OnboardingGate { Loading, Show, Done }

@Composable
fun TrailBuddyRoot(
    container: AppContainer,
    onOpenHike: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val onboardingDone: Boolean? by container.settingsRepository.onboardingDone
        .collectAsStateWithLifecycle(initialValue = null)

    val gate = when {
        onboardingDone == null -> OnboardingGate.Loading
        onboardingDone == true -> OnboardingGate.Done
        else -> OnboardingGate.Show
    }
    AnimatedContent(
        targetState = gate,
        transitionSpec = { fadeIn(tween(TbMotion.LONG)) togetherWith fadeOut(tween(TbMotion.MEDIUM)) },
        label = "onboarding",
    ) { state ->
        when (state) {
            OnboardingGate.Loading -> Splash()
            OnboardingGate.Show -> OnboardingScreen()
            OnboardingGate.Done -> SessionRoot(
                container = container,
                onOpenHike = onOpenHike,
                onOpenSettings = onOpenSettings,
            )
        }
    }
}

@Composable
private fun SessionRoot(
    container: AppContainer,
    onOpenHike: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val session by container.authRepository.state.collectAsStateWithLifecycle()

    AnimatedContent(
        targetState = session,
        transitionSpec = { fadeIn(tween(TbMotion.MEDIUM)) togetherWith fadeOut(tween(TbMotion.MEDIUM)) },
        label = "session",
        contentKey = { state ->
            when (state) {
                SessionState.Loading -> "loading"
                SessionState.SignedOut -> "signedOut"
                is SessionState.SignedIn -> "signedIn:" + state.user.uid
            }
        },
    ) { state ->
        when (state) {
            SessionState.Loading -> Splash()
            SessionState.SignedOut -> AuthScreen()
            is SessionState.SignedIn -> MainScaffold(
                user = state.user,
                onOpenHike = onOpenHike,
                onOpenSettings = onOpenSettings,
            )
        }
    }
}

@Composable
private fun Splash() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(TbIcons.Mountain, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(72.dp))
            CircularProgressIndicator()
        }
    }
}

private data class TopLevelTab(val route: Any, val label: String, val icon: ImageVector)

private fun NavDestination?.isTab(tab: TopLevelTab): Boolean =
    this?.hierarchy?.any { it.hasRoute(tab.route::class) } == true

private fun NavDestination.isTopLevel(): Boolean =
    hasRoute(RecordRoute::class) || hasRoute(HistoryRoute::class) || hasRoute(ProfileRoute::class)

private fun fadeThroughIn(): EnterTransition =
    fadeIn(tween(TbMotion.FADE_THROUGH_IN, delayMillis = TbMotion.FADE_THROUGH_OUT, easing = TbMotion.Standard)) +
        scaleIn(
            tween(TbMotion.FADE_THROUGH_IN, delayMillis = TbMotion.FADE_THROUGH_OUT, easing = TbMotion.Standard),
            initialScale = TbMotion.FADE_THROUGH_SCALE,
        )

private fun fadeThroughOut(): ExitTransition =
    fadeOut(tween(TbMotion.FADE_THROUGH_OUT, easing = TbMotion.Exit))

private fun sharedAxisIn(forward: Boolean): EnterTransition =
    slideInHorizontally(tween(TbMotion.SHARED_AXIS, easing = TbMotion.Standard)) { width ->
        val offset = (width * TbMotion.SHARED_AXIS_OFFSET_FRACTION).toInt()
        if (forward) offset else -offset
    } + fadeIn(tween(TbMotion.FADE_THROUGH_IN, delayMillis = TbMotion.FADE_THROUGH_OUT, easing = TbMotion.Standard))

private fun sharedAxisOut(forward: Boolean): ExitTransition =
    slideOutHorizontally(tween(TbMotion.SHARED_AXIS, easing = TbMotion.Standard)) { width ->
        val offset = (width * TbMotion.SHARED_AXIS_OFFSET_FRACTION).toInt()
        if (forward) -offset else offset
    } + fadeOut(tween(TbMotion.FADE_THROUGH_OUT, easing = TbMotion.Exit))

@Composable
private fun MainScaffold(
    user: UserSession,
    onOpenHike: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val navController = rememberNavController()
    val tabs = remember {
        listOf(
            TopLevelTab(RecordRoute, "Traseu", TbIcons.Mountain),
            TopLevelTab(HistoryRoute, "Istoric", TbIcons.History),
            TopLevelTab(ProfileRoute, "Profil", Icons.Filled.Person),
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val showBottomBar = tabs.any { destination.isTab(it) }

    Scaffold(
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically(tween(TbMotion.LONG, easing = TbMotion.Enter)) { it } +
                    fadeIn(tween(TbMotion.MEDIUM)),
                exit = slideOutVertically(tween(TbMotion.MEDIUM, easing = TbMotion.Exit)) { it } +
                    fadeOut(tween(TbMotion.SHORT)),
            ) {
                FloatingTabBar(
                    tabs = tabs,
                    isSelected = { tab -> destination.isTab(tab) },
                    onSelect = { tab ->
                        navController.navigate(tab.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = RecordRoute,

            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),

            enterTransition = {
                if (initialState.destination.isTopLevel() && targetState.destination.isTopLevel()) {
                    fadeThroughIn()
                } else {
                    sharedAxisIn(forward = true)
                }
            },
            exitTransition = {
                if (initialState.destination.isTopLevel() && targetState.destination.isTopLevel()) {
                    fadeThroughOut()
                } else {
                    sharedAxisOut(forward = true)
                }
            },
            popEnterTransition = {
                if (initialState.destination.isTopLevel() && targetState.destination.isTopLevel()) {
                    fadeThroughIn()
                } else {
                    sharedAxisIn(forward = false)
                }
            },
            popExitTransition = {
                if (initialState.destination.isTopLevel() && targetState.destination.isTopLevel()) {
                    fadeThroughOut()
                } else {
                    sharedAxisOut(forward = false)
                }
            },
        ) {
            composable<RecordRoute> {
                RecordScreen(
                    onOpenHike = onOpenHike,

                    onOpenWatch = { navController.navigate(WatchLinkRoute) { launchSingleTop = true } },
                )
            }
            composable<HistoryRoute> { HistoryScreen(onOpenHike = onOpenHike) }
            composable<ProfileRoute> {
                ProfileScreen(
                    user = user,
                    onOpenSettings = onOpenSettings,
                    onOpenWatch = { navController.navigate(WatchLinkRoute) { launchSingleTop = true } },
                    onOpenLocalGroup = { navController.navigate(LocalGroupRoute) { launchSingleTop = true } },
                )
            }
            composable<LocalGroupRoute> {
                LocalGroupScreen(onBack = { navController.popBackStack<LocalGroupRoute>(inclusive = true) })
            }
            composable<WatchLinkRoute> {
                WatchScreen(onBack = { navController.popBackStack<WatchLinkRoute>(inclusive = true) })
            }
        }
    }
}

@Composable
private fun FloatingTabBar(
    tabs: List<TopLevelTab>,
    isSelected: (TopLevelTab) -> Boolean,
    onSelect: (TopLevelTab) -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = TbSpacing.screen, vertical = TbSpacing.sm),
    ) {
        Surface(
            shape = CircleShape,
            color = TbTheme.status.card,
            shadowElevation = TbElevation.floating,
            border = BorderStroke(1.dp, TbTheme.status.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                Modifier
                    .height(TbSize.tabBarHeight)
                    .padding(horizontal = TbSpacing.sm)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                tabs.forEach { tab ->
                    FloatingTabItem(tab = tab, selected = isSelected(tab), onClick = { onSelect(tab) })
                }
            }
        }
    }
}

@Composable
private fun FloatingTabItem(tab: TopLevelTab, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val colorSpec = tween<Color>(TbMotion.MEDIUM, easing = TbMotion.Standard)
    val container by animateColorAsState(if (selected) cs.primaryContainer else Color.Transparent, colorSpec, label = "tabContainer")
    val content by animateColorAsState(if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant, colorSpec, label = "tabContent")
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .height(TbSize.tabItemHeight)
            .pressScale(interaction, pressedScale = 0.92f)
            .clip(CircleShape)
            .drawBehind { drawRect(container) }
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = ripple(),
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp)
            .animateContentSize(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TabIcon(tab.icon, selected, tint = content, contentDescription = if (selected) null else tab.label)
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(tween(TbMotion.MEDIUM, delayMillis = TbMotion.SHORT / 2)) +
                expandHorizontally(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)),
            exit = fadeOut(tween(TbMotion.SHORT)) + shrinkHorizontally(tween(TbMotion.MEDIUM, easing = TbMotion.Exit)),
        ) {
            Text(
                tab.label,
                style = MaterialTheme.typography.labelLarge,
                color = content,
                maxLines = 1,
                modifier = Modifier.padding(start = TbSpacing.sm),
            )
        }
    }
}

@Composable
private fun TabIcon(
    icon: ImageVector,
    selected: Boolean,
    tint: Color = LocalContentColor.current,
    contentDescription: String? = null,
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.1f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "tabIcon",
    )
    Icon(
        icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
    )
}
