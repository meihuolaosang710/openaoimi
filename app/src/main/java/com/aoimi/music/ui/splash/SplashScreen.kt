@file:Suppress("FunctionName")

package com.aoimi.music.ui.splash

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.aoimi.music.core.res.R
import com.aoimi.music.data.datastore.prefs.SettingsKeys
import com.aoimi.music.data.datastore.prefs.SettingsRepository
import com.aoimi.music.data.rlite.RliteApi
import io.github.suqi8.coui.kmp.basic.Text
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.Color as ComposeColor

@Composable
fun SplashScreen(onSplashFinished: () -> Unit) {
    val context = LocalContext.current
    val initialHasSplash =
        remember {
            com.aoimi.music.data.repository.SplashManager
                .hasLocalSplash(context)
        }
    val isNetworkOnline =
        remember {
            com.aoimi.music.data.repository.SplashManager
                .isNetworkAvailable(context)
        }
    val cacheFile = remember { RliteApi.getSplashCacheFile(context) }

    if (!initialHasSplash && !isNetworkOnline) {
        LaunchedEffect(Unit) {
            onSplashFinished()
        }
        return
    }

    var splashModel by remember {
        mutableStateOf<Any?>(if (initialHasSplash) cacheFile else null)
    }
    var finished by remember { mutableStateOf(false) }

    fun finishSplash() {
        if (!finished) {
            finished = true
            onSplashFinished()
        }
    }

    LaunchedEffect(Unit) {
        com.aoimi.music.data.repository.SplashManager.checkAndPullSplash(context) { newFile ->
            if (splashModel == null && !finished) {
                splashModel = newFile
            }
        }
    }

    LaunchedEffect(initialHasSplash) {
        val targetDuration = if (initialHasSplash) 800L else 280L
        delay(targetDuration)
        finishSplash()
    }

    val isDark = isAppInDarkTheme(context)
    val backgroundColor = if (isDark) ComposeColor(0xFF101216) else ComposeColor(0xFFFAFAFC)
    val titleTextColor = if (isDark) ComposeColor(0xFFF2F3F5) else ComposeColor(0xFF1D2129)
    val subtitleTextColor = if (isDark) ComposeColor(0xFF6E7682) else ComposeColor(0xFF86909C)

    val currentModel = splashModel
    val isOverlay = currentModel != null

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(backgroundColor),
    ) {
        if (isOverlay) {
            SplashPoster(model = currentModel, onSkip = { finishSplash() })
        } else {
            SplashLogo()
        }
        SplashBranding(
            isOverlay = isOverlay,
            titleColor = titleTextColor,
            subtitleColor = subtitleTextColor,
        )
    }
}

@Composable
private fun BoxScope.SplashPoster(
    model: Any,
    onSkip: () -> Unit,
) {
    AsyncImage(
        model = model,
        contentDescription = stringResource(R.string.app_name),
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
    )

    Box(
        modifier =
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.verticalGradient(
                        colors =
                            listOf(
                                ComposeColor.Transparent,
                                ComposeColor.Black.copy(alpha = 0.52f),
                            ),
                    ),
                ),
    )

    Box(
        modifier =
            Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 16.dp, end = 16.dp)
                .clip(CircleShape)
                .background(ComposeColor.Black.copy(alpha = 0.45f))
                .clickable(onClick = onSkip)
                .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Text(
            text = "Skip",
            color = ComposeColor.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun BoxScope.SplashLogo() {
    Box(
        modifier = Modifier.align(Alignment.Center),
        contentAlignment = Alignment.Center,
    ) {
        Image(

            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = stringResource(R.string.app_name),
            modifier =
                Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(22.dp)),
        )
    }
}

@Composable
private fun BoxScope.SplashBranding(
    isOverlay: Boolean,
    titleColor: ComposeColor,
    subtitleColor: ComposeColor,
) {
    val effectiveTitleColor = if (isOverlay) ComposeColor.White else titleColor
    val effectiveSubtitleColor = if (isOverlay) ComposeColor.White.copy(alpha = 0.85f) else subtitleColor

    Column(
        modifier =
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 68.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            color = effectiveTitleColor,
            fontSize = 23.sp,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 4.sp,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "CHILL & MELODY",
            color = effectiveSubtitleColor,
            fontSize = 10.sp,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Normal,
            letterSpacing = 3.sp,
        )
    }
}

@Composable
private fun isAppInDarkTheme(context: Context): Boolean {
    val systemDark = isSystemInDarkTheme()
    val prefs = remember { SettingsRepository.prefs(context) }
    val mode = remember { prefs.getInt(SettingsKeys.Theme.MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM) }
    return when (mode) {
        AppCompatDelegate.MODE_NIGHT_YES -> true
        AppCompatDelegate.MODE_NIGHT_NO -> false
        else -> systemDark
    }
}
