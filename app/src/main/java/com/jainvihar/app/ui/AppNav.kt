package com.jainvihar.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.TempleHindu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.jainvihar.app.ui.components.UpdatePrompt
import com.jainvihar.app.update.UpdateManager
import com.jainvihar.app.ui.screens.AddTirthScreen
import com.jainvihar.app.ui.screens.SosScreen
import com.jainvihar.app.ui.screens.DhamListScreen
import com.jainvihar.app.ui.screens.DhamDetailScreen
import com.jainvihar.app.ui.screens.AddDhamScreen
import com.jainvihar.app.ui.screens.AdminScreen
import com.jainvihar.app.ui.screens.MapScreen
import com.jainvihar.app.ui.screens.MonkDetailScreen
import com.jainvihar.app.ui.screens.MonksScreen
import com.jainvihar.app.ui.screens.MenuPageScreen
import com.jainvihar.app.ui.screens.MenuScreen
import com.jainvihar.app.ui.screens.ReportScreen
import com.jainvihar.app.ui.screens.SevaCreateScreen
import com.jainvihar.app.ui.screens.SevaDetailScreen
import com.jainvihar.app.ui.screens.SevaListScreen
import com.jainvihar.app.ui.screens.SplashScreen
import com.jainvihar.app.ui.screens.YatraScreen
import com.jainvihar.app.ui.screens.SuggestUpdateScreen
import com.jainvihar.app.ui.screens.TirthDetailScreen
import com.jainvihar.app.ui.screens.TirthListScreen

object Routes {
    const val MAP = "map"
    const val MONKS = "monks"
    const val TIRTHS = "tirths"
    const val ADD_TIRTH = "addtirth"
    const val DHAMS = "dhams"
    const val ADD_DHAM = "adddham"
    const val MENU = "menu"
    const val PROFILE = "menu/profile"
    const val ADMIN = "admin"
    const val SEVA = "seva"
    const val YATRA = "yatra"
    const val SOS = "sos"
    fun sevaNew(monkId: String? = null) = if (monkId == null) "sevanew" else "sevanew?monkId=$monkId"
    fun sevaDetail(id: String) = "sevadetail/$id"
    fun monk(id: String) = "monk/$id"
    fun tirth(id: String) = "tirth/$id"
    fun report(monkId: String? = null) = if (monkId == null) "report" else "report?monkId=$monkId"
    fun suggest(tirthId: String) = "suggest/$tirthId"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.MAP, "Map", Icons.Filled.Map),
    Tab(Routes.MONKS, "Sangh", Icons.AutoMirrored.Filled.DirectionsWalk),
    Tab(Routes.SEVA, "Seva", Icons.Filled.VolunteerActivism),
    Tab(Routes.TIRTHS, "Tirth", Icons.Filled.TempleHindu),
    Tab(Routes.MENU, "Menu", Icons.Filled.Menu),
)

@Composable
fun AppNav() {
    var showSplash by rememberSaveable { mutableStateOf(true) }
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        UpdateManager.check(context, silent = true)
        delay(2200)
        showSplash = false
    }
    Box(Modifier.fillMaxSize()) {
        MainShell()
        UpdatePrompt()
        if (!showSplash) com.jainvihar.app.ui.components.BatteryPrompt()
        AnimatedVisibility(visible = showSplash, enter = EnterTransition.None, exit = fadeOut(tween(600))) {
            SplashScreen(onDismiss = { showSplash = false })
        }
    }
}

@Composable
private fun MainShell() {
    val nav = rememberNavController()
    val sosOpen by com.jainvihar.app.sos.SosNav.open.collectAsState()
    LaunchedEffect(sosOpen) {
        if (sosOpen) {
            nav.navigate(Routes.SOS)
            com.jainvihar.app.sos.SosNav.open.value = false
        }
    }
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBar = tabs.any { it.route == route }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = { nav.goToTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tr(tab.label)) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.MAP,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(Routes.MAP) {
                MapScreen(
                    onOpenMonk = { nav.navigate(Routes.monk(it)) },
                    onOpenTirth = { nav.navigate(Routes.tirth(it)) },
                    onReport = { nav.navigate(Routes.report()) },
                    onOpenDham = { nav.navigate("dham/$it") },
                    onSos = { nav.navigate(Routes.SOS) },
                )
            }
            composable(Routes.SOS) { SosScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.MONKS) {
                MonksScreen(
                    onOpenMonk = { nav.navigate(Routes.monk(it)) },
                    onReport = { nav.navigate(Routes.report()) },
                )
            }
            composable(Routes.TIRTHS) {
                TirthListScreen(
                    onOpenTirth = { nav.navigate(Routes.tirth(it)) },
                    onPlanYatra = { nav.navigate(Routes.YATRA) },
                    onAddTirth = { nav.navigate(Routes.ADD_TIRTH) },
                    onOpenDham = { nav.navigate("dham/$it") },
                    onAddDham = { nav.navigate(Routes.ADD_DHAM) },
                )
            }
            composable(Routes.SEVA) {
                SevaListScreen(
                    onOpen = { nav.navigate(Routes.sevaDetail(it)) },
                    onCreate = { nav.navigate(Routes.sevaNew()) },
                )
            }
            composable(
                "sevanew?monkId={monkId}",
                arguments = listOf(navArgument("monkId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }),
            ) { entry ->
                SevaCreateScreen(
                    preMonkId = entry.arguments?.getString("monkId"),
                    onBack = { nav.popBackStack() },
                )
            }
            composable(
                "sevadetail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                SevaDetailScreen(
                    sevaId = entry.arguments?.getString("id").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onOpenMonk = { nav.navigate(Routes.monk(it)) },
                )
            }
            composable(Routes.YATRA) {
                YatraScreen(
                    onBack = { nav.popBackStack() },
                    onOpenTirth = { nav.navigate(Routes.tirth(it)) },
                )
            }
            composable(Routes.MENU) {
                MenuScreen(
                    onSos = { nav.navigate(Routes.SOS) },
                    onProfile = { nav.navigate("menu/profile") },
                    onPlanTrip = { nav.navigate(Routes.YATRA) },
                    onAddTirth = { nav.navigate(Routes.ADD_TIRTH) },
                    onDhams = { nav.navigate(Routes.DHAMS) },
                    onAddDham = { nav.navigate(Routes.ADD_DHAM) },
                    onPage = { nav.navigate("menu/$it") },
                )
            }
            composable(
                "menu/{kind}",
                arguments = listOf(navArgument("kind") { type = NavType.StringType }),
            ) { entry ->
                MenuPageScreen(
                    kind = entry.arguments?.getString("kind").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onOpenAdmin = { nav.navigate(Routes.ADMIN) },
                )
            }
            composable(Routes.ADMIN) {
                AdminScreen(onBack = { nav.popBackStack() })
            }
            composable(
                "monk/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                MonkDetailScreen(
                    monkId = entry.arguments?.getString("id").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onReport = { nav.navigate(Routes.report(it)) },
                    onRequestSeva = { nav.navigate(Routes.sevaNew(it)) },
                    onOpenSeva = { nav.navigate(Routes.sevaDetail(it)) },
                    onOpenDham = { nav.navigate("dham/$it") },
                )
            }
            composable(
                "tirth/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                TirthDetailScreen(
                    tirthId = id,
                    onBack = { nav.popBackStack() },
                    onSuggest = { nav.navigate(Routes.suggest(id)) },
                    onOpenTirth = { nav.navigate(Routes.tirth(it)) },
                )
            }
            composable(
                "report?monkId={monkId}",
                arguments = listOf(navArgument("monkId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }),
            ) { entry ->
                ReportScreen(
                    preselectedMonkId = entry.arguments?.getString("monkId"),
                    onBack = { nav.popBackStack() },
                    onSubmitted = { nav.popBackStack() },
                )
            }
            composable(Routes.DHAMS) {
                DhamListScreen(
                    onBack = { nav.popBackStack() },
                    onOpen = { nav.navigate("dham/$it") },
                    onAdd = { nav.navigate(Routes.ADD_DHAM) },
                )
            }
            composable(Routes.ADD_DHAM) { AddDhamScreen(onBack = { nav.popBackStack() }) }
            composable(
                "dham/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry -> DhamDetailScreen(entry.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() }) }
            composable(Routes.ADD_TIRTH) { AddTirthScreen(onBack = { nav.popBackStack() }) }
            composable(
                "suggest/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                SuggestUpdateScreen(
                    tirthId = entry.arguments?.getString("id").orEmpty(),
                    onBack = { nav.popBackStack() },
                )
            }
        }
    }
}

private fun NavHostController.goToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
