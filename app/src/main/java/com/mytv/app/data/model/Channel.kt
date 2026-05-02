package com.mytv.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "channels")
data class Channel(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val url: String,
    val logo: String? = null,
    val group: String = "Uncategorized",
    val tvgId: String? = null,
    val tvgName: String? = null,
    val sourceUrl: String? = null,
    val isFavorite: Boolean = false,
    val isWorking: Boolean = true,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Entity(tableName = "sources")
data class Source(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val url: String,
    val isEnabled: Boolean = true,
    val lastFetched: Long = 0,
    val channelCount: Int = 0
)

data class ChannelGroup(
    val name: String,
    val channels: List<Channel>
)
