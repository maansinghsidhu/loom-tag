package io.appfactory.loomtag.ui

import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.appfactory.loomtag.AppContainer
import io.appfactory.loomtag.data.preferences.UserPreferences
import io.appfactory.loomtag.domain.stain.StainType
import io.appfactory.loomtag.platform.LaunchExtras
import io.appfactory.loomtag.ui.screens.auth.AuthScreen
import io.appfactory.loomtag.ui.screens.auth.AuthViewModel
import io.appfactory.loomtag.ui.screens.scan.ScanScreen
import io.appfactory.loomtag.ui.screens.scan.ScanViewModel
import io.appfactory.loomtag.ui.screens.settings.SettingsScreen
import io.appfactory.loomtag.ui.screens.settings.SettingsViewModel
import io.appfactory.loomtag.ui.screens.stain.StainScreen
import io.appfactory.loomtag.ui.screens.stain.StainViewModel
import io.appfactory.loomtag.ui.screens.subscription.SubscriptionScreen
import io.appfactory.loomtag.ui.screens.wardrobe.WardrobeAction
import io.appfactory.loomtag.ui.screens.wardrobe.WardrobeScreen
import io.appfactory.loomtag.ui.screens.wardrobe.WardrobeTab
import io.appfactory.loomtag.ui.screens.wardrobe.WardrobeViewModel
import io.appfactory.loomtag.ui.theme.LoomTagTheme
import io.appfactory.loomtag.ui.theme.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun AppRoot(
    modifier: Modifier = Modifier,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    overrideThemePreference: ThemePreference? = null,
    launchModeSignal: StateFlow<String?> = MutableStateFlow(null),
    stainTypeSignal: StateFlow<String?> = MutableStateFlow(null),
    sharedImageUriSignal: StateFlow<Uri?> = MutableStateFlow(null),
    sharedTextSignal: StateFlow<String?> = MutableStateFlow(null),
    onConsumeLaunchIntent: () -> Unit = {},
) {
    val container = AppContainer.from(LocalContext.current)
    val prefs by container.preferencesRepository.preferences.collectAsStateWithLifecycle(UserPreferences())
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: LoomTagDestination.SCAN.route

    val scanViewModel: ScanViewModel = viewModel(factory = ScanViewModel.factory(container))
    val stainViewModel: StainViewModel = viewModel(factory = StainViewModel.factory(container))
    val wardrobeViewModel: WardrobeViewModel = viewModel(factory = WardrobeViewModel.factory(container))
    val settingsViewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container))
    val authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.factory(container))

    LaunchIntentHandler(
        launchModeSignal = launchModeSignal,
        stainTypeSignal = stainTypeSignal,
        sharedImageUriSignal = sharedImageUriSignal,
        sharedTextSignal = sharedTextSignal,
        scanViewModel = scanViewModel,
        stainViewModel = stainViewModel,
        wardrobeViewModel = wardrobeViewModel,
        navController = navController,
        onConsumeLaunchIntent = onConsumeLaunchIntent,
    )

    val useRail = widthSizeClass != WindowWidthSizeClass.Compact
    val activeThemePref = overrideThemePreference ?: prefs.themePreference
    val darkTheme =
        when (activeThemePref) {
            ThemePreference.SYSTEM -> isSystemInDarkTheme()
            ThemePreference.LIGHT -> false
            ThemePreference.DARK -> true
        }
    val activity = LocalContext.current.findComponentActivity()
    val view = LocalView.current
    if (activity != null && !view.isInEditMode) {
        SideEffect {
            val barStyle =
                if (darkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    )
                }
            activity.enableEdgeToEdge(
                statusBarStyle = barStyle,
                navigationBarStyle = barStyle,
            )
        }
    }
    LoomTagTheme(
        themePreference = activeThemePref,
        useDynamicColor = prefs.useDynamicColor,
    ) {
        AppScaffoldLayout(
            modifier = modifier,
            useRail = useRail,
            currentRoute = currentRoute,
            navController = navController,
            scanViewModel = scanViewModel,
            stainViewModel = stainViewModel,
            wardrobeViewModel = wardrobeViewModel,
            settingsViewModel = settingsViewModel,
            authViewModel = authViewModel,
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun AppScaffoldLayout(
    useRail: Boolean,
    currentRoute: String,
    navController: NavHostController,
    scanViewModel: ScanViewModel,
    stainViewModel: StainViewModel,
    wardrobeViewModel: WardrobeViewModel,
    settingsViewModel: SettingsViewModel,
    authViewModel: AuthViewModel,
    modifier: Modifier = Modifier,
) {
    val showTopLevelNav = LoomTagDestination.entries.any { it.route == currentRoute }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (!useRail && showTopLevelNav) {
                NavigationBar {
                    LoomTagDestination.entries.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = { navController.navigateSingleTop(dest.route) },
                            icon = { Icon(dest.icon, contentDescription = null) },
                            label = { Text(stringResource(dest.labelRes)) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Row(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
        ) {
            if (useRail && showTopLevelNav) {
                NavigationRail {
                    LoomTagDestination.entries.forEach { dest ->
                        NavigationRailItem(
                            selected = currentRoute == dest.route,
                            onClick = { navController.navigateSingleTop(dest.route) },
                            icon = { Icon(dest.icon, contentDescription = null) },
                            label = { Text(stringResource(dest.labelRes)) },
                        )
                    }
                }
            }
            val contentMod =
                if (useRail && showTopLevelNav) {
                    Modifier.weight(1f).fillMaxSize().navigationBarsPadding()
                } else {
                    Modifier.weight(1f).fillMaxSize()
                }
            Box(modifier = contentMod) {
                LoomTagNavHost(
                    navController = navController,
                    scanViewModel = scanViewModel,
                    stainViewModel = stainViewModel,
                    wardrobeViewModel = wardrobeViewModel,
                    settingsViewModel = settingsViewModel,
                    authViewModel = authViewModel,
                )
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun LoomTagNavHost(
    navController: NavHostController,
    scanViewModel: ScanViewModel,
    stainViewModel: StainViewModel,
    wardrobeViewModel: WardrobeViewModel,
    settingsViewModel: SettingsViewModel,
    authViewModel: AuthViewModel,
) {
    NavHost(navController = navController, startDestination = LoomTagDestination.SCAN.route) {
        composable(LoomTagDestination.SCAN.route) {
            ScanScreen(
                viewModel = scanViewModel,
                onOpenPlans = { navController.navigate(LoomTagSubRoutes.SUBSCRIPTION) { launchSingleTop = true } },
            )
        }
        composable(LoomTagDestination.STAIN.route) {
            StainScreen(
                viewModel = stainViewModel,
                onOpenPlans = { navController.navigate(LoomTagSubRoutes.SUBSCRIPTION) { launchSingleTop = true } },
            )
        }
        composable(LoomTagDestination.WARDROBE.route) {
            WardrobeScreen(
                viewModel = wardrobeViewModel,
                onOpenPlans = { navController.navigate(LoomTagSubRoutes.SUBSCRIPTION) { launchSingleTop = true } },
                onNavigateToScan = { navController.navigateSingleTop(LoomTagDestination.SCAN.route) },
            )
        }
        composable(LoomTagDestination.SETTINGS.route) {
            SettingsScreen(
                viewModel = settingsViewModel,
                onOpenAuth = { navController.navigate(LoomTagSubRoutes.AUTH) { launchSingleTop = true } },
                onOpenSubscription = {
                    navController.navigate(LoomTagSubRoutes.SUBSCRIPTION) { launchSingleTop = true }
                },
            )
        }
        composable(LoomTagSubRoutes.AUTH) {
            AuthScreen(
                viewModel = authViewModel,
                onDone = { navController.popBackStack() },
            )
        }
        composable(LoomTagSubRoutes.SUBSCRIPTION) {
            SubscriptionScreen(
                viewModel = settingsViewModel,
                onBack = { navController.popBackStack() },
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun LaunchIntentHandler(
    launchModeSignal: StateFlow<String?>,
    stainTypeSignal: StateFlow<String?>,
    sharedImageUriSignal: StateFlow<Uri?>,
    sharedTextSignal: StateFlow<String?>,
    scanViewModel: ScanViewModel,
    stainViewModel: StainViewModel,
    wardrobeViewModel: WardrobeViewModel,
    navController: NavHostController,
    onConsumeLaunchIntent: () -> Unit,
) {
    val context = LocalContext.current
    val launchMode by launchModeSignal.collectAsStateWithLifecycle()
    val stainTypeName by stainTypeSignal.collectAsStateWithLifecycle()
    val sharedUri by sharedImageUriSignal.collectAsStateWithLifecycle()
    val sharedText by sharedTextSignal.collectAsStateWithLifecycle()

    LaunchedEffect(launchMode, stainTypeName, sharedUri, sharedText) {
        if (sharedUri != null) {
            navController.navigateSingleTop(LoomTagDestination.SCAN.route)
            scanViewModel.analyzeSharedOrPickedImage(context, sharedUri!!)
            onConsumeLaunchIntent()
        } else if (!sharedText.isNullOrBlank()) {
            navController.navigateSingleTop(LoomTagDestination.SCAN.route)
            scanViewModel.decodeManualOrSharedText(sharedText!!)
            onConsumeLaunchIntent()
        } else if (launchMode == LaunchExtras.MODE_STAIN_SOS) {
            val stain = runCatching { StainType.valueOf(stainTypeName.orEmpty()) }.getOrDefault(StainType.RED_WINE)
            stainViewModel.selectStain(stain)
            navController.navigateSingleTop(LoomTagDestination.STAIN.route)
            onConsumeLaunchIntent()
        } else if (launchMode == LaunchExtras.MODE_LOAD_CHECK) {
            wardrobeViewModel.dispatch(WardrobeAction.SetTab(WardrobeTab.LOAD_CHECK))
            navController.navigateSingleTop(LoomTagDestination.WARDROBE.route)
            onConsumeLaunchIntent()
        } else if (launchMode == LaunchExtras.MODE_SCAN) {
            navController.navigateSingleTop(LoomTagDestination.SCAN.route)
            onConsumeLaunchIntent()
        }
    }
}

private fun NavHostController.navigateSingleTop(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}
