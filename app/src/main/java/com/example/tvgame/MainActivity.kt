package com.example.tvgame

import android.content.ComponentCallbacks2
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.tvgame.audio.KidsAudioManager
import com.example.tvgame.audio.LocalKidsAudioManager
import com.example.tvgame.audio.serena.SerenaAudioPackManager
import com.example.tvgame.voice.LocalVoiceAnswerController
import com.example.tvgame.voice.VoiceAnswerController
import com.example.tvgame.voice.VoiceAnswerSession
import com.example.tvgame.voice.VoiceSearchIntents
import com.example.tvgame.data.DailyCurriculum
import com.example.tvgame.data.DailySessionStep
import com.example.tvgame.data.KidsProgressStore
import com.example.tvgame.game.CategoryHubScreen
import com.example.tvgame.game.ExternalContentStorage
import com.example.tvgame.game.EyeCareRestScreen
import com.example.tvgame.game.FirstLaunchOnboardingScreen
import com.example.tvgame.game.HomeIslandScreen
import com.example.tvgame.game.ProfilePickerScreen
import com.example.tvgame.game.StickerHomeScreen
import com.example.tvgame.plugin.GamePluginRegistry
import com.example.tvgame.plugin.music.MusicIslandRegistrar
import com.example.tvgame.ui.components.DailySessionUiContext
import com.example.tvgame.ui.components.ExternalImageLoader
import com.example.tvgame.ui.components.LocalDailySessionContext
import com.example.tvgame.ui.splash.AppLaunchSplash
import com.example.tvgame.ui.theme.TvKidsEduTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private sealed interface NavRoute {
    data object Home : NavRoute
    data object ProfilePicker : NavRoute
    data class CategoryHub(val categoryId: String) : NavRoute
    data class PlayPlugin(val pluginId: String, val returnCategoryId: String?) : NavRoute
    data class DailyPlaylist(
        val dayNumber: Int,
        val primaryPluginId: String,
        val steps: List<DailySessionStep>,
        val stepIndex: Int
    ) : NavRoute
    data object StickerHome : NavRoute
    data object EyeCareRest : NavRoute
}

class MainActivity : ComponentActivity() {
    private val voiceController = VoiceAnswerController()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureTvWindow()
        consumeVoiceIntent(intent)

        GamePluginRegistry.ensureBuiltInRegistered()
        MusicIslandRegistrar.register()
        val progressStore = KidsProgressStore(this)

        setContent {
            val audioManager = remember { KidsAudioManager(this) }
            DisposableEffect(Unit) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP) {
                        audioManager.pauseAudio()
                    }
                }
                lifecycle.addObserver(observer)
                onDispose {
                    lifecycle.removeObserver(observer)
                    audioManager.release()
                }
            }

            var showLaunchSplash by remember { mutableStateOf(true) }
            var contentPackRevision by remember { mutableIntStateOf(0) }
            LaunchedEffect(Unit) {
                val started = System.currentTimeMillis()
                withContext(Dispatchers.IO) {
                    runCatching { ExternalContentStorage.rebuildAudioIndex(applicationContext) }
                    runCatching { GamePluginRegistry.registerExternalContentPacks(applicationContext) }
                }
                contentPackRevision += 1
                val minSplashMs = 1_600L
                val elapsed = System.currentTimeMillis() - started
                if (elapsed < minSplashMs) delay(minSplashMs - elapsed)
                showLaunchSplash = false
            }

            val progress by progressStore.progress.collectAsState()
            var showOnboarding by remember {
                mutableStateOf(!progressStore.isOnboardingComplete())
            }
            LaunchedEffect(progress.language) {
                audioManager.setLanguage(progress.language)
            }
            LaunchedEffect(progress.language, showOnboarding) {
                if (!showOnboarding) {
                    withContext(Dispatchers.IO) {
                        SerenaAudioPackManager.getInstance(applicationContext)
                            .ensureLanguagePacksSilently(progress.language)
                    }
                }
            }

            var currentRoute by remember { mutableStateOf<NavRoute>(NavRoute.Home) }
            var sessionCompletedLevels by remember { mutableIntStateOf(0) }
            var needsEyeCareBreak by remember { mutableStateOf(false) }

            val categories = remember(progress.language, contentPackRevision) {
                GamePluginRegistry.getCategories(language = progress.language)
            }
            val ageEyeCareLimit = DailyCurriculum.tierForAge(progress.activeProfile.age).dailyStepCount

            Box(modifier = Modifier.fillMaxSize()) {
                TvKidsEduTheme {
                    CompositionLocalProvider(
                        LocalKidsAudioManager provides audioManager,
                        LocalVoiceAnswerController provides voiceController
                    ) {
                    VoiceAnswerSession(
                        controller = voiceController,
                        language = progress.language,
                        audioManager = audioManager,
                        modifier = Modifier.fillMaxSize()
                    ) {
                    if (showOnboarding) {
                        FirstLaunchOnboardingScreen(
                            audioManager = audioManager,
                            splashVisible = showLaunchSplash,
                            onFinished = { language, age ->
                                progressStore.completeFirstLaunch(language, age)
                                audioManager.setLanguage(language)
                                showOnboarding = false
                            }
                        )
                    } else when (val route = currentRoute) {
                        NavRoute.Home -> HomeIslandScreen(
                            categories = categories,
                            progress = progress,
                            audioManager = audioManager,
                            splashVisible = showLaunchSplash,
                            onStartTodayLesson = {
                                val plan = progress.todayLessonPlan()
                                if (plan.steps.isNotEmpty()) {
                                    currentRoute = NavRoute.DailyPlaylist(
                                        dayNumber = plan.dayNumber,
                                        primaryPluginId = plan.todayPluginId,
                                        steps = plan.steps,
                                        stepIndex = plan.nextStepIndex
                                    )
                                }
                            },
                            onSelectCategory = { category ->
                                val plugins = GamePluginRegistry.getPluginsByCategory(
                                    categoryId = category.id,
                                    language = progress.language
                                )
                                currentRoute = if (plugins.size == 1) {
                                    NavRoute.PlayPlugin(plugins.first().id, returnCategoryId = null)
                                } else {
                                    NavRoute.CategoryHub(category.id)
                                }
                            },
                            onOpenStickerHome = { currentRoute = NavRoute.StickerHome },
                            onOpenProfilePicker = { currentRoute = NavRoute.ProfilePicker },
                            onSwitchLanguage = { newLang -> progressStore.setLanguage(newLang) },
                            onExitApp = { finish() }
                        )

                        NavRoute.ProfilePicker -> ProfilePickerScreen(
                            progress = progress,
                            audioManager = audioManager,
                            onSelectProfile = { profile ->
                                progressStore.selectProfile(profile.id)
                                sessionCompletedLevels = 0
                                currentRoute = NavRoute.Home
                            },
                            onSwitchActiveProfileInMap = { profile ->
                                progressStore.selectProfile(profile.id)
                                sessionCompletedLevels = 0
                            },
                            onAddProfile = { avatar, age ->
                                progressStore.addProfile(avatar, age)
                                sessionCompletedLevels = 0
                                currentRoute = NavRoute.Home
                            },
                            onUpdateProfileAge = { profileId, newAge ->
                                progressStore.updateProfileAge(profileId, newAge)
                            },
                            onDeleteProfile = { profileId ->
                                progressStore.deleteProfile(profileId)
                                sessionCompletedLevels = 0
                            },
                            onJumpAndPlayDay = { dayNumber ->
                                val jumpedPlan = progressStore.assignTodayCurriculumDay(dayNumber)
                                sessionCompletedLevels = 0
                                if (jumpedPlan.steps.isNotEmpty()) {
                                    currentRoute = NavRoute.DailyPlaylist(
                                        dayNumber = jumpedPlan.dayNumber,
                                        primaryPluginId = jumpedPlan.todayPluginId,
                                        steps = jumpedPlan.steps,
                                        stepIndex = 0
                                    )
                                }
                            },
                            onPinDayForToday = { dayNumber ->
                                progressStore.assignTodayCurriculumDay(dayNumber)
                                currentRoute = NavRoute.Home
                            },
                            onBack = { currentRoute = NavRoute.Home }
                        )

                        is NavRoute.CategoryHub -> {
                            val category = GamePluginRegistry.getCategory(route.categoryId)
                            val childAge = progress.activeProfile.age
                            val curatedPlugins = remember(route.categoryId, childAge, progress.language, contentPackRevision) {
                                GamePluginRegistry.getCuratedHubPlugins(
                                    categoryId = route.categoryId,
                                    childAge = childAge
                                )
                            }
                            val allPlugins = remember(route.categoryId, childAge, progress.language, contentPackRevision) {
                                GamePluginRegistry.getAllHubPluginsOrdered(
                                    categoryId = route.categoryId,
                                    childAge = childAge
                                )
                            }
                            if (category != null) {
                                CategoryHubScreen(
                                    category = category,
                                    plugins = curatedPlugins,
                                    allPlugins = allPlugins,
                                    progress = progress,
                                    audioManager = audioManager,
                                    onSelectPlugin = { plugin ->
                                        currentRoute = NavRoute.PlayPlugin(plugin.id, returnCategoryId = category.id)
                                    },
                                    onBackToHome = { currentRoute = NavRoute.Home }
                                )
                            } else {
                                currentRoute = NavRoute.Home
                            }
                        }

                        is NavRoute.DailyPlaylist -> {
                            val step = route.steps.getOrNull(route.stepIndex)
                            val plugin = step?.let { GamePluginRegistry.getPlugin(it.pluginId) }
                            val primaryPlugin = GamePluginRegistry.getPlugin(route.primaryPluginId)
                            val nextStep = route.steps.getOrNull(route.stepIndex + 1)
                            val nextPlugin = nextStep?.let { GamePluginRegistry.getPlugin(it.pluginId) }

                            if (step != null && plugin != null) {
                                key(route.stepIndex, step.pluginId) {
                                    var stepCompleted by remember { mutableStateOf(false) }
                                    val uiCtx = remember(
                                        route.dayNumber,
                                        route.stepIndex,
                                        route.steps.size,
                                        step,
                                        primaryPlugin?.id,
                                        plugin.id,
                                        nextStep,
                                        nextPlugin?.id
                                    ) {
                                        DailySessionUiContext(
                                            dayNumber = route.dayNumber,
                                            stepNumber = route.stepIndex + 1,
                                            totalSteps = route.steps.size,
                                            role = step.role,
                                            quickReview = step.quickReview,
                                            primaryRewardSticker = primaryPlugin?.rewardSticker ?: plugin.rewardSticker,
                                            nextStepRole = nextStep?.role,
                                            nextStepTitle = nextPlugin?.title,
                                            nextStepIcon = if (nextPlugin != null) {
                                                { mod -> nextPlugin.Icon(modifier = mod) }
                                            } else {
                                                null
                                            }
                                        )
                                    }
                                    CompositionLocalProvider(LocalDailySessionContext provides uiCtx) {
                                        plugin.Content(
                                            language = progress.language,
                                            audioManager = audioManager,
                                            onLevelCompleted = { stars ->
                                                stepCompleted = true
                                                val isLastStep = route.stepIndex == route.steps.lastIndex
                                                val stickers = buildSet {
                                                    add(plugin.rewardSticker)
                                                    if (isLastStep && primaryPlugin != null) {
                                                        add(primaryPlugin.rewardSticker)
                                                    }
                                                }
                                                progressStore.recordDailyStepComplete(
                                                    primaryPluginId = route.primaryPluginId,
                                                    completedStepsCount = route.stepIndex + 1,
                                                    stepPluginId = plugin.id,
                                                    stickersToUnlock = stickers,
                                                    starsEarned = stars
                                                )
                                                sessionCompletedLevels += 1
                                                if (isLastStep || sessionCompletedLevels >= ageEyeCareLimit) {
                                                    needsEyeCareBreak = true
                                                }
                                            },
                                            onExitToParent = {
                                                currentRoute = when {
                                                    stepCompleted && route.stepIndex + 1 < route.steps.size -> {
                                                        route.copy(stepIndex = route.stepIndex + 1)
                                                    }
                                                    stepCompleted && needsEyeCareBreak -> NavRoute.EyeCareRest
                                                    else -> NavRoute.Home
                                                }
                                            }
                                        )
                                    }
                                }
                            } else {
                                currentRoute = NavRoute.Home
                            }
                        }

                        is NavRoute.PlayPlugin -> {
                            val plugin = GamePluginRegistry.getPlugin(route.pluginId)
                            if (plugin != null) {
                                plugin.Content(
                                    language = progress.language,
                                    audioManager = audioManager,
                                    onLevelCompleted = { stars ->
                                        progressStore.recordPluginComplete(plugin.id, plugin.rewardSticker, stars)
                                        sessionCompletedLevels += 1
                                        if (sessionCompletedLevels >= ageEyeCareLimit) {
                                            needsEyeCareBreak = true
                                        }
                                    },
                                    onExitToParent = {
                                        currentRoute = when {
                                            needsEyeCareBreak -> NavRoute.EyeCareRest
                                            route.returnCategoryId != null -> NavRoute.CategoryHub(route.returnCategoryId)
                                            else -> NavRoute.Home
                                        }
                                    }
                                )
                            } else {
                                currentRoute = NavRoute.Home
                            }
                        }

                        NavRoute.StickerHome -> StickerHomeScreen(
                            progress = progress,
                            audioManager = audioManager,
                            onBackToHome = { currentRoute = NavRoute.Home }
                        )

                        NavRoute.EyeCareRest -> EyeCareRestScreen(
                            language = progress.language,
                            audioManager = audioManager,
                            onUnlocked = {
                                sessionCompletedLevels = 0
                                needsEyeCareBreak = false
                                currentRoute = NavRoute.Home
                            }
                        )
                    }
                    }
                    }
                    AppLaunchSplash(visible = showLaunchSplash)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeVoiceIntent(intent)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (voiceController.handleKeyEvent(event)) return true
        return super.dispatchKeyEvent(event)
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
        ) {
            ExternalImageLoader.clearCache()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBarsImmersive()
        }
    }

    private fun configureTvWindow() {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val lp = window.attributes
            lp.layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            window.attributes = lp
        }
        hideSystemBarsImmersive()
    }

    private fun consumeVoiceIntent(intent: Intent?) {
        val query = VoiceSearchIntents.extractQuery(intent) ?: return
        voiceController.submitTranscripts(listOf(query), isFinal = true)
    }

    private fun hideSystemBarsImmersive() {
        runCatching {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}
