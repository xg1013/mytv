package com.mytv.app.data.repository

import android.content.Context
import android.util.Log
import com.mytv.app.data.db.AppDatabase
import com.mytv.app.data.db.ChannelDao
import com.mytv.app.data.db.SourceDao
import com.mytv.app.data.model.Channel
import com.mytv.app.data.model.Source
import com.mytv.app.data.network.HttpClient
import com.mytv.app.data.parser.M3uParser
import io.ktor.client.request.*
import io.ktor.client.statement.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.time.Duration.Companion.seconds

class ChannelRepository(
    private val context: Context,
    private val database: AppDatabase
) {
    private val channelDao: ChannelDao = database.channelDao()
    private val sourceDao: SourceDao = database.sourceDao()

    fun getAllChannels(): Flow<List<Channel>> = channelDao.getAllChannels()
    fun getFavoriteChannels(): Flow<List<Channel>> = channelDao.getFavoriteChannels()
    fun getChannelsByGroup(group: String): Flow<List<Channel>> = channelDao.getChannelsByGroup(group)
    fun getAllGroups(): Flow<List<String>> = channelDao.getAllGroups()
    fun searchChannels(query: String): Flow<List<Channel>> = channelDao.searchChannels(query)
    fun getAllSources(): Flow<List<Source>> = sourceDao.getAllSources()
    fun getEnabledSources(): Flow<List<Source>> = sourceDao.getEnabledSources()
    fun getWorkingChannels(): Flow<List<Channel>> = channelDao.getWorkingChannels()

    suspend fun addSource(name: String, url: String): Long {
        return sourceDao.insertSource(Source(name = name, url = url))
    }

    suspend fun removeSource(source: Source) {
        sourceDao.deleteSource(source)
        channelDao.deleteChannelsBySource(source.url)
    }

    suspend fun toggleFavorite(channelId: Long, isFavorite: Boolean) {
        channelDao.updateFavoriteStatus(channelId, isFavorite)
    }

    suspend fun updateAllSources(): UpdateResult = withContext(Dispatchers.IO) {
        try {
            val sources = sourceDao.getEnabledSources().first()
            if (sources.isEmpty()) {
                return@withContext UpdateResult.NoSources
            }

            val results = sources.map { source ->
                async { fetchAndParseSource(source) }
            }.awaitAll()

            val successCount = results.count { it is FetchResult.Success }
            val totalChannels = results.filterIsInstance<FetchResult.Success>().sumOf { it.channelCount }

            if (successCount > 0) {
                Log.d("ChannelRepository", "Updated $successCount sources, $totalChannels channels")
                checkAllChannelsWorking()
                UpdateResult.Success(totalChannels)
            } else {
                UpdateResult.Failure("All sources failed")
            }
        } catch (e: Exception) {
            Log.e("ChannelRepository", "Failed to update sources", e)
            UpdateResult.Failure(e.message ?: "Unknown error")
        }
    }

    private suspend fun fetchAndParseSource(source: Source): FetchResult {
        return try {
            val response = HttpClient.instance.get(source.url)
            if (response.status.value in 200..299) {
                val content = response.bodyAsText()
                val channels = M3uParser.parse(content, source.url)

                if (channels.isNotEmpty()) {
                    channelDao.deleteChannelsBySource(source.url)
                    channelDao.insertChannels(channels)
                    sourceDao.updateSourceFetchInfo(source.id, System.currentTimeMillis(), channels.size)
                    FetchResult.Success(channels.size)
                } else {
                    FetchResult.Failure("No channels found")
                }
            } else {
                FetchResult.Failure("HTTP ${response.status.value}")
            }
        } catch (e: Exception) {
            Log.e("ChannelRepository", "Failed to fetch ${source.url}", e)
            FetchResult.Failure(e.message ?: "Unknown error")
        }
    }

    suspend fun checkChannelWorking(channel: Channel, timeoutSec: Long = 5): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val response = HttpClient.instance.get(channel.url) {
                method = io.ktor.http.HttpMethod.Get
                headers.append("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                headers.append("Accept", "*/*")
            }

            val status = response.status.value
            if (status !in 200..399) {
                Log.d("ChannelRepository", "Channel ${channel.name}: HTTP $status")
                return@withContext false
            }

            val contentType = response.headers[io.ktor.http.HttpHeaders.ContentType] ?: ""
            val isStreamType = contentType.contains("video", ignoreCase = true) ||
                    contentType.contains("audio", ignoreCase = true) ||
                    contentType.contains("mpegurl", ignoreCase = true) ||
                    contentType.contains("octet-stream", ignoreCase = true)

            if (isStreamType) {
                Log.d("ChannelRepository", "Channel ${channel.name}: OK (content-type=$contentType)")
                return@withContext true
            }

            val body = response.bodyAsText().take(1024)
            val isM3U = body.contains("#EXTM3U", ignoreCase = true)
            Log.d("ChannelRepository", "Channel ${channel.name}: $isM3U (type=$contentType, body=${body.take(100)})")
            isM3U
        } catch (e: SocketTimeoutException) {
            Log.d("ChannelRepository", "Channel ${channel.name}: timeout")
            false
        } catch (e: UnknownHostException) {
            Log.d("ChannelRepository", "Channel ${channel.name}: unknown host")
            false
        } catch (e: Exception) {
            Log.d("ChannelRepository", "Channel ${channel.name} failed: ${e.message}")
            false
        }
    }

    suspend fun checkAllChannelsWorking(onProgress: (checked: Int, total: Int) -> Unit = { _, _ -> }) = withContext(Dispatchers.IO) {
        try {
            val channels = channelDao.getAllChannels().first()
            val total = channels.size
            val chunkedChannels = channels.chunked(5)

            chunkedChannels.forEachIndexed { chunkIndex, chunk ->
                chunk.map { channel ->
                    async {
                        val isWorking = checkChannelWorking(channel)
                        channelDao.updateWorkingStatus(channel.id, isWorking)
                    }
                }.awaitAll()
                val processed = minOf((chunkIndex + 1) * 5, total)
                onProgress(processed, total)
            }
            Log.d("ChannelRepository", "Checked $total channels for working status")
        } catch (e: Exception) {
            Log.e("ChannelRepository", "Failed to check channels", e)
        }
    }

    suspend fun updateChannelWorkingStatus(channelId: Long, isWorking: Boolean) {
        channelDao.updateWorkingStatus(channelId, isWorking)
    }

    sealed class UpdateResult {
        data class Success(val channelCount: Int) : UpdateResult()
        data class Failure(val message: String) : UpdateResult()
        object NoSources : UpdateResult()
    }

    sealed class FetchResult {
        data class Success(val channelCount: Int) : FetchResult()
        data class Failure(val message: String) : FetchResult()
    }
}
