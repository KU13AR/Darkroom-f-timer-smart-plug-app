package cz.kubav.darkroomtimer.plug

import cz.kubav.darkroomtimer.core.PrivateIpv4
import java.io.IOException
import java.net.Proxy
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

data class FoundPlug(val ip: String, val name: String)

/**
 * Asks every address of the phone's own /24 network for the public /shelly identity page.
 * Read-only: no command is ever sent. Runs only when the user presses FIND PLUG.
 */
class PlugFinder(socketFactory: SocketFactory, private val port: Int = 80) {
    private val http = OkHttpClient.Builder()
        .socketFactory(socketFactory)
        .proxy(Proxy.NO_PROXY)
        .followRedirects(false)
        .retryOnConnectionFailure(false)
        .connectTimeout(1200, TimeUnit.MILLISECONDS)
        .callTimeout(2500, TimeUnit.MILLISECONDS)
        .build()

    suspend fun search(hosts: List<String>): List<FoundPlug> = coroutineScope {
        val slots = Semaphore(PARALLEL)
        hosts.map { ip ->
            async(Dispatchers.IO) { slots.withPermit { runInterruptible { identify(ip) } } }
        }.awaitAll().filterNotNull()
    }

    private fun identify(ip: String): FoundPlug? = try {
        val url = HttpUrl.Builder().scheme("http").host(ip).port(port).addPathSegment("shelly").build()
        http.newCall(Request.Builder().url(url).build()).execute().use { response ->
            // Other devices may answer with anything, so never read more than a little.
            if (response.isSuccessful) parse(ip, response.peekBody(MAX_BYTES).string()) else null
        }
    } catch (_: IOException) {
        null
    }

    companion object {
        private const val PARALLEL = 48
        private const val MAX_BYTES = 8192L

        /** The other 253 addresses of the network, or nothing for a non-private address. */
        fun neighbours(ownIp: String): List<String> {
            if (!PrivateIpv4.isAllowed(ownIp)) return emptyList()
            val prefix = ownIp.substringBeforeLast('.')
            return (1..254).map { "$prefix.$it" }.filter { it != ownIp }
        }

        /** Null unless the page belongs to a Shelly of generation 2 or newer. */
        fun parse(ip: String, body: String): FoundPlug? {
            val json = try {
                Json.parseToJsonElement(body) as? JsonObject
            } catch (_: IllegalArgumentException) {
                null
            } ?: return null
            fun text(key: String) = (json[key] as? JsonPrimitive)?.contentOrNull
            val gen = (json["gen"] as? JsonPrimitive)?.intOrNull ?: return null
            val id = text("id") ?: return null
            if (gen < 2 || text("mac") == null) return null
            return FoundPlug(ip, text("name")?.takeIf { it.isNotBlank() } ?: id)
        }
    }
}
