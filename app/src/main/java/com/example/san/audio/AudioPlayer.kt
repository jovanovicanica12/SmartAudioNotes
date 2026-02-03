package com.example.san.audio

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class AudioPlayer {

    private var player: ExoPlayer? = null
    private var loadedPath: String? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs = _durationMs.asStateFlow()

    fun attach(context: Context) {
        if (player != null) return

        player = ExoPlayer.Builder(context).build().also { p ->
            p.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _isPlaying.value = isPlaying
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    _durationMs.value = p.duration.coerceAtLeast(0L)
                }
            })
        }
    }

    fun play(context: Context, file: File) {
        attach(context)
        val p = player ?: return

        if (!file.exists() || file.length() <= 0) {
            _isPlaying.value = false
            _positionMs.value = 0L
            _durationMs.value = 0L
            return
        }

        val path = file.absolutePath
        val uri = Uri.fromFile(file)

        if (loadedPath != path) {
            loadedPath = path
            p.setMediaItem(MediaItem.fromUri(uri))
            p.prepare()
            p.playWhenReady = true
        } else {
            if (p.playbackState == Player.STATE_ENDED) {
                p.seekTo(0)
            }
            p.play()
        }

        _durationMs.value = p.duration.coerceAtLeast(0L)
    }

    fun pause() {
        player?.pause()
    }

    fun stop() {
        player?.stop()
        _isPlaying.value = false
        _positionMs.value = 0L
        _durationMs.value = 0L
        loadedPath = null
    }

    fun tick() {
        val p = player ?: return
        _positionMs.value = p.currentPosition.coerceAtLeast(0L)
        _durationMs.value = p.duration.coerceAtLeast(0L)
    }

    fun release() {
        player?.release()
        player = null
        loadedPath = null
        _isPlaying.value = false
        _positionMs.value = 0L
        _durationMs.value = 0L
    }
}