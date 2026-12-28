package dev.flondy.snapchronik.ui

import java.net.HttpURLConnection
import java.net.URL

/**
 * 1.2.0 „Vom PC laden“: Snap Chronik für Windows stellt die Chronik im WLAN bereit (Aufs Handy).
 * Die Android-App lädt Index, Vorschaubilder und Fotos direkt von dort – nichts muss aufs Handy kopiert werden.
 * Schlüssel je Adresse (host:port), gesendet als Header X-SC-Key.
 */
object PcLink {
    val keys = java.util.concurrent.ConcurrentHashMap<String, String>()
    fun hostOf(url: String) = runCatching { URL(url).let { it.host + ":" + it.port } }.getOrDefault("")
    /** "http://192.168.0.5:8765/?k=abc" → (Basis, Schlüssel) */
    fun parse(link: String): Pair<String, String>? {
        val m = Regex("^(https?://[^/?#]+)(?:/[^?#]*)?(?:\\?(?:.*&)?k=([A-Za-z0-9]+))?").find(link.trim()) ?: return null
        val key = m.groupValues[2]; if (key.isEmpty()) return null
        return m.groupValues[1] to key
    }
    fun open(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 6000; readTimeout = 20000; keys[hostOf(url)]?.let { setRequestProperty("X-SC-Key", it) }
    }
    fun get(url: String): String? = open(url).run { try { if (responseCode == 200) inputStream.use { it.reader().readText() } else null } finally { disconnect() } }
    fun bytes(url: String): ByteArray? = open(url).run { try { if (responseCode == 200) inputStream.use { it.readBytes() } else null } finally { disconnect() } }
    fun headers(url: String): Map<String, String> = keys[hostOf(url)]?.let { mapOf("X-SC-Key" to it) } ?: emptyMap()
}
