package com.ogos.apprandomizador.core.ui.navigation

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import com.ogos.apprandomizador.core.entropy.AndroidMonotonicClock
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.State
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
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
import com.ogos.apprandomizador.core.ui.MainViewModel
import com.ogos.apprandomizador.core.ui.component.BottomBar
import com.ogos.apprandomizador.core.ui.component.ModesGesture
import com.ogos.apprandomizador.core.ui.component.TopBar
import com.ogos.apprandomizador.core.ui.component.TopBarAction
import com.ogos.apprandomizador.core.ui.component.TopBarState
import com.ogos.apprandomizador.core.ui.theme.ThemeMode
import com.ogos.apprandomizador.core.ui.theme.ThemePalette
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
import com.ogos.apprandomizador.features.settings.ui.VisibilitySettingsRoute
import com.ogos.apprandomizador.features.settings.ui.SettingsHubViewModel
import com.ogos.apprandomizador.features.settings.ui.VoiceSettingsScreen
import com.ogos.apprandomizador.features.tarot.history.ui.TarotHistoryRoute
import com.ogos.apprandomizador.features.tarot.history.ui.TarotHistoryViewModel
import com.ogos.apprandomizador.features.tarot.ui.TarotRoute
import com.ogos.apprandomizador.features.tarot.ui.TarotViewModel

// Development-only switch; no preference or UI is created.
private const val INCLUDE_CURRENT_MODE_IN_SURPRISE = false

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavigation(
    factory: ViewModelProvider.Factory,
    navigationPreferences: NavigationPreferences,
    onSetNavigationShortcut: (Int, String?) -> Unit,
    onResetNavigationShortcuts: () -> Unit,
    onSetStartupScreen: (String) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    themePalette: ThemePalette = ThemePalette.PRISMA_NEON,
    onThemePaletteChange: (ThemePalette) -> Unit = {},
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
    val navBackStackEntry = navController.currentBackStackEntryAsState().value
    val destination = navBackStackEntry?.destination
    val slots = navigationPreferences.shortcuts
    val mode = navBackStackEntry?.catalogMode()
    val isTab = navBackStackEntry != null && mode != null && navBackStackEntry.modeOrigin(mode) == Origin.TAB
    val atCatalog = destination?.hasRoute<Routes.HomeModes>() == true
    val selectedId = navBackStackEntry?.dockSelection(slots)
    val dockTransitions = remember { mutableStateMapOf<String, DockTransition>() }
    val previewDockSelection by remember {
        derivedStateOf {
            dockTransitions.values.filter { it.selection != null }
                .maxByOrNull { it.progress.value }?.selection
        }
    }
    var startupApplied by rememberSaveable { mutableStateOf(false) }
    var editingPosition by rememberSaveable { mutableIntStateOf(-1) }
    var surpriseDestinationId by rememberSaveable { mutableStateOf<String?>(null) }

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

    val mainViewModel: MainViewModel = viewModel(factory = factory)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val radialUnit = with(density) { 1.dp.toPx() }
    var dockAnchor by remember { mutableStateOf<Offset?>(null) }
    var surpriseBounds by remember { mutableStateOf(Rect.Zero) }
    var surpriseMenu by remember(navBackStackEntry?.id) { mutableStateOf<SurpriseMenu?>(null) }
    var surpriseFocused by remember(navBackStackEntry?.id) { mutableStateOf(false) }
    var surpriseSpin by remember(navBackStackEntry?.id) { mutableStateOf<SurpriseSpin?>(null) }

    var surpriseHandoff by remember { mutableStateOf<SurpriseSpin?>(null) }

    fun cancelSurprise() {
        surpriseMenu = null
        surpriseFocused = false
        surpriseSpin = null
    }

    fun canStartSurprise(): Boolean {
        val current = navController.currentBackStackEntry ?: return false
        return current.id == navBackStackEntry?.id && current.dockSelection(slots) != null &&
            current.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
            lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
            editingPosition < 0 && surpriseSpin == null && ModeCatalog.entries.any {
                INCLUDE_CURRENT_MODE_IN_SURPRISE || it.id != mode?.id
            }
    }

    fun menuPosition(): SurpriseMenu? = dockAnchor?.let {
        surpriseMenuAt(it, surpriseBounds, radialUnit)
    }

    fun startSurprise(menu: SurpriseMenu): Boolean {
        if (!canStartSurprise()) return false
        val excludedId = mode?.id.takeUnless { INCLUDE_CURRENT_MODE_IN_SURPRISE }
        val draw = mainViewModel.surpriseDraw(ModeCatalog.entries.map { it.id }, excludedId) ?: return false
        surpriseMenu = null
        surpriseFocused = false
        surpriseSpin = SurpriseSpin(menu.target, draw, menu.diameter)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        return true
    }

    fun openSurpriseMenu(): Boolean {
        val position = menuPosition() ?: return false
        if (!canStartSurprise() || surpriseMenu != null) return false
        surpriseMenu = position
        surpriseFocused = false
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        return true
    }

    DisposableEffect(lifecycle, navBackStackEntry?.id) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                cancelSurprise()
                surpriseHandoff = null
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(selectedId) {
        if (selectedId == null) cancelSurprise()
    }
    LaunchedEffect(surpriseBounds) {
        cancelSurprise()
        surpriseHandoff = null
    }
    LaunchedEffect(navBackStackEntry?.id) {
        if (navBackStackEntry?.id != surpriseDestinationId) surpriseHandoff = null
    }

    val surpriseGesture = ModesGesture(
        open = { openSurpriseMenu() },
        move = { position ->
            val inside = surpriseMenu?.let { it.contains(position) } == true
            if (inside && !surpriseFocused) haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
            surpriseFocused = inside
        },
        release = { position ->
            val menu = surpriseMenu
            surpriseMenu = null
            surpriseFocused = false
            if (menu != null && (!menu.contains(position) || !startSurprise(menu))) {
                haptics.performHapticFeedback(HapticFeedbackType.Reject)
            }
        },
        cancel = {
            if (surpriseMenu != null) haptics.performHapticFeedback(HapticFeedbackType.Reject)
            surpriseMenu = null
            surpriseFocused = false
        },
        accessible = { openSurpriseMenu() }
    )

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
            if (isTab && mode.id !in slots) {
                navController.popBackStack<Routes.HomeModes>(inclusive = false)
            }
            for (unavailable in ModeCatalog.entries.filter { it.id !in slots }) {
                navController.clearBackStack(unavailable.route(Origin.TAB))
            }
        }
    }
    val currentSurpriseActive by rememberUpdatedState<() -> Boolean>({ surpriseMenu != null || surpriseSpin != null })
    var revealedHistoryEntryId by remember { mutableStateOf<String?>(null) }
    val showContent = startupApplied || navigationPreferences.startupScreen == ModeCatalog.MODES_ID
    val systemBars = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    Box(Modifier.fillMaxSize().drawWithContent { if (showContent) drawContent() }) {
        Scaffold(
            modifier = Modifier.fillMaxSize()
                .onPreviewKeyEvent { event ->
                    // Semantics alone do not prevent an already focused control from receiving keys.
                    event.key != Key.Back && currentSurpriseActive()
                }
                .then(if (surpriseMenu != null || surpriseSpin != null) Modifier.clearAndSetSemantics { } else Modifier),
            bottomBar = {
                NavigationDock(
                    interactive = selectedId != null,
                    progress = {
                        if (dockTransitions.isEmpty()) {
                            if (selectedId != null) 1f else 0f
                        } else {
                            dockTransitions.values.sumOf { it.progress.value.toDouble() }.toFloat().coerceIn(0f, 1f)
                        }
                    }
                ) {
                    BottomBar(
                        slots = slots,
                        selectedId = selectedId ?: previewDockSelection,
                        onEditSlot = {
                            if (surpriseMenu == null && surpriseSpin == null &&
                                navController.currentBackStackEntry?.dockSelection(slots) != null && it in slots.indices) {
                                editingPosition = it
                            }
                        },
                        modifier = Modifier.windowInsetsPadding(
                            systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                        ),
                        onModeClick = {
                            if (surpriseMenu == null && surpriseSpin == null &&
                                navController.currentBackStackEntry?.dockSelection(slots) != null) openTab(it)
                        },
                        onModesClick = {
                            val currentSelection = navController.currentBackStackEntry?.dockSelection(slots)
                            if (surpriseMenu == null && surpriseSpin == null &&
                                currentSelection != null && currentSelection != ModeCatalog.MODES_ID) {
                                navController.popBackStack<Routes.HomeModes>(inclusive = false, saveState = true)
                            }
                        },
                        modesGesture = surpriseGesture,
                        onModesPositioned = { dockAnchor = it }
                    )
                }
            },
        ) { dockPadding ->
            val frame = rememberUpdatedState<DestinationFrame>({ entry, animationScope, content ->
                val entryDockSelection = entry.dockSelection(slots)
                animationScope.TrackDockTransition(entry.id, entryDockSelection, dockTransitions)
                if (entry.destination.hasRoute<Routes.TarotHistory>() || entry.destination.hasRoute<Routes.OracleHistory>()) {
                    // This destination owns its own scaffold and contextual top bar.
                    content(dockPadding)
                } else {
                    val topBarState = destinationTopBarState(
                        entry = entry,
                        navController = navController,
                        factory = factory,
                        isSurpriseActive = { currentSurpriseActive() }
                    )
                    val entryHasDock = entryDockSelection != null
                    Scaffold(
                        modifier = Modifier.navigationSharedContainer(
                            entry.sharedContainerKey().takeUnless { entry.id == surpriseDestinationId }
                        ).fillMaxSize(),
                        topBar = { TopBar(state = topBarState) }
                    ) { innerPadding ->
                        val padding = object : PaddingValues by innerPadding {
                            override fun calculateBottomPadding() =
                                if (entryHasDock) dockPadding.calculateBottomPadding()
                                else innerPadding.calculateBottomPadding()
                        }
                        content(padding)
                    }
                }
            })
            SharedTransitionLayout(modifier = Modifier.fillMaxSize().clipToBounds()) {
                CompositionLocalProvider(LocalNavigationSharedScope provides this) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HomeModes,
                        modifier = Modifier.fillMaxSize().clipToBounds(),
                        enterTransition = {
                            if (targetState.id == surpriseDestinationId) surpriseNavigationEnter()
                            else navigationEnter(isPop = false)
                        },
                        exitTransition = {
                            if (targetState.id == surpriseDestinationId) surpriseNavigationExit()
                            else navigationExit(isPop = false)
                        },
                        popEnterTransition = { navigationEnter(isPop = true) },
                        popExitTransition = { navigationExit(isPop = true) },
                        predictivePopEnterTransition = { _ -> navigationEnter(isPop = true) },
                        predictivePopExitTransition = { _ -> navigationExit(isPop = true) }
                    ) {
                        screen<Routes.HomeRandomize>(frame) { backStackEntry, paddingValues ->
                            val viewModel: RandomizeViewModel =
                                viewModel(viewModelStoreOwner = backStackEntry, factory = factory)
                            HomeRandomizeViewRoute(
                                viewModel = viewModel,
                                onNavigateToActive = { itemID ->
                                    val now = AndroidMonotonicClock.nowMillis()
                                    if (!currentSurpriseActive() && navController.currentBackStackEntry?.id == backStackEntry.id &&
                                        now - lastRandomizeNavTime >= 800L
                                    ) {
                                        lastRandomizeNavTime = now
                                        navController.navigate(Routes.Randomize(itemID)) {
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                onEditList = { listId ->
                                    if (!currentSurpriseActive() && navController.currentBackStackEntry?.id == backStackEntry.id) {
                                        navController.navigate(Routes.ListEdit(listId))
                                    }
                                },
                                modifier = paddingValues.scrollingModifier(),
                                bottomContentPadding = paddingValues.calculateBottomPadding()
                            )
                        }
                        screen<Routes.Randomize>(frame) { backStackEntry, paddingValues ->
                            val itemID = backStackEntry.toRoute<Routes.Randomize>().itemID
                            val viewModel: RandomizeViewModel =
                                viewModel(viewModelStoreOwner = backStackEntry, factory = factory)
                            RandomizeViewRoute(
                                itemID = itemID,
                                viewModel = viewModel,
                                soundEnabled = soundEnabled,
                                modifier = paddingValues.viewportWithoutBottom()
                            )
                        }
                        screen<Routes.HomeShuffle>(frame) { entry, paddingValues ->
                            val viewModel: RandomizeViewModel =
                                viewModel(factory = factory)
                            HomeShuffleViewRoute(
                                viewModel = viewModel,
                                soundEnabled = soundEnabled,
                                onEditList = { listId ->
                                    if (!currentSurpriseActive() && navController.currentBackStackEntry?.id == entry.id) {
                                        navController.navigate(Routes.ListEdit(listId))
                                    }
                                },
                                modifier = paddingValues.scrollingModifier(),
                                bottomContentPadding = paddingValues.calculateBottomPadding()
                            )
                        }
                        screen<Routes.ListCreate>(frame) { entry, paddingValues ->
                            val viewModel: ListEditorViewModel = viewModel(viewModelStoreOwner = entry, factory = factory)
                            ListEditorRoute(
                                listId = null,
                                viewModel = viewModel,
                                onSaved = { if (navController.currentBackStackEntry?.id == entry.id) navController.popBackStack() },
                                onDeleted = { if (navController.currentBackStackEntry?.id == entry.id) navController.popBackStack() },
                                onDiscarded = { if (navController.currentBackStackEntry?.id == entry.id) navController.popBackStack() },
                                modifier = Modifier.padding(paddingValues)
                            )
                        }
                        screen<Routes.ListEdit>(frame) { backStackEntry, paddingValues ->
                            val listId = backStackEntry.toRoute<Routes.ListEdit>().listId
                            val viewModel: ListEditorViewModel = viewModel(viewModelStoreOwner = backStackEntry, factory = factory)
                            ListEditorRoute(
                                listId = listId,
                                viewModel = viewModel,
                                onSaved = { if (navController.currentBackStackEntry?.id == backStackEntry.id) navController.popBackStack() },
                                onDeleted = {
                                    if (navController.currentBackStackEntry?.id == backStackEntry.id &&
                                        !navController.popBackStack<Routes.Randomize>(inclusive = true)
                                    ) {
                                        navController.popBackStack()
                                    }
                                },
                                onDiscarded = { if (navController.currentBackStackEntry?.id == backStackEntry.id) navController.popBackStack() },
                                modifier = Modifier.padding(paddingValues)
                            )
                        }
                        screen<Routes.HomeFingers>(frame) { _, paddingValues ->
                            val viewModel: FingersViewModel = viewModel(factory = factory)
                            FingersRoute(
                                viewModel = viewModel,
                                soundEnabled = soundEnabled,
                                fingersVoiceEnabled = fingersVoiceEnabled,
                                speechRate = speechRate,
                                modifier = Modifier.padding(paddingValues).consumeWindowInsets(paddingValues)
                            )
                        }
                        screen<Routes.HomeModes>(frame) { entry, paddingValues ->
                            val viewModel: ModesHubViewModel = viewModel(factory = factory)
                            val stats by viewModel.stats.collectAsStateWithLifecycle()
                            ModesHubRoute(
                                stats = stats,
                                onModeSelected = { selectedMode ->
                                    if (!currentSurpriseActive() && navController.currentBackStackEntry?.id == entry.id) {
                                        navController.navigate(selectedMode.route(Origin.CATALOG))
                                    }
                                },
                                modifier = paddingValues.scrollingModifier(),
                                bottomContentPadding = paddingValues.calculateBottomPadding()
                            )
                        }
                        screen<Routes.SettingsHub>(frame) { entry, paddingValues ->
                            val viewModel: SettingsHubViewModel = viewModel(factory = factory)
                            SettingsHubRoute(
                                viewModel = viewModel,
                                soundEnabled = soundEnabled,
                                onSoundToggle = onSoundToggle,
                                rouletteResetOnEnter = rouletteResetOnEnter,
                                onRouletteResetOnEnterToggle = onRouletteResetOnEnterToggle,
                                onOpenAiSettings = {
                                    if (navController.currentBackStackEntry?.id == entry.id) navController.navigate(Routes.AiSettings)
                                },
                                onOpenVisibility = {
                                    if (navController.currentBackStackEntry?.id == entry.id) navController.navigate(Routes.SettingsVisibility)
                                },
                                onOpenAppearance = {
                                    if (navController.currentBackStackEntry?.id == entry.id) navController.navigate(Routes.SettingsAppearance)
                                },
                                onOpenPrivacy = {
                                    if (navController.currentBackStackEntry?.id == entry.id) navController.navigate(Routes.SettingsPrivacy)
                                },
                                onOpenVoice = {
                                    if (navController.currentBackStackEntry?.id == entry.id) navController.navigate(Routes.SettingsVoice)
                                },
                                onOpenNavigation = {
                                    if (navController.currentBackStackEntry?.id == entry.id) navController.navigate(Routes.SettingsNavigation)
                                },
                                startupScreen = navigationPreferences.startupScreen,
                                onSetStartupScreen = onSetStartupScreen,
                                modifier = Modifier.padding(paddingValues)
                            )
                        }
                        screen<Routes.SettingsVisibility>(frame) { _, paddingValues ->
                            val viewModel: SettingsHubViewModel = viewModel(factory = factory)
                            VisibilitySettingsRoute(viewModel, onEdit = { navController.navigate(Routes.ListEdit(it)) },
                                modifier = Modifier.padding(paddingValues))
                        }
                        screen<Routes.SettingsNavigation>(frame) { entry, paddingValues ->
                            NavigationSettingsScreen(
                                slots = slots,
                                onEditSlot = {
                                    if (navController.currentBackStackEntry?.id == entry.id && it in slots.indices) {
                                        editingPosition = it
                                    }
                                },
                                onReset = onResetNavigationShortcuts,
                                modifier = Modifier.padding(paddingValues)
                            )
                        }
                        screen<Routes.SettingsVoice>(frame) { _, paddingValues ->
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
                        screen<Routes.SettingsAppearance>(frame) { _, paddingValues ->
                            AppearanceSettingsScreen(
                                themeMode = themeMode,
                                onThemeModeChange = onThemeModeChange,
                                palette = themePalette,
                                onPaletteChange = onThemePaletteChange,
                                modifier = Modifier.padding(paddingValues)
                            )
                        }
                        screen<Routes.SettingsPrivacy>(frame) { _, paddingValues ->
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
                        screen<Routes.AiSettings>(frame) { _, paddingValues ->
                            val viewModel: AiSettingsViewModel = viewModel(factory = factory)
                            AiSettingsRoute(
                                viewModel = viewModel,
                                modifier = Modifier.padding(paddingValues)
                            )
                        }
                        screen<Routes.Oracle>(frame) { _, paddingValues ->
                            val viewModel: OracleViewModel = viewModel(factory = factory)
                            OracleRoute(
                                viewModel = viewModel,
                                speechRate = speechRate,
                                autoTtsEnabled = autoTtsEnabled,
                                modifier = paddingValues.scrollingModifier(),
                                bottomContentPadding = paddingValues.calculateBottomPadding()
                            )
                        }
                        screen<Routes.OracleHistory>(frame) { entry, _ ->
                            val viewModel: OracleHistoryViewModel = viewModel(factory = factory)
                            OracleHistoryRoute(
                                viewModel = viewModel,
                                historyLocked = currentHistoryProtection && revealedHistoryEntryId != entry.id,
                                onHistoryRevealed = { revealedHistoryEntryId = entry.id },
                                onHistorySessionEnded = {
                                    if (revealedHistoryEntryId == entry.id) revealedHistoryEntryId = null
                                },
                                onBack = { if (navController.currentBackStackEntry?.id == entry.id) navController.popBackStack() }
                            )
                        }
                        screen<Routes.TarotHistory>(frame) { entry, _ ->
                            val viewModel: TarotHistoryViewModel = viewModel(factory = factory)
                            TarotHistoryRoute(
                                viewModel = viewModel,
                                protectHistory = currentHistoryProtection,
                                onBack = { if (navController.currentBackStackEntry?.id == entry.id) navController.popBackStack() }
                            )
                        }
                        screen<Routes.Tarot>(frame) { _, paddingValues ->
                            val viewModel: TarotViewModel = viewModel(factory = factory)
                            TarotRoute(
                                viewModel = viewModel,
                                soundEnabled = soundEnabled,
                                speechRate = speechRate,
                                autoTtsEnabled = autoTtsEnabled,
                                modifier = paddingValues.scrollingModifier(),
                                bottomContentPadding = paddingValues.calculateBottomPadding()
                            )
                        }
                    }
                }
            }
        }

        Box(Modifier.matchParentSize().windowInsetsPadding(systemBars)) {
            Box(Modifier.fillMaxSize().onGloballyPositioned { coordinates ->
                surpriseBounds = Rect(
                    coordinates.localToRoot(Offset.Zero),
                    Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat())
                )
            }) {
                SurpriseOverlay(
                    bounds = surpriseBounds,
                    menu = surpriseMenu,
                    focused = surpriseFocused,
                    spin = surpriseSpin ?: surpriseHandoff,
                    soundEnabled = soundEnabled,
                    onSelect = {
                        surpriseMenu?.let { startSurprise(it) } ?: false
                    },
                    onEnterWinner = { completed ->
                        val current = navController.currentBackStackEntry
                        val winner = ModeCatalog.find(completed.draw.winnerId)
                        val canNavigate = surpriseSpin === completed && winner != null &&
                            current != null && current.id == navBackStackEntry?.id &&
                            current.dockSelection(slots) != null &&
                            lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                        if (surpriseSpin === completed) cancelSurprise()
                        if (canNavigate) {
                            surpriseHandoff = completed
                            navController.navigate(winner.route(Origin.CATALOG))
                            surpriseDestinationId = navController.currentBackStackEntry?.id
                            true
                        } else {
                            false
                        }
                    },
                    onHandoffFinished = { completed ->
                        if (surpriseHandoff === completed) surpriseHandoff = null
                    }
                )
            }
        }
    }
    BackHandler(enabled = surpriseMenu != null || surpriseSpin != null) {
        haptics.performHapticFeedback(HapticFeedbackType.Reject)
        cancelSurprise()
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

internal fun NavBackStackEntry.catalogMode(): ModeEntry? =
    ModeCatalog.entries.firstOrNull { destination.hasRoute(it.route(Origin.TAB)::class) }

internal fun NavBackStackEntry.modeOrigin(mode: ModeEntry): Origin =
    toRoute<Routes.Mode>(mode.route(Origin.TAB)::class).origin

private typealias DestinationFrame = @Composable (
    NavBackStackEntry, AnimatedVisibilityScope, @Composable (PaddingValues) -> Unit
) -> Unit

private inline fun <reified T : Any> NavGraphBuilder.screen(
    frame: State<DestinationFrame>,
    crossinline content: @Composable (NavBackStackEntry, PaddingValues) -> Unit
) {
    composable<T> { entry ->
        CompositionLocalProvider(LocalNavigationSharedDestination provides SharedDestination(entry, this)) {
            frame.value(entry, this) { padding -> content(entry, padding) }
        }
    }
}

private fun NavBackStackEntry.dockSelection(slots: List<String?>): String? {
    if (destination.hasRoute<Routes.HomeModes>()) return ModeCatalog.MODES_ID
    val mode = catalogMode() ?: return null
    return mode.id.takeIf { it in slots && modeOrigin(mode) == Origin.TAB }
}

@Composable
private fun PaddingValues.viewportWithoutBottom(): Modifier {
    val direction = LocalLayoutDirection.current
    return Modifier.padding(
        start = calculateStartPadding(direction),
        top = calculateTopPadding(),
        end = calculateEndPadding(direction)
    )
}

@Composable
private fun PaddingValues.scrollingModifier(): Modifier =
    viewportWithoutBottom().consumeWindowInsets(this)

@Composable
private fun destinationTopBarState(
    entry: NavBackStackEntry,
    navController: NavHostController,
    factory: ViewModelProvider.Factory,
    isSurpriseActive: () -> Boolean
): TopBarState {
    val destination = entry.destination
    val isTab = entry.catalogMode()?.let { entry.modeOrigin(it) == Origin.TAB } == true
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val randomizeList = if (destination.hasRoute<Routes.Randomize>()) {
        val randomizeViewModel: RandomizeViewModel =
            viewModel(viewModelStoreOwner = entry, factory = factory)
        val itemList by randomizeViewModel.currentItemList.collectAsStateWithLifecycle()
        itemList
    } else {
        null
    }
    val editor = if (destination.hasRoute<Routes.ListCreate>() || destination.hasRoute<Routes.ListEdit>()) {
        viewModel<ListEditorViewModel>(viewModelStoreOwner = entry, factory = factory)
    } else null
    val editorState = if (editor != null) editor.uiState.collectAsStateWithLifecycle().value else null
    val editorAiAction = editor?.let { vm ->
        TopBarAction(Icons.Filled.AutoAwesome, R.string.list_ai_action,
            enabled = editorState?.let { !it.isLoading && !it.isSaving && !it.notFound && it.aiSheet == null } == true,
            onClick = vm::openAiSheet)
    }
    return remember(destination, randomizeList, navController, backDispatcher, isTab, entry.id, editorAiAction, isSurpriseActive) {
        val state = when {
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

            destination.hasRoute<Routes.SettingsVisibility>() -> TopBarState(
                titleRes = R.string.settings_visibility_title,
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
                onBackClick = { backDispatcher?.onBackPressed() },
                actions = listOfNotNull(editorAiAction)
            )

            destination.hasRoute<Routes.ListEdit>() -> TopBarState(
                titleRes = R.string.list_editor_edit_title,
                showBackButton = true,
                onBackClick = { backDispatcher?.onBackPressed() },
                actions = listOfNotNull(editorAiAction)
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
        state.copy(
            onBackClick = {
                if (!isSurpriseActive() && navController.currentBackStackEntry?.id == entry.id) state.onBackClick()
            },
            actions = state.actions.map { action ->
                action.copy(onClick = {
                    if (!isSurpriseActive() && navController.currentBackStackEntry?.id == entry.id) action.onClick()
                })
            }
        )
    }
}
