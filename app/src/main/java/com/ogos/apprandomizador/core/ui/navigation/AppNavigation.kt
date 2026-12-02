package com.ogos.apprandomizador.core.ui.navigation

import android.annotation.SuppressLint
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.tween
import com.ogos.apprandomizador.core.entropy.AndroidMonotonicClock
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.toRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ogos.apprandomizador.R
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
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    soundEnabled: Boolean = true,
    onSoundToggle: (Boolean) -> Unit = {},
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
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val destination = navBackStackEntry?.destination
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
    val topBarState = remember(destination, randomizeList, navController, backDispatcher, historyLocked) {
        when {
            destination?.hasRoute<Routes.HomeRandomize>() == true || destination == null -> TopBarState(
                titleRes = R.string.draw_item_from_list,
                showBackButton = false,
                actions = listOf(
                    TopBarAction(Icons.Filled.Add, R.string.add_new_item) {
                        navController.navigate(Routes.ListCreate)
                    }
                )
            )

            destination?.hasRoute<Routes.HomeShuffle>() == true -> TopBarState(
                titleRes = R.string.shuffle_item_from_list,
                showBackButton = false,
                actions = listOf(
                    TopBarAction(Icons.Filled.Add, R.string.add_new_item) {
                        navController.navigate(Routes.ListCreate)
                    }
                )
            )

            destination?.hasRoute<Routes.HomeModes>() == true -> TopBarState(
                titleRes = R.string.modes,
                showBackButton = false,
                actions = listOf(TopBarAction(Icons.Filled.Settings, R.string.settings_title) { navController.navigate(Routes.SettingsHub) })
            )

            destination?.hasRoute<Routes.SettingsHub>() == true -> TopBarState(
                titleRes = R.string.settings_title,
                showBackButton = true,
                onBackClick = { navController.popBackStack() }
            )

            destination?.hasRoute<Routes.SettingsAppearance>() == true -> TopBarState(
                titleRes = R.string.settings_appearance_title,
                showBackButton = true,
                onBackClick = { navController.popBackStack() }
            )

            destination?.hasRoute<Routes.SettingsPrivacy>() == true -> TopBarState(
                titleRes = R.string.settings_privacy_title,
                showBackButton = true,
                onBackClick = { navController.popBackStack() }
            )

            destination?.hasRoute<Routes.SettingsVoice>() == true -> TopBarState(
                titleRes = R.string.settings_voice_title,
                showBackButton = true,
                onBackClick = { navController.popBackStack() }
            )

            destination?.hasRoute<Routes.HomeFingers>() == true -> TopBarState(
                titleRes = R.string.fingers,
                showBackButton = false
            )

            destination?.hasRoute<Routes.AiSettings>() == true -> TopBarState(
                titleRes = R.string.ai_settings,
                showBackButton = true,
                onBackClick = { navController.popBackStack() }
            )

            destination?.hasRoute<Routes.Oracle>() == true -> TopBarState(
                titleRes = R.string.mode_oracle,
                showBackButton = true,
                onBackClick = { navController.popBackStack() },
                actions = listOf(
                    TopBarAction(Icons.Filled.History, R.string.oracle_history_action) {
                        navController.navigate(Routes.OracleHistory)
                    }
                )
            )

            destination?.hasRoute<Routes.OracleHistory>() == true -> TopBarState(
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

            destination?.hasRoute<Routes.Tarot>() == true -> TopBarState(
                titleRes = R.string.mode_tarot,
                showBackButton = true,
                onBackClick = { navController.popBackStack() },
                actions = listOf(TopBarAction(Icons.Filled.History, R.string.tarot_history_action) {
                    navController.navigate(Routes.TarotHistory) { launchSingleTop = true }
                })
            )

            destination?.hasRoute<Routes.ListCreate>() == true -> TopBarState(
                titleRes = R.string.list_editor_create_title,
                showBackButton = false,
                onBackClick = { backDispatcher?.onBackPressed() }
            )

            destination?.hasRoute<Routes.ListEdit>() == true -> TopBarState(
                titleRes = R.string.list_editor_edit_title,
                showBackButton = false,
                onBackClick = { backDispatcher?.onBackPressed() }
            )

            destination?.hasRoute<Routes.Randomize>() == true -> TopBarState(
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

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (destination?.hasRoute<Routes.TarotHistory>() != true) TopBar(state = topBarState)
        },
        bottomBar = {
            if (destination?.hasRoute<Routes.HomeRandomize>() == true ||
                destination?.hasRoute<Routes.HomeShuffle>() == true ||
                destination?.hasRoute<Routes.HomeFingers>() == true ||
                destination?.hasRoute<Routes.HomeModes>() == true
            ) BottomBar(
                navController = navController,
                destination = destination
            )
        },
    ) { paddingValues ->
        NavHost(navController = navController, startDestination = Routes.HomeRandomize) {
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
                    modifier = Modifier.padding(paddingValues)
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
                val layoutDirection = LocalLayoutDirection.current
                RandomizeViewRoute(
                    itemID = itemID,
                    viewModel = viewModel,
                    soundEnabled = soundEnabled,
                    modifier = Modifier.padding(
                        start = paddingValues.calculateStartPadding(layoutDirection),
                        top = paddingValues.calculateTopPadding(),
                        end = paddingValues.calculateEndPadding(layoutDirection),
                    )
                )
            }
            composable<Routes.HomeShuffle>() {
                val viewModel: RandomizeViewModel =
                    viewModel(factory = factory)
                HomeShuffleViewRoute(
                    viewModel = viewModel,
                    soundEnabled = soundEnabled,
                    onEditList = { listId -> navController.navigate(Routes.ListEdit(listId)) },
                    modifier = Modifier.padding(paddingValues)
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
                    modifier = Modifier.padding(paddingValues)
                )
            }
            composable<Routes.HomeModes>() {
                val viewModel: ModesHubViewModel = viewModel(factory = factory)
                val stats by viewModel.stats.collectAsStateWithLifecycle()
                ModesHubRoute(
                    stats = stats,
                    onModeSelected = { route -> navController.navigate(route) },
                    modifier = Modifier.padding(paddingValues)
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
                    modifier = Modifier.padding(paddingValues)
                )
            }
            composable<Routes.SettingsVoice>(
                enterTransition = { fadeIn(tween(200)) },
                exitTransition = { fadeOut(tween(150)) }
            ) {
                VoiceSettingsScreen(
                    autoTtsEnabled = autoTtsEnabled,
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
                    modifier = Modifier.padding(paddingValues)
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
                    modifier = Modifier.padding(paddingValues)
                )
            }
        }
    }
}
