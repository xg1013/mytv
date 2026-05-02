package com.mytv.app.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mytv.app.data.model.Channel
import com.mytv.app.data.repository.ChannelRepository
import com.mytv.app.player.VideoPlayer
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ChannelRepository = (application as com.mytv.app.MyTVApplication).repository

    private val _currentChannel = MutableStateFlow<Channel?>(null)
    val currentChannel: StateFlow<Channel?> = _currentChannel.asStateFlow()

    private val _channelList = MutableStateFlow<List<Channel>>(emptyList())
    val channelList: StateFlow<List<Channel>> = _channelList.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _showChannelList = MutableStateFlow(false)
    val showChannelList: StateFlow<Boolean> = _showChannelList.asStateFlow()

    private val player: VideoPlayer = VideoPlayer(application)

    init {
        player.onError = { error ->
            if (error != null) {
                viewModelScope.launch {
                    _currentChannel.value?.let { channel ->
                        android.util.Log.d("PlayerViewModel", "Playback failed for ${channel.name}, marking as not working")
                        repository.updateChannelWorkingStatus(channel.id, false)
                    }
                }
            }
        }
    }

    fun getPlayer(): VideoPlayer = player

    fun playChannel(channel: Channel, channels: List<Channel>) {
        isStopped = false
        android.util.Log.d("PlayerViewModel", "playChannel: ${channel.name} - ${channel.url}")
        if (channel.url.isBlank()) {
            android.util.Log.e("PlayerViewModel", "Channel URL is blank: ${channel.name}")
            return
        }
        _currentChannel.value = channel
        _channelList.value = channels
        val index = channels.indexOfFirst { it.id == channel.id }
        _currentIndex.value = index.coerceAtLeast(0)
        player.play(channel.url)
    }

    private var isStopped = false

    fun stopPlayback() {
        if (isStopped) {
            android.util.Log.d("PlayerViewModel", "stopPlayback already called, skipping")
            return
        }
        isStopped = true
        android.util.Log.d("PlayerViewModel", "stopPlayback called")
        player.stop()
    }

    fun playNext() {
        val channels = _channelList.value
        val current = _currentIndex.value
        if (channels.isNotEmpty()) {
            val nextIndex = (current + 1) % channels.size
            _currentIndex.value = nextIndex
            _currentChannel.value = channels[nextIndex]
            player.play(channels[nextIndex].url)
        }
    }

    fun playPrevious() {
        val channels = _channelList.value
        val current = _currentIndex.value
        if (channels.isNotEmpty()) {
            val prevIndex = if (current - 1 < 0) channels.size - 1 else current - 1
            _currentIndex.value = prevIndex
            _currentChannel.value = channels[prevIndex]
            player.play(channels[prevIndex].url)
        }
    }

    fun toggleChannelList() {
        _showChannelList.value = !_showChannelList.value
    }

    fun releasePlayer() {
        player.release()
    }

    override fun onCleared() {
        super.onCleared()
        player.release()
    }
}
