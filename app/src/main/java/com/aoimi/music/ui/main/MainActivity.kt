package com.aoimi.music.ui.main

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.aoimi.music.data.download.DownloadRepository
import com.aoimi.music.player.api.NativeRuntime
import com.aoimi.music.player.api.PlaybackInitializer
import com.aoimi.music.ui.rlite.RliteCardDialogHost
import com.aoimi.music.ui.rlite.RliteUiController
import com.aoimi.music.ui.theme.AoimiTheme
import com.aoimi.music.ui.theme.ThemeManager
import io.github.suqi8.coui.kmp.basic.Scaffold
import androidx.compose.ui.graphics.Color as ComposeColor

class MainActivity : AppCompatActivity() {
    
    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        com.aoimi.music.trace.AppStartupTracker
            .onMainActivityCreated()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            window.navigationBarColor = Color.TRANSPARENT
        }
        
        ThemeManager.setupTransparentSystemBars(this)
        com.aoimi.music.trace.AppStartupTracker
            .attachMainFirstDrawListener(window)

        NativeRuntime.ensure()
        PlaybackInitializer.ensure(this)
        DownloadRepository.init(this)

        setContent {
            AoimiTheme {

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = ComposeColor.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                ) {
                    MainScreen()
                    
                    com.aoimi.music.permission
                        .AoimiPermissionHost()

                    RliteCardDialogHost()
                }
            }
        }
        com.aoimi.music.trace.AppStartupTracker
            .onMainSetContentCompleted()

        RliteUiController.register(this)
        RliteUiController.runStartup(this)
    }
}
