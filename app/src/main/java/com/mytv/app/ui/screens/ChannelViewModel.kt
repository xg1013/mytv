package com.mytv.app.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mytv.app.data.model.Channel
import com.mytv.app.data.model.Source
import com.mytv.app.data.repository.ChannelRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ChannelViewModel(
    private val context: Context,
    private val repository: ChannelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ChannelUiState>(ChannelUiState.Loading)
    val uiState: StateFlow<ChannelUiState> = _uiState.asStateFlow()

    private val _selectedGroup = MutableStateFlow<String?>(null)
    val selectedGroup: StateFlow<String?> = _selectedGroup.asStateFlow()

    private val _showFavorites = MutableStateFlow(false)
    val showFavorites: StateFlow<Boolean> = _showFavorites.asStateFlow()

    private val _showStable = MutableStateFlow(false)
    val showStable: StateFlow<Boolean> = _showStable.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sources = MutableStateFlow<List<Source>>(emptyList())
    val sources: StateFlow<List<Source>> = _sources.asStateFlow()

    init {
        loadChannels()
        loadSources()
        initDefaultSources()
        checkAllChannelsWorking()
    }

    private fun initDefaultSources() {
        viewModelScope.launch {
            val currentSources = repository.getEnabledSources().first()
            if (currentSources.isEmpty()) {
                com.mytv.app.utils.DefaultSources.sources.forEach { defaultSource ->
                    addSource(defaultSource.name, defaultSource.url)
                }
                updateAllSources { _ -> }
            }
        }
    }

    private fun loadChannels() {
        viewModelScope.launch {
            combine(
                repository.getAllChannels(),
                repository.getWorkingChannels(),
                repository.getAllGroups(),
                repository.getFavoriteChannels()
            ) { allChannels, workingChannels, groups, favorites ->
                Quadruple(allChannels, workingChannels, groups, favorites)
            }.collect { (allChannels, workingChannels, groups, favorites) ->
                if (allChannels.isEmpty()) {
                    _uiState.value = ChannelUiState.Empty
                } else {
                    val baseChannels = if (_showStable.value) {
                        workingChannels
                    } else {
                        allChannels.filter { it.isWorking }
                    }

                    val filtered = when {
                        _showFavorites.value -> favorites.filter { 
                            if (_showStable.value) it.isWorking else true 
                        }
                        _selectedGroup.value != null -> baseChannels.filter { it.group == _selectedGroup.value }
                        _searchQuery.value.isNotEmpty() -> baseChannels.filter {
                            it.name.contains(_searchQuery.value, ignoreCase = true) ||
                            it.group.contains(_searchQuery.value, ignoreCase = true)
                        }
                        else -> baseChannels
                    }

                    val grouped = groupChannelsWithChinaFirst(filtered)

                    _uiState.value = ChannelUiState.Success(
                        groups = groups,
                        channelGroups = grouped,
                        totalChannels = allChannels.size,
                        workingChannels = workingChannels.size,
                        displayedChannels = filtered.size,
                        favoriteCount = favorites.size,
                        favorites = favorites
                    )
                }
            }
        }
    }

    data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private fun groupChannelsWithChinaFirst(channels: List<Channel>): List<ChannelGroupUi> {
        val chinaKeywords = setOf("CCTV", "CGTN", "中国教育", "湖南卫视", "浙江卫视", "江苏卫视",
            "东方卫视", "北京卫视", "广东卫视", "深圳卫视", "凤凰", "星空", "明珠",
            "黑龙江卫视", "辽宁卫视", "天津卫视", "山东卫视", "安徽卫视", "湖北卫视",
            "湖南卫视", "广西卫视", "海南卫视", "重庆卫视", "四川卫视", "贵州卫视",
            "云南卫视", "陕西卫视", "甘肃卫视", "宁夏卫视", "青海卫视", "新疆卫视",
            "内蒙古卫视", "西藏卫视", "河南卫视", "河北卫视", "江西卫视", "福建卫视",
            "BRTV", "哈哈炫动", "金鹰卡通", "卡酷", "优漫", "嘉佳", "少儿",
            "CETV", "CHC", "武术", "足球", "网球", "高尔夫", "乒乓", "羽毛球",
            "国防军事", "社会与法", "新闻", "财经", "纪录", "电影", "电视剧",
            "综艺", "音乐", "戏曲", "农业", "科教", "少儿", "国际", "中文")

        val chinaChannels = channels.filter { ch ->
            chinaKeywords.any { keyword ->
                ch.name.contains(keyword, ignoreCase = true) ||
                ch.group.contains(keyword, ignoreCase = true)
            }
        }

        val otherChannels = channels.filter { ch ->
            !chinaKeywords.any { keyword ->
                ch.name.contains(keyword, ignoreCase = true) ||
                ch.group.contains(keyword, ignoreCase = true)
            }
        }

        val result = mutableListOf<ChannelGroupUi>()

        if (chinaChannels.isNotEmpty()) {
            result.add(ChannelGroupUi("中国频道", chinaChannels.sortedBy { it.name }))
        }

        val otherGrouped = otherChannels.groupBy { it.group }
            .map { (group, chs) -> ChannelGroupUi(group, chs) }
            .sortedBy { it.group }

        result.addAll(otherGrouped)
        return result
    }

    private fun loadSources() {
        viewModelScope.launch {
            repository.getAllSources().collect { sources ->
                _sources.value = sources
            }
        }
    }

    fun selectGroup(group: String?) {
        _selectedGroup.value = group
    }

    fun toggleFavorites() {
        _showFavorites.value = !_showFavorites.value
    }

    fun toggleStable() {
        _showStable.value = !_showStable.value
        if (_showStable.value) {
            _showFavorites.value = false
        }
    }

    fun search(query: String) {
        _searchQuery.value = query
    }

    fun toggleFavorite(channelId: Long, isFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(channelId, isFavorite)
        }
    }

    fun addSource(name: String, url: String) {
        viewModelScope.launch {
            repository.addSource(name, url)
            refreshSources()
        }
    }

    fun removeSource(source: Source) {
        viewModelScope.launch {
            repository.removeSource(source)
            refreshSources()
        }
    }

    fun refreshSources() {
        loadSources()
    }

    fun updateAllSources(onResult: (ChannelRepository.UpdateResult) -> Unit) {
        viewModelScope.launch {
            val result = repository.updateAllSources()
            onResult(result)
        }
    }

    fun checkAllChannelsWorking(onProgress: (checked: Int, total: Int) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            repository.checkAllChannelsWorking(onProgress)
        }
    }

    fun getChannelList(): List<Channel> {
        return when (val state = _uiState.value) {
            is ChannelUiState.Success -> state.channelGroups.flatMap { it.channels }
            else -> emptyList()
        }
    }
}

sealed class ChannelUiState {
    object Loading : ChannelUiState()
    object Empty : ChannelUiState()
    data class Success(
        val groups: List<String>,
        val channelGroups: List<ChannelGroupUi>,
        val totalChannels: Int,
        val workingChannels: Int = 0,
        val displayedChannels: Int = 0,
        val favoriteCount: Int,
        val favorites: List<Channel> = emptyList()
    ) : ChannelUiState()
}

data class ChannelGroupUi(
    val group: String,
    val channels: List<Channel>
)
