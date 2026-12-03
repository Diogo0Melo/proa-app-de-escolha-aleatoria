package com.ogos.apprandomizador.core.ui.navigation

import android.annotation.SuppressLint
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.tween
import com.ogos.apprandomizador.core.entropy.AndroidMonotonicClock
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.toRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ogos.apprandomizador.R
import com.ogos.apprandomizador.core.data.NavigationPreferences
import com.ogos.apprandomizador.core.ui.component.ShortcutPicker
import com.ogos.apprandomizador.core.ui.navigation.Routes.Origin
import com.ogos.apprandomizador.core.ui.component.BottomBar
import com.ogos.apprandomizador.core.ui.component.TopBar
import com.ogos.apprandomizador.core.ui.component.TopBarAction
import com.ogos.apprandomizador.core.ui.component.TopBarState
import com.ogos.apprandomizador.core.ui.theme.ThemeMode
import com.ogos.apprandomizador.features.ai_settings.ui.AiSettingsRoute
import com.ogos.apprandomizador.features.ai_settings.ui.AiSettingsViewModel
import com.ogos.apprandomizador.features.fingers.ui.FingersRoute
import com.ogos.apprandomizador.features.fingers.ui.FingersViewModel
import com.ogos.apprandomizador.features.hub.ui.ModesHubRoute
import com.ogos.apprandomizador.features.hub.ui.ModesHubViewModel
import com.ogos.apprandomizador.features.oracle.ui.OracleViewModel
import com.ogos.apprandomizador.features.oracle.ui.OracleRoute
import com.ogos.apprandomizador.features.oracle.history.ui.OracleHistoryRoute
import com.ogos.apprandomizador.features.oracle.history.ui.OracleHistoryViewModel
import com.ogos.apprandomizador.features.randomize.editor.ui.ListEditorRoute
import com.ogos.apprandomizador.features.randomize.editor.ui.ListEditorViewModel
import com.ogos.apprandomizador.features.randomize.ui.HomeRandomizeViewRoute
import com.ogos.apprandomizador.features.randomize.ui.HomeShuffleViewRoute
import com.ogos.apprandomizador.features.randomize.ui.RandomizeViewRoute
import com.ogos.apprandomizador.features.randomize.ui.RandomizeViewModel
import com.ogos.apprandomizador.features.settings.ui.AppearanceSettingsScreen
import com.ogos.apprandomizador.features.settings.ui.NavigationSettingsScreen
import com.ogos.apprandomizador.features.settings.ui.PrivacySettingsScreen
import com.ogos.apprandomizador.features.settings.ui.SettingsHubRoute
import com.ogos.apprandomizador.features.settings.ui.SettingsHubViewModel
import com.ogos.apprandomizador.features.settings.ui.VoiceSettingsScreen
import com.ogos.apprandomizador.features.tarot.history.ui.TarotHistoryRoute
import com.ogos.apprandomizador.features.tarot.history.ui.TarotHistoryViewModel
import com.ogos.apprandomizador.features.tarot.ui.TarotRoute
import com.ogos.apprandomizador.features.tarot.ui.TarotViewModel

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun AppNavigation(
    factory: ViewModelProvider.Factory,
    navigationPreferences: NavigationPreferences,
    onSetNavigationShortcut: (Int, String?) -> Unit,
    onResetNavigationShortcuts: () -> Unit,
    onSetStartupScreen: (String) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    soundEnabled: Boolean = true,
    onSoundToggle: (Boolean) -> Unit = {},
    fingersVoiceEnabled: Boolean = true,
    onFingersVoiceToggle: (Boolean) -> Unit = {},
    speechRate: Float = 1.0f,
    onSpeechRateChange: (Float) -> Unit = {},
    autoTtsEnabled: Boolean = false,
    onAutoTtsToggle: (Boolean) -> Unit = {},
    rouletteResetOnEnter: Boolean = false,
    onRouletteResetOnEnterToggle: (Boolean) -> Unit = {},
    protectHistory: Boolean = false,
    onHistoryProtectionChange: (Boolean) -> Unit = {}
) {
    val currentHistoryProtection by rememberUpdatedState(protectHistory)
    val currentHistoryProtectionChange by rememberUpdatedState(onHistoryProtectionChange)
    val navController = rememberNavController()
    var lastRandomizeNavTime by remember { mutableLongStateOf(0L) }
    var showClearHistoryConfirm by rememberSaveable { mutableStateOf(false) }
    val navBackStackEntry = navController.currentBackStackEntryAsState().value
    val destination = navBackStackEntry?.destination
    val slots = navigationPreferences.shortcuts
    val mode = navBackStackEntry?.catalogMode()
    val isTab = navBackStackEntry != null && mode != null && navBackStackEntry.modeOrigin(mode) == Origin.TAB
    val atCatalog = destination?.hasRoute<Routes.HomeModes>() == true
    val selectedId = when {
        atCatalog -> ModeCatalog.MODES_ID
        isTab && mode != null && mode.id in slots -> mode.id
        else -> null
    }
    var startupApplied by rememberSaveable { mutableStateOf(false) }
    var editingPosition by rememberSaveable { mutableIntStateOf(-1) }

    fun openTab(id: String) {
        val target = ModeCatalog.find(id) ?: return
        val current = navController.currentBackStackEntry
        if (current?.catalogMode()?.id == id) return
        navController.navigate(target.route(Origin.TAB)) {
            popUpTo<Routes.HomeModes> { saveState = true }
            restoreState = true
            launchSingleTop = true
        }
    }

    LaunchedEffect(navBackStackEntry) {
        if (!startupApplied && navBackStackEntry != null) {
            if (atCatalog) {
                val startup = ModeCatalog.find(navigationPreferences.startupScreen)
                if (startup != null) {
                    if (startup.id in slots) openTab(startup.id)
                    else navController.navigate(startup.route(Origin.CATALOG))
                }
            }
            startupApplied = true
        }
    }

    LaunchedEffect(navBackStackEntry, slots) {
        if (navBackStackEntry != null) {
            if (isTab && mode?.id !in slots) {
                navController.popBackStack<Routes.HomeModes>(inclusive = false)
            }
            for (unavailable in ModeCatalog.entries.filter { it.id !in slots }) {
                navController.clearBackStack(unavailable.route(Origin.TAB))
            }
        }
    }
    var revealedHistoryEntryId by remember { mutableStateOf<String?>(null) }
    val historyLocked = protectHistory && revealedHistoryEntryId != navBackStackEntry?.id
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val randomizeList = if (destination?.hasRoute<Routes.Randomize>() == true) {
        val randomizeEntry = checkNotNull(navBackStackEntry)
        val randomizeViewModel: RandomizeViewModel =
            viewModel(viewModelStoreOwner = randomizeEntry, factory = factory)
        val itemList by randomizeViewModel.currentItemList.collectAsStateWithLifecycle()
        itemList
    } else {
        null
    }
    val topBarState = remember(destination, randomizeList, navController, backDispatcher, historyLocked, isTab) {
        when {
            destination == null -> TopBarState()

            destination.hasRoute<Routes.HomeRandomize>() -> TopBarState(
                titleRes = R.string.draw_item_from_list,
                showBackButton = !isTab,
                onBackClick = { navController.popBackStack() },
                actions = listOf(
                    TopBarAction(Icons.Filled.Add, R.string.add_new_item) {
                        navController.navigate(Routes.ListCreate)
                    }
                )
            )

            destination.hasRoute<Routes.HomeShuffle>() -> TopBarState(
                titleRes = R.string.shuffle_item_from_list,
                showBackButton = !isTab,
                onBackClick = { navController.popBackStack() },
                actions = listOf(
                    TopBarAction(Icons.Filled.Add, R.string.add_new_item) {
                        navController.navigate(Routes.ListCreate)
                    }
                )
            )

            destination.hasRoute<Routes.HomeModes>() -> TopBarState(
                titleRes = R.string.modes,
                showBackButton = false,
                actions = listOf(TopBarAction(Icons.Filled.Settings, R.string.settings_title) { navController.navigate(Routes.SettingsHub) })
            )

            destination.hasRoute<Routes.SettingsNavigation>() -> TopBarState(
                titleRes = R.string.navigation_bar_title,
                showBackButton = true,
                onBackClick = { navController.popBackStack() }
            )

            destination.hasRoute<Routes.SettingsHub>() -> TopBarState(
                titleRes = R.string.settings_title,
                showBackButton = true,
                onBackClick = { navController.popBackStack() }
            )

            destination.hasRoute<Routes.SettingsAppearance>() -> TopBarState(
                titleRes = R.string.settings_appearance_title,
                showBackButton = true,
                onBackClick = { navController.popBackStack() }
            )

            destination.hasRoute<Routes.SettingsPrivacy>() -> TopBarState(
                titleRes = R.string.settings_privacy_title,
                showBackButton = true,
                onBackClick = { navController.popBackStack() }
            )

            destination.hasRoute<Routes.SettingsVoice>() -> TopBarState(
                titleRes = R.string.settings_voice_title,
                showBackButton = true,
                onBackClick = { navController.popBackStack() }
            )

            destination.hasRoute<Routes.HomeFingers>() -> TopBarState(
                titleRes = R.string.fingers,
                showBackButton = !isTab,
                onBackClick = { navController.popBackStack() }
            )

            destination.hasRoute<Routes.AiSettings>() -> TopBarState(
                titleRes = R.string.ai_settings,
                showBackButton = true,
                onBackClick = { navController.popBackStack() }
            )

            destination.hasRoute<Routes.Oracle>() -> TopBarState(
                titleRes = R.string.mode_oracle,
                showBackButton = !isTab,
                onBackClick = { navController.popBackStack() },
                actions = listOf(
                    TopBarAction(Icons.Filled.History, R.string.oracle_history_action) {
                        navController.navigate(Routes.OracleHistory)
                    }
                )
            )

            destination.hasRoute<Routes.OracleHistory>() -> TopBarState(
                titleRes = R.string.oracle_history_title,
                showBackButton = true,
                onBackClick = { navController.popBackStack() },
                actions = listOf(
                    TopBarAction(
                        Icons.Filled.DeleteSweep,
                        R.string.oracle_history_clear_all,
                        enabled = !historyLocked
                    ) {
                        showClearHistoryConfirm = true
                    }
                )
            )

            destination.hasRoute<Routes.Tarot>() -> TopBarState(
                titleRes = R.string.mode_tarot,
                showBackButton = !isTab,
                onBackClick = { navController.popBackStack() },
                actions = listOf(TopBarAction(Icons.Filled.History, R.string.tarot_history_action) {
                    navController.navigate(Routes.TarotHistory) { launchSingleTop = true }
                })
            )

            destination.hasRoute<Routes.ListCreate>() -> TopBarState(
                titleRes = R.string.list_editor_create_title,
                showBackButton = true,
                onBackClick = { backDispatcher?.onBackPressed() }
            )

            destination.hasRoute<Routes.ListEdit>() -> TopBarState(
                titleRes = R.string.list_editor_edit_title,
                showBackButton = true,
                onBackClick = { backDispatcher?.onBackPressed() }
            )

            destination.hasRoute<Routes.Randomize>() -> TopBarState(
                titleRes = R.string.draw_item_from_list,
                title = randomizeList?.topic,
                showBackButton = true,
                onBackClick = { navController.popBackStack() },
                actions = listOf(
                    TopBarAction(Icons.Default.Analytics, R.string.statistics) { },
                    TopBarAction(Icons.Default.Edit, R.string.edit) {
                        val listId = randomizeList?.id ?: 0L
                        if (listId > 0L) {
                            navController.navigate(Routes.ListEdit(listId))
                        }
                    }
                )
            )
            else -> TopBarState()
        }
    }

    val showContent = startupApplied || navigationPreferences.startupScreen == ModeCatalog.MODES_ID
    val systemBars = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    Scaffold(
        modifier = Modifier.fillMaxSize().drawWithContent {
            if (showContent) drawContent()
        },
        topBar = {
            if (destination?.hasRoute<Routes.TarotHistory>() != true) TopBar(state = topBarState)
        },
        bottomBar = {
            if (selectedId != null) BottomBar(
                slots = slots,
                selectedId = selectedId,
                onEditSlot = { if (it in slots.indices) editingPosition = it },
                modifier = Modifier.windowInsetsPadding(
                    systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                ),
                onModeClick = ::openTab,
                onModesClick = {
                    if (isTab) navController.popBackStack<Routes.HomeModes>(inclusive = false, saveState = true)
                }
            )
        },
    ) { paddingValues ->
        val layoutDirection = LocalLayoutDirection.current
        val modeViewportPadding = Modifier.padding(paddingValues).consumeWindowInsets(paddingValues)
        val scrollingModePadding = Modifier.padding(
            PaddingValues(
                start = paddingValues.calculateStartPadding(layoutDirection),
                top = paddingValues.calculateTopPadding(),
                end = paddingValues.calculateEndPadding(layoutDirection)
            )
        ).consumeWindowInsets(paddingValues)
        NavHost(navController = navController, startDestination = Routes.HomeModes) {
            composable<Routes.HomeRandomize>() { backStackEntry ->
                val viewModel: RandomizeViewModel =
                    viewModel(viewModelStoreOwner = backStackEntry, factory = factory)
                HomeRandomizeViewRoute(
                    viewModel = viewModel,
                    onNavigateToActive = { itemID ->
                        val now = AndroidMonotonicClock.nowMillis()
                        if (now - lastRandomizeNavTime >= 800L) {
                            lastRandomizeNavTime = now
                            navController.navigate(Routes.Randomize(itemID)) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onEditList = { listId -> navController.navigate(Routes.ListEdit(listId)) },
                    modifier = scrollingModePadding,
                    bottomContentPadding = paddingValues.calculateBottomPadding()
                )
            }
            composable<Routes.Randomize>(
                enterTransition = {
                    slideInHorizontally(initialOffsetX = { it / 4 }) + fadeIn(tween(200))
                },
                exitTransition = {
                    slideOutHorizontally(targetOffsetX = { it / 4 }) + fadeOut(tween(150))
                },
                popEnterTransition = {
                    slideInHorizontally(initialOffsetX = { -it / 4 }) + fadeIn(tween(200))
                },
                popExitTransition = {
                    slideOutHorizontally(targetOffsetX = { -it / 4 }) + fadeOut(tween(150))
                }
            ) { backStackEntry ->
                val itemID = backStackEntry.toRoute<Routes.Randomize>().itemID
                val viewModel: RandomizeViewModel =
                    viewModel(viewModelStoreOwner = backStackEntry, factory = factory)
                RandomizeViewRoute(
                    itemID = itemID,
                    viewModel = viewModel,
                    soundEnabled = soundEnabled,
                    modifier = if (selectedId != null) {
                        modeViewportPadding
                    } else {
                        Modifier.padding(
                            start = paddingValues.calculateStartPadding(layoutDirection),
                            top = paddingValues.calculateTopPadding(),
                            end = paddingValues.calculateEndPadding(layoutDirection),
                        )
                    }
                )
            }
            composable<Routes.HomeShuffle>() {
                val viewModel: RandomizeViewModel =
                    viewModel(factory = factory)
                HomeShuffleViewRoute(
                    viewModel = viewModel,
                    soundEnabled = soundEnabled,
                    onEditList = { listId -> navController.navigate(Routes.ListEdit(listId)) },
                    modifier = scrollingModePadding,
                    bottomContentPadding = paddingValues.calculateBottomPadding()
                )
            }
            composable<Routes.ListCreate>() {
                val viewModel: ListEditorViewModel = viewModel(factory = factory)
                ListEditorRoute(
                    listId = null,
                    viewModel = viewModel,
                    onSaved = { navController.popBackStack() },
                    onDeleted = { navController.popBackStack() },
                    onDiscarded = { navController.popBackStack() },
                    modifier = Modifier.padding(paddingValues)
                )
            }
            composable<Routes.ListEdit>() { backStackEntry ->
                val listId = backStackEntry.toRoute<Routes.ListEdit>().listId
                val viewModel: ListEditorViewModel = viewModel(factory = factory)
                ListEditorRoute(
                    listId = listId,
                    viewModel = viewModel,
                    onSaved = { navController.popBackStack() },
                    onDeleted = {
                        if (!navController.popBackStack<Routes.Randomize>(inclusive = true)) {
                            navController.popBackStack()
                        }
                    },
                    onDiscarded = { navController.popBackStack() },
                    modifier = Modifier.padding(paddingValues)
                )
            }
            composable<Routes.HomeFingers>() {
                val viewModel: FingersViewModel = viewModel(factory = factory)
                FingersRoute(
                    viewModel = viewModel,
                    soundEnabled = soundEnabled,
                    fingersVoiceEnabled = fingersVoiceEnabled,
                    speechRate = speechRate,
                    modifier = modeViewportPadding
                )
            }
            composable<Routes.HomeModes>() {
                val viewModel: ModesHubViewModel = viewModel(factory = factory)
                val stats by viewModel.stats.collectAsStateWithLifecycle()
                ModesHubRoute(
                    stats = stats,
                    onModeSelected = { selectedMode ->
                        if (navController.currentDestination?.hasRoute<Routes.HomeModes>() == true) {
                            navController.navigate(selectedMode.route(Origin.CATALOG))
                        }
                    },
                    modifier = scrollingModePadding,
                    bottomContentPadding = paddingValues.calculateBottomPadding()
                )
            }
            composable<Routes.SettingsHub>(
                enterTransition = { fadeIn(tween(200)) },
                exitTransition = { fadeOut(tween(150)) }
            ) {
                val viewModel: SettingsHubViewModel = viewModel(factory = factory)
                SettingsHubRoute(
                    viewModel = viewModel,
                    soundEnabled = soundEnabled,
                    onSoundToggle = onSoundToggle,
                    rouletteResetOnEnter = rouletteResetOnEnter,
                    onRouletteResetOnEnterToggle = onRouletteResetOnEnterToggle,
                    onOpenAiSettings = { navController.navigate(Routes.AiSettings) },
                    onOpenAppearance = { navController.navigate(Routes.SettingsAppearance) },
                    onOpenPrivacy = { navController.navigate(Routes.SettingsPrivacy) },
                    onOpenVoice = { navController.navigate(Routes.SettingsVoice) },
                    onOpenNavigation = { navController.navigate(Routes.SettingsNavigation) },
                    startupScreen = navigationPreferences.startupScreen,
                    onSetStartupScreen = onSetStartupScreen,
                    modifier = Modifier.padding(paddingValues)
                )
            }
            composable<Routes.SettingsNavigation> {
                NavigationSettingsScreen(
                    slots = slots,
                    onEditSlot = { if (it in slots.indices) editingPosition = it },
                    onReset = onResetNavigationShortcuts,
                    modifier = Modifier.padding(paddingValues)
                )
            }
            composable<Routes.SettingsVoice>(
                enterTransition = { fadeIn(tween(200)) },
                exitTransition = { fadeOut(tween(150)) }
            ) {
                VoiceSettingsScreen(
                    autoTtsEnabled = autoTtsEnabled,
                    fingersVoiceEnabled = fingersVoiceEnabled,
                    onFingersVoiceToggle = onFingersVoiceToggle,
                    onAutoTtsToggle = onAutoTtsToggle,
                    speechRate = speechRate,
                    onSpeechRateChange = onSpeechRateChange,
                    modifier = Modifier.padding(paddingValues)
                )
            }
            composable<Routes.SettingsAppearance>(
                enterTransition = { fadeIn(tween(200)) },
                exitTransition = { fadeOut(tween(150)) }
            ) {
                AppearanceSettingsScreen(
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    modifier = Modifier.padding(paddingValues)
                )
            }
            composable<Routes.SettingsPrivacy>(
                enterTransition = { fadeIn(tween(200)) },
                exitTransition = { fadeOut(tween(150)) }
            ) {
                val aiViewModel: AiSettingsViewModel = viewModel(factory = factory)
                val aiState by aiViewModel.state.collectAsStateWithLifecycle()
                PrivacySettingsScreen(
                    hasSavedKey = aiState.hasSavedKey,
                    protectHistory = currentHistoryProtection,
                    onHistoryProtectionChange = currentHistoryProtectionChange,
                    onRemoveCredentials = aiViewModel::removeCredentials,
                    modifier = Modifier.padding(paddingValues)
                )
            }
            composable<Routes.AiSettings>(
                enterTransition = { fadeIn(tween(200)) },
                exitTransition = { fadeOut(tween(150)) }
            ) {
                val viewModel: AiSettingsViewModel = viewModel(factory = factory)
                AiSettingsRoute(
                    viewModel = viewModel,
                    modifier = Modifier.padding(paddingValues)
                )
            }
            composable<Routes.Oracle>(
                enterTransition = {
                    slideInHorizontally(initialOffsetX = { it / 4 }) + fadeIn(tween(200))
                },
                exitTransition = {
                    slideOutHorizontally(targetOffsetX = { it / 4 }) + fadeOut(tween(150))
                },
                popEnterTransition = {
                    slideInHorizontally(initialOffsetX = { -it / 4 }) + fadeIn(tween(200))
                },
                popExitTransition = {
                    slideOutHorizontally(targetOffsetX = { -it / 4 }) + fadeOut(tween(150))
                }
            ) {
                val viewModel: OracleViewModel = viewModel(factory = factory)
                OracleRoute(
                    viewModel = viewModel,
                    speechRate = speechRate,
                    autoTtsEnabled = autoTtsEnabled,
                    modifier = scrollingModePadding,
                    bottomContentPadding = paddingValues.calculateBottomPadding()
                )
            }
            composable<Routes.OracleHistory>(
                enterTransition = {
                    slideInHorizontally(initialOffsetX = { it / 4 }) + fadeIn(tween(200))
                },
                exitTransition = {
                    slideOutHorizontally(targetOffsetX = { it / 4 }) + fadeOut(tween(150))
                },
                popEnterTransition = {
                    slideInHorizontally(initialOffsetX = { -it / 4 }) + fadeIn(tween(200))
                },
                popExitTransition = {
                    slideOutHorizontally(targetOffsetX = { -it / 4 }) + fadeOut(tween(150))
                }
            ) { entry ->
                val viewModel: OracleHistoryViewModel = viewModel(factory = factory)
                OracleHistoryRoute(
                    viewModel = viewModel,
                    showClearConfirm = showClearHistoryConfirm,
                    historyLocked = currentHistoryProtection && revealedHistoryEntryId != entry.id,
                    onHistoryRevealed = { revealedHistoryEntryId = entry.id },
                    onHistorySessionEnded = {
                        if (revealedHistoryEntryId == entry.id) revealedHistoryEntryId = null
                    },
                    onDismissClearConfirm = { showClearHistoryConfirm = false },
                    modifier = Modifier.padding(paddingValues)
                )
            }
            composable<Routes.TarotHistory>(
                enterTransition = {
                    slideInHorizontally(initialOffsetX = { it / 4 }) + fadeIn(tween(200))
                },
                exitTransition = {
                    slideOutHorizontally(targetOffsetX = { it / 4 }) + fadeOut(tween(150))
                },
                popEnterTransition = {
                    slideInHorizontally(initialOffsetX = { -it / 4 }) + fadeIn(tween(200))
                },
                popExitTransition = {
                    slideOutHorizontally(targetOffsetX = { -it / 4 }) + fadeOut(tween(150))
                }
            ) {
                val viewModel: TarotHistoryViewModel = viewModel(factory = factory)
                TarotHistoryRoute(
                    viewModel = viewModel,
                    protectHistory = currentHistoryProtection,
                    onBack = { navController.popBackStack() }
                )
            }
            composable<Routes.Tarot>(
                enterTransition = {
                    slideInHorizontally(initialOffsetX = { it / 4 }) + fadeIn(tween(200))
                },
                exitTransition = {
                    slideOutHorizontally(targetOffsetX = { it / 4 }) + fadeOut(tween(150))
                },
                popEnterTransition = {
                    slideInHorizontally(initialOffsetX = { -it / 4 }) + fadeIn(tween(200))
                },
                popExitTransition = {
                    slideOutHorizontally(targetOffsetX = { -it / 4 }) + fadeOut(tween(150))
                }
            ) {
                val viewModel: TarotViewModel = viewModel(factory = factory)
                TarotRoute(
                    viewModel = viewModel,
                    soundEnabled = soundEnabled,
                    speechRate = speechRate,
                    autoTtsEnabled = autoTtsEnabled,
                    modifier = scrollingModePadding,
                    bottomContentPadding = paddingValues.calculateBottomPadding()
                )
            }
        }
    }

    if (editingPosition in slots.indices) {
        val position = editingPosition
        ShortcutPicker(
            position = position,
            slots = slots,
            onSelect = {
                onSetNavigationShortcut(position, it)
                editingPosition = -1
            },
            onDismiss = { editingPosition = -1 }
        )
    }
}

private fun NavBackStackEntry.catalogMode(): ModeEntry? =
    ModeCatalog.entries.firstOrNull { destination.hasRoute(it.route(Origin.TAB)::class) }

private fun NavBackStackEntry.modeOrigin(mode: ModeEntry): Origin =
    toRoute<Routes.Mode>(mode.route(Origin.TAB)::class).origin
