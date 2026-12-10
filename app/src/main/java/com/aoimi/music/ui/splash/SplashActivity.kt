package com.aoimi.music.ui.splash

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import com.aoimi.music.ui.main.MainActivity
import com.aoimi.music.ui.theme.AoimiTheme
import com.aoimi.music.ui.theme.ThemeManager

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        com.aoimi.music.trace.AppStartupTracker
            .onSplashActivityCreated()
        super.onCreate(savedInstanceState)
        
        ThemeManager.setupTransparentSystemBars(this)
        com.aoimi.music.trace.AppStartupTracker
            .attachSplashFirstDrawListener(window)
        com.aoimi.music.playback.AppPreloader
            .preload(this)

        if (!com.aoimi.music.data.repository.SplashManager
                .hasLocalSplash(this) &&
            !com.aoimi.music.data.repository.SplashManager
                .isNetworkAvailable(this)
        ) {
            com.aoimi.music.trace.AppStartupTracker
                .onSplashFinished()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        setContent {
            AoimiTheme {
                SplashScreen {
                    com.aoimi.music.trace.AppStartupTracker
                        .onSplashFinished()
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                }
            }
        }
    }
}
