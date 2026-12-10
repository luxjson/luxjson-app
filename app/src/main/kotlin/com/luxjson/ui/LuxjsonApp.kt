package com.luxjson.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigationevent.NavigationEvent
import com.luxjson.data.AppSettings
import com.luxjson.R
import com.luxjson.ui.theme.LuxFont
import com.luxjson.viewmodel.AppViewModel
import kotlin.math.abs

private data class AppTab(
    val route: String,
    val icon: Int,
    val labelKey: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LuxjsonApp(viewModel: AppViewModel, settings: AppSettings, uiState: com.luxjson.data.AppUiState) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route.orEmpty()
    val mainRoutes = setOf("home", "projects", "community", "blog", "settings")
    val showNavigation = currentRoute in mainRoutes
    val tabs = listOf(
        AppTab("home", R.drawable.ic_ms_home, "home"),
        AppTab("projects", R.drawable.ic_ms_code, "projects"),
        AppTab("community", R.drawable.ic_ms_groups, "community"),
        AppTab("blog", R.drawable.ic_ms_article, "blog"),
        AppTab("settings", R.drawable.ic_ms_settings, "settings")
    )
    val tabNavigationDirection = remember { mutableIntStateOf(1) }
    val navigateToTab: (String) -> Unit = { route ->
        if (route != currentRoute) {
            val currentTabIndex = tabs.indexOfFirst { it.route == currentRoute }
            val targetTabIndex = tabs.indexOfFirst { it.route == route }
            tabNavigationDirection.intValue = if (targetTabIndex > currentTabIndex) 1 else -1
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    val density = LocalDensity.current
    val edgeExclusionPx = with(density) { 32.dp.toPx() }
    val swipeThresholdPx = with(density) { 72.dp.toPx() }

    LaunchedEffect(uiState.session, currentRoute) {
        if (uiState.session?.role != "admin" && currentRoute.startsWith("admin")) {
            navController.navigate("login") {
                popUpTo("home") { inclusive = false }
                launchSingleTop = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val expandedWindow = maxWidth >= 600.dp
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showNavigation && !expandedWindow && !WindowInsets.isImeVisible) {
                    if (settings.navigationStyle == "floating") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                modifier = Modifier
                                    .widthIn(max = 360.dp)
                                    .fillMaxWidth()
                                    .height(68.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shadowElevation = 8.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    tabs.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .selectable(selected = selected, role = Role.Tab, onClick = { navigateToTab(tab.route) }),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            MaterialSymbol(tab.icon,
                                                contentDescription = Texts.get(settings.language, tab.labelKey),
                                                tint = if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(1.dp)
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().height(72.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    tabs.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        Column(
                                            modifier = Modifier.weight(1f).fillMaxHeight()
                                                .clip(CircleShape)
                                                .selectable(
                                                    selected = selected,
                                                    role = Role.Tab,
                                                    onClick = { navigateToTab(tab.route) }
                                                ),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                                        ) {
                                            MaterialSymbol(tab.icon,
                                                contentDescription = Texts.get(settings.language, tab.labelKey),
                                                tint = if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Text(
                                                Texts.get(settings.language, tab.labelKey),
                                                fontFamily = LuxFont,
                                                fontSize = 10.sp,
                                                lineHeight = 12.sp,
                                                maxLines = 1,
                                                color = if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { insets ->
            Row(modifier = Modifier.fillMaxSize().padding(insets)) {
                if (showNavigation && expandedWindow) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        tabs.forEach { tab ->
                            NavigationRailItem(
                                selected = currentRoute == tab.route,
                                onClick = { navigateToTab(tab.route) },
                                icon = { MaterialSymbol(tab.icon, contentDescription = Texts.get(settings.language, tab.labelKey)) },
                                label = { Text(Texts.get(settings.language, tab.labelKey), fontFamily = LuxFont) },
                                alwaysShowLabel = true
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = "home",
                        modifier = Modifier
                            .widthIn(max = if (expandedWindow) 1280.dp else 840.dp)
                            .fillMaxSize()
                            .pointerInput(currentRoute, showNavigation, expandedWindow) {
                                if (showNavigation) {
                                    var dragDistance = 0f
                                    var gestureAllowed = false
                                    detectHorizontalDragGestures(
                                        onDragStart = { offset ->
                                            dragDistance = 0f
                                            gestureAllowed = offset.x > edgeExclusionPx &&
                                                offset.x < size.width - edgeExclusionPx
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            if (gestureAllowed) {
                                                dragDistance += dragAmount
                                                change.consume()
                                            }
                                        },
                                        onDragEnd = {
                                            if (gestureAllowed && abs(dragDistance) >= swipeThresholdPx) {
                                                val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }
                                                val nextIndex = selectedIndex + if (dragDistance < 0f) 1 else -1
                                                tabs.getOrNull(nextIndex)?.let { navigateToTab(it.route) }
                                            }
                                            gestureAllowed = false
                                        },
                                        onDragCancel = {
                                            gestureAllowed = false
                                            dragDistance = 0f
                                        }
                                    )
                                }
                            },
                        enterTransition = {
                            val isPrimaryTabTransition =
                                initialState.destination.route in mainRoutes &&
                                    targetState.destination.route in mainRoutes
                            if (settings.animations) {
                                fadeIn(animationSpec = tween(220)) +
                                    slideInHorizontally(animationSpec = tween(260)) { fullWidth ->
                                        val direction = if (isPrimaryTabTransition) tabNavigationDirection.intValue else 1
                                        if (direction > 0) fullWidth / 3 else -fullWidth / 3
                                    }
                            } else EnterTransition.None
                        },
                        exitTransition = {
                            val isPrimaryTabTransition =
                                initialState.destination.route in mainRoutes &&
                                    targetState.destination.route in mainRoutes
                            if (settings.animations) {
                                fadeOut(animationSpec = tween(150)) +
                                    slideOutHorizontally(animationSpec = tween(210)) { fullWidth ->
                                        val direction = if (isPrimaryTabTransition) tabNavigationDirection.intValue else 1
                                        if (direction > 0) -fullWidth / 10 else fullWidth / 10
                                    }
                            } else ExitTransition.None
                        },
                        popEnterTransition = {
                            if (settings.animations) {
                                fadeIn(animationSpec = tween(220)) +
                                    slideInHorizontally(animationSpec = tween(220)) { -it / 3 } +
                                    scaleIn(
                                        initialScale = 0.98f,
                                        animationSpec = tween(220)
                                    )
                            } else EnterTransition.None
                        },
                        popExitTransition = {
                            if (settings.animations) {
                                slideOutHorizontally(animationSpec = tween(220)) { it / 3 } +
                                    scaleOut(
                                        targetScale = 0.98f,
                                        animationSpec = tween(220)
                                    )
                            } else ExitTransition.None
                        },
                        predictivePopEnterTransition = { swipeEdge ->
                            if (settings.animations) {
                                val startsAtRight = swipeEdge == NavigationEvent.EDGE_RIGHT
                                fadeIn(animationSpec = tween(220)) +
                                    slideInHorizontally(animationSpec = tween(220)) { fullWidth ->
                                        if (startsAtRight) fullWidth / 3 else -fullWidth / 3
                                    } +
                                    scaleIn(
                                        initialScale = 0.98f,
                                        animationSpec = tween(220)
                                    )
                            } else EnterTransition.None
                        },
                        predictivePopExitTransition = { swipeEdge ->
                            if (settings.animations) {
                                val exitsToRight = swipeEdge != NavigationEvent.EDGE_RIGHT
                                fadeOut(animationSpec = tween(220)) +
                                    slideOutHorizontally(animationSpec = tween(220)) { fullWidth ->
                                        if (exitsToRight) fullWidth / 3 else -fullWidth / 3
                                    } +
                                    scaleOut(
                                        targetScale = 0.98f,
                                        animationSpec = tween(220)
                                    )
                            } else ExitTransition.None
                        }
                    ) {
                        composable("home") { HomeScreen(viewModel, settings, uiState, navController) }
                        composable("projects") { ProjectsScreen(viewModel, settings, uiState, navController) }
                        composable("community") { CommunityScreen(viewModel, settings, uiState, navController) }
                        composable("blog") { BlogScreen(viewModel, settings, uiState, navController) }
                        composable("settings") { SettingsScreen(viewModel, settings, uiState, navController) }
                        composable("settings/{section}") { entry ->
                            val section = entry.arguments?.getString("section").orEmpty()
                            val sections = setOf("appearance", "language", "updates", "account", "support", "links") +
                                if (com.luxjson.BuildConfig.DEBUG) setOf("debug") else emptySet()
                            if (section in sections) {
                                SettingsDetailScreen(viewModel, settings, uiState, section, navController)
                            } else {
                                NotFoundScreen(viewModel, settings, navController)
                            }
                        }
                        composable("blog/{slug}") { entry ->
                            BlogDetailScreen(viewModel, settings, entry.arguments?.getString("slug").orEmpty(), navController)
                        }
                        composable("login") { LoginScreen(viewModel, settings, uiState, navController) }
                        composable("register") { RegisterScreen(viewModel, settings, navController) }
                        composable("admin") { AdminScreen(viewModel, settings, uiState, navController) }
                        composable("admin/posts") { AdminPostsScreen(viewModel, settings, uiState, navController) }
                        composable("admin/reports") { AdminReportsScreen(viewModel, settings, uiState, navController) }
                        composable("admin/post/{postId}") { entry ->
                            AdminPostFormScreen(viewModel, settings, uiState, entry.arguments?.getString("postId") ?: "new", navController)
                        }
                        composable("admin/posts/new") {
                            AdminPostFormScreen(viewModel, settings, uiState, "new", navController)
                        }
                        composable("admin/posts/edit/{postId}") { entry ->
                            AdminPostFormScreen(viewModel, settings, uiState, entry.arguments?.getString("postId") ?: "new", navController)
                        }
                        composable("not-found") { NotFoundScreen(viewModel, settings, navController) }
                    }
                }
            }
        }
    }
}
