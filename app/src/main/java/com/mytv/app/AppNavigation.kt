package com.mytv.app

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mytv.app.data.model.Channel
import com.mytv.app.data.repository.ChannelRepository
import com.mytv.app.ui.screens.ChannelListScreen
import com.mytv.app.ui.screens.ChannelViewModel
import com.mytv.app.ui.screens.PlayerScreen
import com.mytv.app.ui.screens.PlayerViewModel

@Composable
fun AppNavigation(
    repository: ChannelRepository
) {
    val context = LocalContext.current
    val channelViewModel: ChannelViewModel = viewModel(
        factory = ChannelViewModelFactory(context, repository)
    )
    val playerViewModel: PlayerViewModel = viewModel()

    var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Channels) }
    var selectedChannel by remember { mutableStateOf<Channel?>(null) }

    val channelList = channelViewModel.getChannelList()

    when (currentScreen) {
        AppScreen.Channels -> {
            ChannelListScreen(
                viewModel = channelViewModel,
                onChannelClick = { channel ->
                    selectedChannel = channel
                    currentScreen = AppScreen.Player
                }
            )
        }
        AppScreen.Player -> {
            selectedChannel?.let { channel ->
                PlayerScreen(
                    viewModel = playerViewModel,
                    channelList = channelList,
                    initialChannel = channel,
                    onBack = {
                        playerViewModel.stopPlayback()
                        currentScreen = AppScreen.Channels
                    },
                    onFavoriteToggle = { channelId, isFav ->
                        channelViewModel.toggleFavorite(channelId, isFav)
                    }
                )
            }
        }
    }
}

sealed class AppScreen {
    object Channels : AppScreen()
    object Player : AppScreen()
}

class ChannelViewModelFactory(
    private val context: Context,
    private val repository: ChannelRepository
) : androidx.lifecycle.ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        return com.mytv.app.ui.screens.ChannelViewModel(context, repository) as T
    }
}
