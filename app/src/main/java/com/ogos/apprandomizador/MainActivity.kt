package com.ogos.apprandomizador

import android.os.Bundle
import android.view.WindowManager.LayoutParams.FLAG_SECURE
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ogos.apprandomizador.core.di.ViewModelFactory
import com.ogos.apprandomizador.core.entropy.AndroidMonotonicClock
import com.ogos.apprandomizador.core.ui.MainViewModel
import com.ogos.apprandomizador.core.ui.navigation.AppNavigation
import com.ogos.apprandomizador.core.ui.theme.AppRandomizadorTheme
import com.ogos.apprandomizador.core.ui.theme.ThemeMode

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(FLAG_SECURE)
        enableEdgeToEdge()
        setContent {
            val app = application as RandomApplication
            val factory = remember {
                ViewModelFactory(
                    repository = app.container.repository,
                    appSettings = app.container.dataStoreManager,
                    rouletteSettings = app.container.dataStoreManager,
                    defaultInitialization = app.container.defaultInitialization,
                    entropySource = app.container.entropySource,
                    oracleRepository = app.container.oracleRepository,
                    aiSettingsRepository = app.container.aiSettingsRepository,
                    aiReadingService = app.container.aiReadingService,
                    aiClient = app.container.llmClient,
                    oracleAiService = app.container.oracleAiService,
                    oracleHistoryRepository = app.container.oracleHistoryRepository,
                    tarotHistoryRepository = app.container.tarotHistoryRepository,
                    tarotFallbackSummary = getString(R.string.tarot_reading_fallback_summary),
                    monotonicClock = AndroidMonotonicClock,
                    wallClock = app.container.wallClock
                )
            }
            val mainViewModel: MainViewModel = viewModel(factory = factory)
            val isReady by mainViewModel.isReady.collectAsStateWithLifecycle()
            val themePalette by mainViewModel.themePalette.collectAsStateWithLifecycle()
            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
            val soundEnabled by mainViewModel.soundEnabled.collectAsStateWithLifecycle()
            val fingersVoiceEnabled by mainViewModel.fingersVoiceEnabled.collectAsStateWithLifecycle()
            val speechRate by mainViewModel.speechRate.collectAsStateWithLifecycle()
            val autoTtsEnabled by mainViewModel.autoTtsEnabled.collectAsStateWithLifecycle()
            val rouletteResetOnEnter by mainViewModel.rouletteResetOnEnter.collectAsStateWithLifecycle()
            val historyProtection by mainViewModel.historyProtection.collectAsStateWithLifecycle()
            val protectHistory = historyProtection
            val navigationPreferences = mainViewModel.navigationPreferences.collectAsStateWithLifecycle().value
            SideEffect {
                if (protectHistory == false) window.clearFlags(FLAG_SECURE)
                else window.addFlags(FLAG_SECURE)
            }
            val resolvedThemeMode = themeMode ?: ThemeMode.SYSTEM

            AppRandomizadorTheme(themeMode = resolvedThemeMode, palette = themePalette) {
                if (isReady && themeMode != null && protectHistory != null && navigationPreferences != null) {
                    AppNavigation(
                        factory = factory,
                        navigationPreferences = navigationPreferences,
                        onSetNavigationShortcut = mainViewModel::setNavigationShortcut,
                        onResetNavigationShortcuts = mainViewModel::resetNavigationShortcuts,
                        onSetStartupScreen = mainViewModel::setStartupScreen,
                        themeMode = resolvedThemeMode,
                        onThemeModeChange = mainViewModel::setThemeMode,
                        themePalette = themePalette,
                        onThemePaletteChange = mainViewModel::setThemePalette,
                        soundEnabled = soundEnabled,
                        onSoundToggle = mainViewModel::setSoundEnabled,
                        fingersVoiceEnabled = fingersVoiceEnabled,
                        onFingersVoiceToggle = mainViewModel::setFingersVoiceEnabled,
                        speechRate = speechRate,
                        onSpeechRateChange = mainViewModel::setSpeechRate,
                        autoTtsEnabled = autoTtsEnabled,
                        onAutoTtsToggle = mainViewModel::setAutoTtsEnabled,
                        rouletteResetOnEnter = rouletteResetOnEnter,
                        onRouletteResetOnEnterToggle = mainViewModel::setRouletteResetOnEnter,
                        protectHistory = protectHistory,
                        onHistoryProtectionChange = mainViewModel::setHistoryProtection
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}
