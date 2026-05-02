@file:OptIn(UnstableApi::class)

package com.mytv.app.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class VideoPlayer(context: Context) {

    private val exoPlayer: ExoPlayer

    init {
        val userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(userAgent)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
            .setDefaultRequestProperties(mapOf("Accept" to "*/*"))

        val dataSourceFactory = DefaultDataSource.Factory(context, httpDataSourceFactory)

        val hlsMediaSourceFactory = HlsMediaSource.Factory(httpDataSourceFactory)
        val progressiveMediaSourceFactory = ProgressiveMediaSource.Factory(httpDataSourceFactory)

        exoPlayer = ExoPlayer.Builder(context)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(context)
                    .setDataSourceFactory(dataSourceFactory)
            )
            .setLoadControl(
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(
                        5000,
                        50000,
                        1500,
                        3000
                    )
                    .build()
            )
            .setBandwidthMeter(DefaultBandwidthMeter.getSingletonInstance(context))
            .build()
    }

    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    var onError: ((String?) -> Unit)? = null

    val player: ExoPlayer get() = exoPlayer

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                _playbackState.value = when (state) {
                    Player.STATE_IDLE -> PlaybackState.Idle
                    Player.STATE_BUFFERING -> PlaybackState.Buffering
                    Player.STATE_READY -> PlaybackState.Ready
                    Player.STATE_ENDED -> PlaybackState.Ended
                    else -> PlaybackState.Idle
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                _isPlaying.value = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                _errorMessage.value = error.message ?: "Playback error"
                _playbackState.value = PlaybackState.Error
                onError?.invoke(error.message)
            }
        })
    }

    fun play(url: String) {
        android.util.Log.d("VideoPlayer", "play() called with URL: $url")
        if (url.isBlank()) {
            android.util.Log.e("VideoPlayer", "Channel URL is blank")
            _errorMessage.value = "Invalid channel URL"
            _playbackState.value = PlaybackState.Error
            return
        }
        _errorMessage.value = null
        val mediaItem = MediaItem.fromUri(Uri.parse(url))
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
        android.util.Log.d("VideoPlayer", "Player prepared and playWhenReady=true")
    }

    fun play(channels: List<String>, startIndex: Int = 0) {
        val validItems = channels.filter { it.isNotBlank() }.map { MediaItem.fromUri(Uri.parse(it)) }
        if (validItems.isEmpty()) {
            _errorMessage.value = "No valid channels"
            _playbackState.value = PlaybackState.Error
            return
        }
        _errorMessage.value = null
        val actualStart = startIndex.coerceIn(0, validItems.size - 1)
        exoPlayer.setMediaItems(validItems, actualStart, 0)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    fun pause() {
        exoPlayer.pause()
    }

    fun resume() {
        exoPlayer.play()
    }

    fun stop() {
        android.util.Log.d("VideoPlayer", "stop() called")
        exoPlayer.playWhenReady = false
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
    }

    fun release() {
        exoPlayer.release()
    }

    sealed class PlaybackState {
        object Idle : PlaybackState()
        object Buffering : PlaybackState()
        object Ready : PlaybackState()
        object Ended : PlaybackState()
        object Error : PlaybackState()
    }
}
