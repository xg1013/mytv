package com.mytv.app.utils

object DefaultSources {
    data class DefaultSource(
        val name: String,
        val url: String
    )

    val sources = listOf(
        DefaultSource(
            name = "IPTV-org (Global)",
            url = "https://iptv-org.github.io/iptv/index.m3u"
        ),
        DefaultSource(
            name = "IPTV-org (China)",
            url = "https://iptv-org.github.io/iptv/countries/cn.m3u"
        )
    )
}
