
package com.teja.ogplayer.ui.components

import android.net.Uri
import android.view.TextureView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.teja.ogplayer.R
import com.teja.ogplayer.ui.theme.OGFont
import com.teja.ogplayer.ui.theme.HeadingFont
import kotlinx.coroutines.delay

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width

@Composable
fun SplashIntro(onDone: () -> Unit) {

    val context = LocalContext.current

    val logo = remember { Animatable(0f) }
    val videoFinished = remember { androidx.compose.runtime.mutableStateOf(false) }

    val player = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            volume = 1f
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }

    DisposableEffect(player) {

        val listener = object : Player.Listener {

            override fun onPlaybackStateChanged(
                playbackState: Int
            ) {
                if (playbackState == Player.STATE_ENDED) {
                    videoFinished.value = true
                }
            }

            override fun onPlayerError(
                error: androidx.media3.common.PlaybackException
            ) {
                videoFinished.value = true
            }
        }

        player.addListener(listener)

        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(player) {
        val videoUri = Uri.parse(
            "android.resource://${context.packageName}/${R.raw.og_intro}"
        )

        player.setMediaItem(MediaItem.fromUri(videoUri))
        player.prepare()
        player.play()
    }

    LaunchedEffect(videoFinished.value) {
        if (videoFinished.value) {

            logo.animateTo(
                targetValue = 1f,
                animationSpec = tween(250)
            )

            delay(150)
            onDone()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {

        AndroidView(
            factory = { ctx ->
                TextureView(ctx).also {
                    player.setVideoTextureView(it)
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = {}
        )

        if (videoFinished.value) {




            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),

                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {

                // OG - LEFT SIDE
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    fontFamily = OGFont,
                                    brush = Brush.linearGradient(
                                        listOf(
                                            Color(0xFFFF2525),
                                            Color(0xFF8B0000)
                                        )
                                    )
                                )
                            ) {
                                append("OG")
                            }
                        },
                        style = TextStyle(
                            fontSize = 88.sp,
                            letterSpacing = (-1).sp
                        ),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.graphicsLayer {
                            alpha = logo.value
                            scaleX = 0.9f + 0.1f * logo.value
                            scaleY = 0.9f + 0.1f * logo.value
                        }
                    )
                }

                // CENTRAL SPACE - KATANA
                Spacer(
                    modifier = Modifier.width(76.dp)
                )

                // PLAYER - RIGHT SIDE
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    fontFamily = HeadingFont,
                                    color = Color.White
                                )
                            ) {
                                append("PLAYER")
                            }
                        },
                        style = TextStyle(
                            fontSize = 44.sp,
                            letterSpacing = (-1).sp
                        ),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.graphicsLayer {
                            alpha = logo.value
                            scaleX = 0.9f + 0.1f * logo.value
                            scaleY = 0.9f + 0.1f * logo.value
                        }
                    )
                }
            }



        }
    }
}
