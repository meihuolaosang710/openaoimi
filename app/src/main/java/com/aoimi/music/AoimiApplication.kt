package com.aoimi.music

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.appcompat.app.AppCompatDelegate
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.imageLoader
import com.aoimi.music.core.image.ImageLoaderFactory
import com.aoimi.music.data.datastore.perf.PerfConfigManager
import com.aoimi.music.data.datastore.prefs.SettingsKeys
import com.aoimi.music.data.datastore.prefs.SettingsRepository
import com.aoimi.music.data.rlite.SecondRouter
import com.aoimi.music.engine.PlaybackForegroundService
import com.aoimi.music.log.LogConfig
import com.aoimi.music.player.api.ForegroundServiceBridge
import com.aoimi.music.player.api.ForegroundServiceBridgeHolder
import com.aoimi.music.trace.AppForegroundState
import com.aoimi.music.trace.TraceLog
import com.aoimi.music.ui.theme.ThemeMode
import com.aoimi.music.ui.theme.ThemeModeProvider
import com.aoimi.music.ui.theme.ThemeModeProviderHolder
import kotlinx.coroutines.launch

class AoimiApplication :
    Application(),
    SingletonImageLoader.Factory {

    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoaderFactory.create(context)

    override fun onCreate() {
        com.aoimi.music.trace.AppStartupTracker
            .onAppCreateStart()
        super.onCreate()
        installDiagnostics()
        warmUpNativeLibraries()
        installThirdPartySdks()
        bindPlaybackFacades()
        applyThemeMode()
        registerForegroundTracking()
        com.aoimi.music.trace.AppStartupTracker
            .onAppCreateEnd()
    }

    private fun installDiagnostics() {

        LogConfig.install(
            (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0,
        )
        TraceLog.install(this)
        PerfConfigManager.init(this)
    }

    private fun warmUpNativeLibraries() {
        com.aoimi.music.playback.MusicPlayerEngine
            .init(this)
    }

    private fun installThirdPartySdks() {

        if (SecondRouter.isEnabled) {
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                runCatching { SecondRouter.refresh(applicationContext) }
            }
        }
    }

    private fun bindPlaybackFacades() {
        
        com.aoimi.music.player.api.CoverBackgroundPreloaderHolder.preloader =
            com.aoimi.music.player.api.CoverBackgroundPreloader { context, url ->
                com.aoimi.music.ui.player.PlayerBackgroundManager
                    .preload(context, url)
            }
        ForegroundServiceBridgeHolder.bridge =
            object : ForegroundServiceBridge {
                override fun ensureStarted() {
                    if (!PlaybackForegroundService.isRunning()) {
                        PlaybackForegroundService.startOrUpdate(this@AoimiApplication)
                    }
                }

                override fun stop() {
                    PlaybackForegroundService.stopService(this@AoimiApplication)
                }
            }
        
        com.aoimi.music.player.api.PlaybackInitializer.install { context ->
            com.aoimi.music.playback.MusicPlayerEngine
                .init(context)
        }
        
        com.aoimi.music.player.api.PlaybackController
            .install(com.aoimi.music.playback.EnginePlaybackDelegate)
    }

    private fun applyThemeMode() {
        val prefs = SettingsRepository.prefs(this)
        ThemeModeProviderHolder.provider =
            ThemeModeProvider { context ->
                SettingsRepository.prefs(context).getInt(SettingsKeys.Theme.MODE, ThemeMode.FOLLOW_SYSTEM)
            }
        val themeMode = prefs.getInt(SettingsKeys.Theme.MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        val appliedMode =
            when (themeMode) {
                AppCompatDelegate.MODE_NIGHT_NO -> AppCompatDelegate.MODE_NIGHT_NO
                AppCompatDelegate.MODE_NIGHT_YES -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        AppCompatDelegate.setDefaultNightMode(appliedMode)
    }

    private fun registerForegroundTracking() {
        registerActivityLifecycleCallbacks(
            object : ActivityLifecycleCallbacks {
                override fun onActivityCreated(
                    activity: Activity,
                    savedInstanceState: Bundle?,
                ) = Unit

                override fun onActivityStarted(activity: Activity) {
                    if (startedActivityCount == 0) {
                        isAppInForegroundState = true
                        AppForegroundState.setForeground(true)
                        notifyAppForegroundChanged(true)
                    }
                    startedActivityCount += 1
                }

                override fun onActivityResumed(activity: Activity) = Unit

                override fun onActivityPaused(activity: Activity) = Unit

                override fun onActivityStopped(activity: Activity) {
                    startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
                    if (startedActivityCount == 0) {
                        isAppInForegroundState = false
                        AppForegroundState.setForeground(false)
                        notifyAppForegroundChanged(false)
                    }
                }

                override fun onActivitySaveInstanceState(
                    activity: Activity,
                    outState: Bundle,
                ) = Unit

                override fun onActivityDestroyed(activity: Activity) = Unit
            },
        )
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_BACKGROUND) {
            runCatching {
                this.imageLoader.memoryCache?.clear()
                com.aoimi.music.ui.player.PlayerBackgroundManager
                    .clear()
            }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        runCatching {
            this.imageLoader.memoryCache?.clear()
            com.aoimi.music.ui.player.PlayerBackgroundManager
                .clear()
        }
    }

    companion object {
        private var startedActivityCount = 0
        private var isAppInForegroundState = false
        private val appForegroundListeners = java.util.concurrent.CopyOnWriteArraySet<(Boolean) -> Unit>()

        fun isAppInForeground(): Boolean = isAppInForegroundState

        fun addAppForegroundListener(listener: (Boolean) -> Unit) {
            appForegroundListeners.add(listener)
        }

        fun removeAppForegroundListener(listener: (Boolean) -> Unit) {
            appForegroundListeners.remove(listener)
        }

        private fun notifyAppForegroundChanged(inForeground: Boolean) {
            appForegroundListeners.toList().forEach { it.invoke(inForeground) }
        }
    }
}
