package com.mytv.app

import com.mytv.app.data.model.Channel
import com.mytv.app.data.model.Source
import org.junit.Assert.*
import org.junit.Test

class ChannelModelTest {

    @Test
    fun `channel default values`() {
        val channel = Channel(
            name = "Test",
            url = "http://test.com/stream"
        )

        assertEquals("Test", channel.name)
        assertEquals("http://test.com/stream", channel.url)
        assertNull(channel.logo)
        assertEquals("Uncategorized", channel.group)
        assertNull(channel.tvgId)
        assertNull(channel.tvgName)
        assertFalse(channel.isFavorite)
        assertTrue(channel.lastUpdated > 0)
    }

    @Test
    fun `source default values`() {
        val source = Source(
            name = "Test Source",
            url = "http://test.com/playlist.m3u"
        )

        assertEquals("Test Source", source.name)
        assertEquals("http://test.com/playlist.m3u", source.url)
        assertTrue(source.isEnabled)
        assertEquals(0, source.lastFetched)
        assertEquals(0, source.channelCount)
    }

    @Test
    fun `channel with all fields`() {
        val channel = Channel(
            id = 1,
            name = "CCTV-1",
            url = "http://example.com/cctv1.m3u8",
            logo = "http://example.com/logo.png",
            group = "News",
            tvgId = "CCTV1.cn",
            tvgName = "CCTV1 HD",
            sourceUrl = "http://source.com/playlist.m3u",
            isFavorite = true,
            lastUpdated = 1234567890L
        )

        assertEquals(1, channel.id)
        assertEquals("CCTV-1", channel.name)
        assertEquals("http://example.com/cctv1.m3u8", channel.url)
        assertEquals("http://example.com/logo.png", channel.logo)
        assertEquals("News", channel.group)
        assertEquals("CCTV1.cn", channel.tvgId)
        assertEquals("CCTV1 HD", channel.tvgName)
        assertEquals("http://source.com/playlist.m3u", channel.sourceUrl)
        assertTrue(channel.isFavorite)
        assertEquals(1234567890L, channel.lastUpdated)
    }
}
