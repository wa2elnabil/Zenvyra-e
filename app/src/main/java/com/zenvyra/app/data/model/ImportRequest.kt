package com.zenvyra.app.data.model

import android.net.Uri

sealed interface ImportRequest {
    data class ShareLink(val link: String) : ImportRequest
    data class SubscriptionUrl(val url: String, val name: String) : ImportRequest
}

/** What a pasted text turned out to be. */
sealed interface DetectedImport {
    /** One or more server share links (vless://, trojan://, ss://, hysteria2://). */
    data class Links(val links: List<String>) : DetectedImport

    /** An http(s) URL that serves many servers. */
    data class SubscriptionUrl(val url: String) : DetectedImport

    object Unknown : DetectedImport
}

object ImportRequests {

    /**
     * Single entry point for the Import dialog: decides whether the text is
     * server link(s) or a subscription URL.
     */
    fun detect(text: String): DetectedImport {
        val tokens = text.split(Regex("\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return DetectedImport.Unknown
        val links = tokens.filter { isShareLink(it) }
        if (links.isNotEmpty()) return DetectedImport.Links(links.distinct())
        if (tokens.size == 1) {
            val value = tokens[0]
            if (value.startsWith("http://", ignoreCase = true) || value.startsWith("https://", ignoreCase = true)) {
                return DetectedImport.SubscriptionUrl(value)
            }
        }
        return DetectedImport.Unknown
    }

    private fun isShareLink(token: String): Boolean {
        val scheme = token.substringBefore("://", "").lowercase()
        return scheme in shareSchemes && token.length > scheme.length + 5
    }

    private val shareSchemes = setOf("vless", "trojan", "ss", "hysteria2", "hy2")

    /** Clipboard text: only a single proxy share link counts. */
    fun fromText(text: String?): ImportRequest.ShareLink? {
        val value = text?.trim() ?: return null
        if (value.length > 4000 || value.any { it == '\n' || it == ' ' }) return null
        val scheme = value.substringBefore("://", "").lowercase()
        return if (scheme in shareSchemes && value.length > scheme.length + 5) {
            ImportRequest.ShareLink(value)
        } else {
            null
        }
    }

    /** Links opened from outside the app (browser, chat, QR scanner). */
    fun fromUri(uri: Uri): ImportRequest? {
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme in shareSchemes) return ImportRequest.ShareLink(uri.toString())
        val url: String? = when (scheme) {
            "v2rayng", "clash", "clashmeta", "sing-box" -> uri.getQueryParameter("url")
            "hiddify" -> uri.toString().substringAfter("hiddify://import/", "")
                .substringBefore('#')
                .ifBlank { uri.getQueryParameter("url").orEmpty() }
            else -> null
        }
        val clean = url?.trim().orEmpty()
        if (!clean.startsWith("http://", true) && !clean.startsWith("https://", true)) return null
        val name = uri.getQueryParameter("name") ?: uri.fragment.orEmpty()
        return ImportRequest.SubscriptionUrl(clean, name)
    }
}
