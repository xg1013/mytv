package com.mytv.app.data.parser

import com.mytv.app.data.model.Channel

object M3uParser {

    fun parse(content: String, sourceUrl: String? = null): List<Channel> {
        val channels = mutableListOf<Channel>()
        val lines = content.split("\n", "\r\n")

        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()

            if (line.startsWith("#EXTINF:")) {
                val info = line.substringAfter("#EXTINF:")
                val name = extractName(info)
                val logo = extractLogo(info)
                val group = extractGroup(info)
                val tvgId = extractTvgId(info)
                val tvgName = extractTvgName(info)

                // Next non-empty line should be the URL
                var url = ""
                var j = i + 1
                while (j < lines.size) {
                    val urlLine = lines[j].trim()
                    if (urlLine.startsWith("#EXTINF:")) break
                    if (urlLine.isNotEmpty() && !urlLine.startsWith("#")) {
                        url = urlLine
                        break
                    }
                    j++
                }

                if (url.isNotEmpty()) {
                    channels.add(
                        Channel(
                            name = name,
                            url = url,
                            logo = logo,
                            group = group,
                            tvgId = tvgId,
                            tvgName = tvgName,
                            sourceUrl = sourceUrl
                        )
                    )
                }
                i = j + 1
            } else {
                i++
            }
        }

        return channels
    }

    private fun extractName(info: String): String {
        var inQuotes = false
        var nameStart = -1
        for (idx in info.indices) {
            when (info[idx]) {
                '"' -> inQuotes = !inQuotes
                ',' -> if (!inQuotes) { nameStart = idx + 1; break }
            }
        }
        return if (nameStart > 0) {
            info.substring(nameStart).trim()
        } else {
            "Unknown Channel"
        }
    }

    private fun extractLogo(info: String): String? {
        val tvgLogoRegex = Regex("""tvg-logo="([^"]*)"""")
        return tvgLogoRegex.find(info)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }
    }

    private fun extractGroup(info: String): String {
        val groupRegex = Regex("""group-title="([^"]*)"""")
        return groupRegex.find(info)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() } ?: "Uncategorized"
    }

    private fun extractTvgId(info: String): String? {
        val tvgIdRegex = Regex("""tvg-id="([^"]*)"""")
        return tvgIdRegex.find(info)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }
    }

    private fun extractTvgName(info: String): String? {
        val tvgNameRegex = Regex("""tvg-name="([^"]*)"""")
        return tvgNameRegex.find(info)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }
    }
}
