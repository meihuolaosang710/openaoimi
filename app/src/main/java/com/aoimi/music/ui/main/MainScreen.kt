@file:Suppress("FunctionName", "ktlint:standard:no-wildcard-imports")

package com.aoimi.music.ui.main

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aoimi.music.permission.PermissionManager
import com.aoimi.music.player.ui.PlayerViewModel
import com.aoimi.music.ui.components.AoimiBackHandler
import com.aoimi.music.ui.components.LocalBlurEnabled
import com.aoimi.music.ui.components.LocalTabActive
import com.aoimi.music.ui.download.DownloadScreen
import com.aoimi.music.ui.playlist.PlaylistScreen
import com.aoimi.music.ui.playlist.PlaylistViewModel
import com.aoimi.music.ui.profile.ProfileScreen
import com.aoimi.music.ui.recognize.RecognizeController
import com.aoimi.music.ui.recognize.RecognizePage
import com.aoimi.music.ui.search.SearchScreen
import com.aoimi.music.ui.settings.SettingsScreen
import com.aoimi.music.ui.theme.ApplyMainThemeColors
import io.github.suqi8.coui.kmp.basic.NavigationBar
import io.github.suqi8.coui.kmp.basic.NavigationBarItem
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.*
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Color as ComposeColor

private const val TAB_COUNT = 4

private data class MainTab(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val content: @Composable () -> Unit,
)

private fun tabs(
    playerViewModel: PlayerViewModel,
    playlistViewModel: PlaylistViewModel,
    pagerState: PagerState,
    scope: CoroutineScope,
): List<MainTab> =
    listOf(
        MainTab("Home", COUIIcons.Home) { SearchScreen(playerViewModel = playerViewModel) },
        MainTab("Playlists", COUIIcons.Playlist) { PlaylistScreen(playerViewModel, playlistViewModel) },
        MainTab("Downloads", COUIIcons.Download) { DownloadScreen() },
        MainTab("Profile", COUIIcons.ContactsCircle) {
            ProfileScreen(
                onNavigateTab = { index ->
                    scope.launch { pagerState.animateScrollToPage(index) }
                },
                onOpenPlaylist = { playlistId ->
                    playlistViewModel.openPlaylistById(playlistId)
                    scope.launch { pagerState.animateScrollToPage(1) }
                },
                settingsContent = { onBack ->
                    SettingsScreen(onBack = onBack)
                },
            )
        },
    )

@Composable
fun MainScreen(playerViewModel: PlayerViewModel = viewModel()) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { TAB_COUNT }, initialPage = 0)
    
    val playlistViewModel: PlaylistViewModel = viewModel()
    val tabList =
        remember(playerViewModel, playlistViewModel, pagerState, scope) {
            tabs(playerViewModel, playlistViewModel, pagerState, scope)
        }
    val selectedTab by remember { derivedStateOf { pagerState.currentPage } }

    SideEffect {
        com.aoimi.music.trace.AppStartupTracker
            .onMainScreenFirstComposed()
    }

    ApplyMainThemeColors(activity)

    val recognizeVisible by RecognizeController.overlayVisible.collectAsStateWithLifecycle()

    val bottomContainerColor = COUITheme.colorScheme.background

    val isDarkBackground =
        androidx.core.graphics.ColorUtils
            .calculateLuminance(bottomContainerColor.toArgb()) < 0.5f
    val tabBarColor = if (isDarkBackground) ComposeColor(0xFF121317) else bottomContainerColor

    val topContainerColor = COUITheme.colorScheme.surface

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(bottomContainerColor)
                .imePadding(),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(topContainerColor),
        ) {
            MainPager(
                tabList = tabList,
                pagerState = pagerState,
                recognizeVisible = recognizeVisible,
                playerViewModel = playerViewModel,
            )
        }

        MainBottomBar(
            tabList = tabList,
            selectedTab = selectedTab,
            tabBarColor = tabBarColor,
            playerViewModel = playerViewModel,
            onSelect = { index ->

                if (pagerState.currentPage != index) {
                    scope.launch { pagerState.animateScrollToPage(index) }
                }
            },
        )
    }

    StartupPermissionRequest(context = context, activity = activity)
}

@Composable
private fun MainPager(
    tabList: List<MainTab>,
    pagerState: PagerState,
    recognizeVisible: Boolean,
    playerViewModel: PlayerViewModel,
) {
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var beyondPages by remember { androidx.compose.runtime.mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        
        kotlinx.coroutines.delay(250L)
        beyondPages = 1
    }

    HorizontalPager(
        state = pagerState,
        modifier =
            Modifier
                .fillMaxSize()
                .padding(top = statusBarHeight),
        userScrollEnabled = true,
        
        beyondViewportPageCount = beyondPages,
    ) { page ->

        val blurEnabled = page == pagerState.currentPage && !pagerState.isScrollInProgress
        CompositionLocalProvider(
            LocalBlurEnabled provides blurEnabled,

            LocalTabActive provides (page == pagerState.currentPage && !recognizeVisible),
        ) {
            tabList[page].content()
        }
    }

    androidx.compose.animation.AnimatedVisibility(
        visible = recognizeVisible,
        enter = slideInHorizontally { it } + fadeIn(),
        exit = slideOutHorizontally { it } + fadeOut(),
        modifier =
            Modifier
                .fillMaxSize()
                .padding(top = statusBarHeight),
    ) {
        AoimiBackHandler(enabled = recognizeVisible) {
            RecognizeController.hideOverlay()
        }
        RecognizePage(
            playerViewModel = playerViewModel,
            onExit = { RecognizeController.hideOverlay() },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun MainBottomBar(
    tabList: List<MainTab>,
    selectedTab: Int,
    tabBarColor: ComposeColor,
    playerViewModel: PlayerViewModel,
    onSelect: (Int) -> Unit,
) {
    val navBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    PlayerControlBar(
        playerViewModel = playerViewModel,
        backgroundColor = tabBarColor,
        modifier = Modifier.fillMaxWidth(),
    )

    NavigationBar(
        modifier = Modifier.fillMaxWidth(),
        color = tabBarColor,
        defaultWindowInsetsPadding = false,
    ) {
        tabList.forEachIndexed { index, tab ->
            NavigationBarItem(
                selected = selectedTab == index,
                onClick = { onSelect(index) },
                icon = tab.icon,
                label = tab.label,
            )
        }
    }

    Spacer(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(navBarHeight)
                .background(tabBarColor),
    )
}

@Composable
private fun StartupPermissionRequest(
    context: Context,
    activity: Activity?,
) {
    LaunchedEffect(Unit) {
        fun requestNext() {
            when {
                !PermissionManager.isStorageGranted(context) -> {
                    PermissionManager.requestStorage { granted ->
                        if (granted) requestNext()
                    }
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    activity?.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                    android.content.pm.PackageManager.PERMISSION_GRANTED -> {
                    PermissionManager.requestNotification {}
                }
            }
        }
        requestNext()
    }
}
