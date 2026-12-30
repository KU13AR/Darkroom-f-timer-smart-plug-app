package cz.kubav.darkroomtimer.plug

import cz.kubav.darkroomtimer.core.ExposureTiming
import cz.kubav.darkroomtimer.core.PrivateIpv4
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.Proxy
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

/** Shelly Gen2+ local HTTP RPC. */
class ShellyRpcPlugClient(
    private val ip: String,
    socketFactory: SocketFactory = SocketFactory.getDefault(),
    private val port: Int = 80,
    private val allowLoopback: Boolean = false,
) : EnlargerPlugClient {
    override val simulated = false

    private val http = OkHttpClient.Builder()
        .socketFactory(socketFactory)
        .proxy(Proxy.NO_PROXY)
        .followRedirects(false)
        .retryOnConnectionFailure(false)
        .connectTimeout(1500, TimeUnit.MILLISECONDS)
        .readTimeout(2000, TimeUnit.MILLISECONDS)
        .writeTimeout(1500, TimeUnit.MILLISECONDS)
        .callTimeout(3000, TimeUnit.MILLISECONDS)
        .build()

    private val urgentHttp = http.newBuilder()
        .callTimeout(URGENT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .build()

    override suspend fun deviceInfo(): DeviceInfo {
        val json = try {
            get("rpc/Shelly.GetDeviceInfo")
        } catch (e: PlugException) {
            if (e.error != PlugError.UNSUPPORTED) throw e
            // Gen1 devices have no /rpc; their /shelly answer carries no "gen" field.
            get("shelly")
        }
        return DeviceInfo(
            gen = json.primitive("gen")?.intOrNull ?: 1,
            authEnabled = json.boolean("auth_en") ?: false,
            model = json.primitive("model")?.contentOrNull,
            firmware = json.primitive("ver")?.contentOrNull,
        )
    }

    override suspend fun switchOn(toggleAfterSeconds: Double): Boolean {
        val body = buildJsonObject {
            put("id", 0)
            put("on", true)
            put("toggle_after", ExposureTiming.round2(toggleAfterSeconds))
        }
        return post("Switch.Set", body).boolean("was_on") ?: throw missing("was_on")
    }

    override suspend fun switchOff(urgent: Boolean) {
        val body = buildJsonObject {
            put("id", 0)
            put("on", false)
        }
        post("Switch.Set", body, if (urgent) urgentHttp else http)
    }

    override suspend fun status(urgent: Boolean): SwitchStatus {
        val json = get("rpc/Switch.GetStatus?id=0", if (urgent) urgentHttp else http)
        return SwitchStatus(
            output = json.boolean("output") ?: throw missing("output"),
            apower = json.primitive("apower")?.doubleOrNull,
            timerDuration = json.primitive("timer_duration")?.doubleOrNull,
        )
    }

    override suspend fun config(): SwitchConfig {
        val json = get("rpc/Switch.GetConfig?id=0")
        return SwitchConfig(
            autoOn = json.boolean("auto_on") ?: false,
            autoOff = json.boolean("auto_off") ?: false,
            initialState = json.primitive("initial_state")?.contentOrNull,
        )
    }

    override suspend fun disableAutoTimers() = setSwitchConfig(
        buildJsonObject {
            put("auto_on", false)
            put("auto_off", false)
        },
    )

    override suspend fun setInitialStateOff() =
        setSwitchConfig(buildJsonObject { put("initial_state", "off") })

    override suspend fun setLed(on: Boolean): Boolean {
        val leds = readLeds() ?: return false
        if (ledsMatch(leds, on)) return true
        val body = buildJsonObject {
            putJsonObject("config") {
                putJsonObject("leds") {
                    put("mode", if (on) "switch" else "off")
                    if (on) {
                        putJsonObject("colors") {
                            putJsonObject("switch:0") {
                                put("on", DIM_RED)
                                put("off", DIM_RED)
                            }
                        }
                    }
                }
            }
        }
        post("PLUGS_UI.SetConfig", body)
        val saved = readLeds() ?: return false
        if (!ledsMatch(saved, on)) throw PlugException(PlugError.BAD_RESPONSE, "LED not saved")
        return true
    }

    /** Null when the plug has no LED settings. */
    private suspend fun readLeds(): JsonObject? = try {
        get("rpc/PLUGS_UI.GetConfig")["leds"] as? JsonObject
    } catch (e: PlugException) {
        if (e.error != PlugError.UNSUPPORTED && e.error != PlugError.BAD_RESPONSE) throw e
        null
    }

    /** The plug stores its settings in flash, so nothing is written when they already fit. */
    private fun ledsMatch(leds: JsonObject, on: Boolean): Boolean {
        val mode = leds.primitive("mode")?.contentOrNull
        if (!on) return mode == "off"
        val colors = (leds["colors"] as? JsonObject)?.get("switch:0") as? JsonObject
        return mode == "switch" && listOf("on", "off").all { isDimRed(colors?.get(it) as? JsonObject) }
    }

    private fun isDimRed(color: JsonObject?): Boolean {
        val rgb = (color?.get("rgb") as? JsonArray)?.map { (it as? JsonPrimitive)?.doubleOrNull }
        return rgb == listOf(100.0, 0.0, 0.0) &&
            color.primitive("brightness")?.doubleOrNull == LED_BRIGHTNESS.toDouble()
    }

    private suspend fun setSwitchConfig(config: JsonObject) {
        val body = buildJsonObject {
            put("id", 0)
            put("config", config)
        }
        post("Switch.SetConfig", body)
    }

    private suspend fun get(path: String, client: OkHttpClient = http): JsonObject =
        execute(client, Request.Builder().url(url(path)).build())

    private suspend fun post(
        method: String,
        body: JsonObject,
        client: OkHttpClient = http,
    ): JsonObject = execute(
        client,
        Request.Builder()
            .url(url("rpc/$method"))
            .post(body.toString().toRequestBody(JSON_TYPE))
            .build(),
    )

    private fun url(path: String): HttpUrl {
        if (!PrivateIpv4.isAllowed(ip, allowLoopback)) {
            throw PlugException(PlugError.NOT_SENT, "address not allowed")
        }
        return HttpUrl.Builder().scheme("http").host(ip).port(port).build()
            .resolve("/$path") ?: throw PlugException(PlugError.NOT_SENT, "bad path")
    }

    private suspend fun execute(client: OkHttpClient, request: Request): JsonObject {
        val (code, text) = try {
            client.newCall(request).await()
        } catch (e: ConnectException) {
            throw PlugException(PlugError.NOT_SENT, "cannot connect", e)
        } catch (e: NoRouteToHostException) {
            throw PlugException(PlugError.NOT_SENT, "no route", e)
        } catch (e: IOException) {
            throw PlugException(PlugError.NO_RESPONSE, "no response", e)
        }
        when (code) {
            in 200..299 -> Unit
            401 -> throw PlugException(PlugError.AUTH, "login required")
            404 -> throw PlugException(PlugError.UNSUPPORTED, "not found")
            else -> throw PlugException(PlugError.BAD_RESPONSE, "HTTP $code")
        }
        val json = try {
            Json.parseToJsonElement(text) as? JsonObject
        } catch (e: IllegalArgumentException) {
            throw PlugException(PlugError.BAD_RESPONSE, "not JSON", e)
        } ?: throw PlugException(PlugError.BAD_RESPONSE, "not an object")
        if (json["error"] is JsonObject) throw PlugException(PlugError.BAD_RESPONSE, "RPC error")
        // The method endpoints answer with the bare result; the docs also show an envelope.
        return json["result"] as? JsonObject ?: json["params"] as? JsonObject ?: json
    }

    private suspend fun Call.await(): Pair<Int, String> = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                val result = try {
                    response.use { it.code to it.body.string() }
                } catch (e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                    return
                }
                if (cont.isActive) cont.resume(result)
            }
        })
    }

    private fun JsonObject.primitive(key: String) = this[key] as? JsonPrimitive
    private fun JsonObject.boolean(key: String) = primitive(key)?.booleanOrNull
    private fun missing(field: String) =
        PlugException(PlugError.BAD_RESPONSE, "missing $field")

    private companion object {
        const val URGENT_TIMEOUT_MS = 800L
        const val LED_BRIGHTNESS = 10
        val DIM_RED = buildJsonObject {
            putJsonArray("rgb") {
                add(100)
                add(0)
                add(0)
            }
            put("brightness", LED_BRIGHTNESS)
        }
        val JSON_TYPE = "application/json".toMediaType()
    }
}
