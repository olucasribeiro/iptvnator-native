package com.lucas.iptvnator.core.network

import com.lucas.iptvnator.core.model.Channel

object M3uParser {
    private val logoRegex = Regex("""tvg-logo="([^"]*)"""")
    private val groupRegex = Regex("""group-title="([^"]*)"""")

    fun parse(content: String): List<Channel> {
        val channels = mutableListOf<Channel>()
        val lines = content.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        var currentName = ""
        var currentLogo: String? = null
        var currentGroup = "Geral"

        for (line in lines) {
            if (line.startsWith("#EXTINF")) {
                currentLogo = logoRegex.find(line)?.groupValues?.getOrNull(1)
                currentGroup = groupRegex.find(line)?.groupValues?.getOrNull(1) ?: "Geral"
                currentName = line.substringAfterLast(",").trim()
            } else if (!line.startsWith("#") && currentName.isNotEmpty()) {
                channels.add(
                    Channel(
                        id = "${channels.size}_${line.hashCode()}",
                        name = currentName,
                        streamUrl = line,
                        logoUrl = currentLogo,
                        group = currentGroup
                    )
                )
                currentName = ""
                currentLogo = null
                currentGroup = "Geral"
            }
        }
        return channels
    }
}
