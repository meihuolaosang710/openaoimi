package com.aoimi.music.ui.main

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.aoimi.music.core.res.R
import com.aoimi.music.nativeutils.SongInfo
import com.aoimi.music.nativeutils.cleanCoverUrl
import com.aoimi.music.player.api.PlaybackLoadPhase
import com.aoimi.music.player.ui.PlayerViewModel
import com.aoimi.music.ui.components.AoimiAlbumArtRadius
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.LinearProgressIndicator
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme

@Suppress("DEPRECATION")
@Composable
internal fun PlayerControlBar(
    playerViewModel: PlayerViewModel,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
) {
    val currentSong by playerViewModel.currentSong.collectAsStateWithLifecycle()
    val isPlaying by playerViewModel.isPlaying.collectAsStateWithLifecycle()
    val shouldShow by playerViewModel.shouldShowPlayerBar.collectAsStateWithLifecycle()
    val context = LocalContext.current

    AnimatedVisibility(
        visible = shouldShow && currentSong != null,
        enter = slideInVertically { it },
        exit = slideOutVertically { it },
        modifier = modifier,
    ) {
        val song = currentSong ?: return@AnimatedVisibility

        val transportIconColor = COUITheme.colorScheme.onSurface
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(backgroundColor)
                    .clickable { openPlayer(context) },
        ) {

            PlayerProgressIndicator(playerViewModel)
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SongSummary(playerViewModel = playerViewModel, song = song)
                TransportControls(
                    isPlaying = isPlaying,
                    iconColor = transportIconColor,
                    onPrevious = playerViewModel::skipPrevious,
                    onPlayPause = playerViewModel::togglePlayPause,
                    onNext = playerViewModel::skipNext,
                )
            }
        }
    }
}

private fun openPlayer(context: Context) {
    com.aoimi.music.trace.PlayerTransitionTracker
        .onMiniPlayerClicked()
    val intent =
        Intent(context, com.aoimi.music.ui.player.PlayerActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        }
    context.startActivity(intent)
    val activity = context as? Activity
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        activity?.overrideActivityTransition(
            Activity.OVERRIDE_TRANSITION_OPEN,
            R.anim.slide_in_right,
            R.anim.stay,
        )
    } else {
        @Suppress("DEPRECATION")
        activity?.overridePendingTransition(R.anim.slide_in_right, R.anim.stay)
    }
}

@Composable
private fun RowScope.SongSummary(
    playerViewModel: PlayerViewModel,
    song: SongInfo,
) {
    AlbumArt(song.cleanCoverUrl)
    Spacer(modifier = Modifier.width(12.dp))
    Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = song.title ?: "Unknown track",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = COUITheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        PlayerSubtitle(playerViewModel = playerViewModel, song = song)
    }
}

@Composable
private fun TransportControls(
    isPlaying: Boolean,
    iconColor: Color,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    Row {
        IconButton(onClick = onPrevious) {
            Image(
                painter = painterResource(R.drawable.ic_skip_previous),
                contentDescription = "Previous",
                modifier = Modifier.size(24.dp),
                colorFilter = ColorFilter.tint(iconColor),
            )
        }
        IconButton(onClick = onPlayPause) {
            Image(
                painter = painterResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play_arrow),
                contentDescription = "Play/Pause",
                modifier = Modifier.size(28.dp),
                colorFilter = ColorFilter.tint(iconColor),
            )
        }
        IconButton(onClick = onNext) {
            Image(
                painter = painterResource(R.drawable.ic_skip_next),
                contentDescription = "Next",
                modifier = Modifier.size(24.dp),
                colorFilter = ColorFilter.tint(iconColor),
            )
        }
    }
}

@Composable
private fun PlayerProgressIndicator(playerViewModel: PlayerViewModel) {
    val progress by playerViewModel.progress.collectAsStateWithLifecycle()
    LinearProgressIndicator(
        progress = progress / 1000f,
        modifier = Modifier.fillMaxWidth(),
        height = 2.dp,
    )
}

@Composable
private fun PlayerSubtitle(
    playerViewModel: PlayerViewModel,
    song: SongInfo,
) {
    val lyric by playerViewModel.currentLyricLine.collectAsStateWithLifecycle()
    val quality by playerViewModel.currentQualityState.collectAsStateWithLifecycle()
    val loadPhase by playerViewModel.playbackLoadPhase.collectAsStateWithLifecycle()
    Text(
        text = playerSubtitle(loadPhase, quality, lyric, song),
        fontSize = 12.sp,
        color = COUITheme.colorScheme.onSurfaceSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun AlbumArt(coverUrl: String?) {
    val shape = RoundedCornerShape(AoimiAlbumArtRadius)

    val modifier =
        Modifier
            .size(48.dp)
            .shadow(3.dp, shape)
            .clip(shape)
            .background(Color(0xFFF0F0F0))
    if (coverUrl != null) {
        AsyncImage(

            model =
                ImageRequest
                    .Builder(LocalContext.current)
                    .data(coverUrl)
                    .crossfade(300)
                    .build(),
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop,
            placeholder = painterResource(R.drawable.img_no_alum),
            error = painterResource(R.drawable.img_no_alum),
        )
    } else {
        Image(
            painter = painterResource(R.drawable.img_no_alum),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
}

private fun playerSubtitle(
    loadPhase: PlaybackLoadPhase,
    quality: String?,
    lyric: String?,
    song: SongInfo,
): String {
    val loadingText =
        when (loadPhase) {
            PlaybackLoadPhase.RESOLVING_URL -> "Resolving URL"
            PlaybackLoadPhase.PREPARING_AUDIO -> if (!quality.isNullOrBlank()) "Fetching $quality audio" else "Fetching audio"
            PlaybackLoadPhase.BUFFERING_AUDIO -> "Loading"
            PlaybackLoadPhase.IDLE -> null
        }
    return when {
        !loadingText.isNullOrBlank() -> loadingText
        !lyric.isNullOrBlank() -> lyric
        else -> "${song.artist} - ${song.album}"
    }
}
