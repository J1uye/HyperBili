package com.j1uye.hyperbili.data.network

import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

object WbiSigner {

    private val MIXIN_KEY_ENC_TAB = intArrayOf(
        46, 47, 18, 2, 53, 8, 23, 32, 15, 50, 10, 31, 58, 3, 45, 35,
        27, 43, 5, 49, 33, 9, 42, 19, 29, 28, 14, 39, 12, 38, 41, 13,
        37, 48, 7, 16, 24, 55, 40, 61, 26, 17, 0, 1, 60, 51, 30, 4,
        22, 25, 54, 21, 56, 59, 6, 63, 57, 62, 11, 36, 20, 34, 44, 52
    )

    private val FILTER_REGEX = Regex("[!'()*]")

    fun getMixinKey(imgKey: String, subKey: String): String {
        val raw = imgKey + subKey
        if (raw.length < 64) return raw.take(32)
        val sb = StringBuilder(32)
        for (i in 0 until 32) {
            val idx = MIXIN_KEY_ENC_TAB[i]
            if (idx < raw.length) {
                sb.append(raw[idx])
            }
        }
        return sb.toString()
    }

    fun signParams(
        params: Map<String, String>,
        imgKey: String,
        subKey: String,
        timestampSec: Long = System.currentTimeMillis() / 1000L
    ): Map<String, String> {
        val mixinKey = getMixinKey(imgKey, subKey)
        val sorted = sortedMapOf<String, String>()
        params.forEach { (k, v) ->
            sorted[k] = v.replace(FILTER_REGEX, "")
        }
        sorted["wts"] = timestampSec.toString()

        val query = sorted.entries.joinToString("&") { (k, v) ->
            "${encodeUriComponent(k)}=${encodeUriComponent(v)}"
        }
        val wRid = md5Hex(query + mixinKey)
        val result = LinkedHashMap<String, String>(sorted.size + 1)
        result.putAll(sorted)
        result["w_rid"] = wRid
        return result
    }

    private fun encodeUriComponent(value: String): String {
        return URLEncoder.encode(value, StandardCharsets.UTF_8.name())
            .replace("+", "%20")
            .replace("%7E", "~")
    }

    private fun md5Hex(input: String): String {
        val digest = MessageDigest.getInstance("MD5")
            .digest(input.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
