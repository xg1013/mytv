package com.mytv.app

import com.mytv.app.data.model.Channel
import com.mytv.app.data.parser.M3uParser
import org.junit.Assert.*
import org.junit.Test

class M3uParserTest {

    @Test
    fun `parse simple m3u`() {
        val content = """
            #EXTM3U
            #EXTINF:-1 tvg-logo="http://example.com/logo.png" group-title="News",CCTV-1
            http://example.com/stream1.m3u8
        """.trimIndent()

        val channels = M3uParser.parse(content)

        assertEquals(1, channels.size)
        assertEquals("CCTV-1", channels[0].name)
        assertEquals("http://example.com/stream1.m3u8", channels[0].url)
        assertEquals("http://example.com/logo.png", channels[0].logo)
        assertEquals("News", channels[0].group)
    }

    @Test
    fun `parse multiple channels`() {
        val content = """
            #EXTM3U
            #EXTINF:-1 tvg-logo="http://example.com/logo1.png" group-title="News",CCTV-1
            http://example.com/stream1.m3u8
            #EXTINF:-1 tvg-logo="http://example.com/logo2.png" group-title="Sports",ESPN
            http://example.com/stream2.m3u8
            #EXTINF:-1 group-title="News",CCTV-13
            http://example.com/stream3.m3u8
        """.trimIndent()

        val channels = M3uParser.parse(content)

        assertEquals(3, channels.size)
        assertEquals("CCTV-1", channels[0].name)
        assertEquals("ESPN", channels[1].name)
        assertEquals("CCTV-13", channels[2].name)
        assertEquals("News", channels[0].group)
        assertEquals("Sports", channels[1].group)
        assertEquals("News", channels[2].group)
    }

    @Test
    fun `parse channel without logo`() {
        val content = """
            #EXTM3U
            #EXTINF:-1 group-title="Music",MTV
            http://example.com/mtv.m3u8
        """.trimIndent()

        val channels = M3uParser.parse(content)

        assertEquals(1, channels.size)
        assertNull(channels[0].logo)
        assertEquals("MTV", channels[0].name)
    }

    @Test
    fun `parse channel without group defaults to Uncategorized`() {
        val content = """
            #EXTM3U
            #EXTINF:-1,Unknown Channel
            http://example.com/unknown.m3u8
        """.trimIndent()

        val channels = M3uParser.parse(content)

        assertEquals(1, channels.size)
        assertEquals("Uncategorized", channels[0].group)
    }

    @Test
    fun `parse channel with tvg-id and tvg-name`() {
        val content = """
            #EXTM3U
            #EXTINF:-1 tvg-id="CCTV1.cn" tvg-name="CCTV1 HD" group-title="China",CCTV-1 HD
            http://example.com/cctv1.m3u8
        """.trimIndent()

        val channels = M3uParser.parse(content)

        assertEquals(1, channels.size)
        assertEquals("CCTV1.cn", channels[0].tvgId)
        assertEquals("CCTV1 HD", channels[0].tvgName)
    }

    @Test
    fun `parse with source url`() {
        val content = """
            #EXTM3U
            #EXTINF:-1,Test Channel
            http://example.com/test.m3u8
        """.trimIndent()

        val channels = M3uParser.parse(content, "http://source.example.com/playlist.m3u")

        assertEquals(1, channels.size)
        assertEquals("http://source.example.com/playlist.m3u", channels[0].sourceUrl)
    }

    @Test
    fun `parse empty content returns empty list`() {
        val content = ""
        val channels = M3uParser.parse(content)
        assertTrue(channels.isEmpty())
    }

    @Test
    fun `parse content with only header returns empty list`() {
        val content = "#EXTM3U"
        val channels = M3uParser.parse(content)
        assertTrue(channels.isEmpty())
    }

    @Test
    fun `parse channel name with comma`() {
        val content = """
            #EXTM3U
            #EXTINF:-1 group-title="News",CNN International, World News
            http://example.com/cnn.m3u8
        """.trimIndent()

        val channels = M3uParser.parse(content)

        assertEquals(1, channels.size)
        assertEquals("CNN International, World News", channels[0].name)
    }

    @Test
    fun `parse skips invalid entries`() {
        val content = """
            #EXTM3U
            #EXTINF:-1,Valid Channel
            http://example.com/valid.m3u8
            #EXTINF:-1,Invalid Channel No URL
            #EXTINF:-1,Another Valid
            http://example.com/valid2.m3u8
        """.trimIndent()

        val channels = M3uParser.parse(content)

        assertEquals(1, channels.size)
        assertEquals("Valid Channel", channels[0].name)
    }
}
