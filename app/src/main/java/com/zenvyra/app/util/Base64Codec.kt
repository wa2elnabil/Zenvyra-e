package com.zenvyra.app.util

/**
 * Dependency-free Base64 codec.
 *
 * Android's [android.util.Base64] is unavailable in local JVM unit tests while
 * [java.util.Base64] only exists from API 26. This implementation accepts both
 * standard and URL-safe alphabets, tolerates whitespace and missing padding,
 * and returns null for malformed input.
 */
object Base64Codec {
    private const val ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    fun decode(input: String): ByteArray? {
        val compact = input.filterNot { it.isWhitespace() }.trimEnd('=')
        if (compact.isEmpty()) return ByteArray(0)
        if (compact.length % 4 == 1) return null

        val output = ByteArray(compact.length * 3 / 4)
        var outputIndex = 0
        var buffer = 0
        var bits = 0
        for (char in compact) {
            val value = when (char) {
                '-' -> 62
                '_' -> 63
                else -> ALPHABET.indexOf(char)
            }
            if (value < 0) return null
            buffer = (buffer shl 6) or value
            bits += 6
            if (bits >= 8) {
                bits -= 8
                output[outputIndex++] = ((buffer shr bits) and 0xFF).toByte()
            }
        }
        return if (outputIndex == output.size) output else output.copyOf(outputIndex)
    }

    fun decodeUtf8(input: String): String? = decode(input)?.toString(Charsets.UTF_8)

    fun looksLikeBase64(value: String): Boolean {
        val compact = value.filterNot { it.isWhitespace() }
        if (compact.length < 4) return false
        return compact.all { it.isLetterOrDigit() || it == '+' || it == '/' || it == '-' || it == '_' || it == '=' }
    }
}
