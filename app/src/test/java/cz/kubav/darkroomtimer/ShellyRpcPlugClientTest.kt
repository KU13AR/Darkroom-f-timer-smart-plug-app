package cz.kubav.darkroomtimer

import cz.kubav.darkroomtimer.plug.DeviceInfo
import cz.kubav.darkroomtimer.plug.PlugError
import cz.kubav.darkroomtimer.plug.PlugException
import cz.kubav.darkroomtimer.plug.ShellyRpcPlugClient
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ShellyRpcPlugClientTest {
    private val server = MockWebServer()
    private lateinit var client: ShellyRpcPlugClient

    @Before
    fun setUp() {
        server.start(java.net.InetAddress.getByName("127.0.0.1"), 0)
        client = ShellyRpcPlugClient("127.0.0.1", port = server.port, allowLoopback = true)
    }

    @After
    fun tearDown() = server.shutdown()

    private fun reply(body: String, code: Int = 200) =
        server.enqueue(MockResponse().setResponseCode(code).setBody(body))

    private suspend fun errorOf(block: suspend () -> Unit): PlugError? = try {
        block()
        null
    } catch (e: PlugException) {
        e.error
    }

    @Test
    fun exposureRequestCarriesFractionalSeconds() = runBlocking {
        for ((seconds, json) in listOf(0.5 to "0.5", 1.25 to "1.25", 14.142135 to "14.14")) {
            reply("""{"was_on":false}""")
            assertFalse(client.switchOn(seconds))
            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/rpc/Switch.Set", request.path)
            assertEquals(
                Json.parseToJsonElement("""{"id":0,"on":true,"toggle_after":$json}"""),
                Json.parseToJsonElement(request.body.readUtf8()),
            )
        }
    }

    @Test
    fun wasOnIsReadBareAndEnveloped() = runBlocking {
        reply("""{"was_on":true}""")
        assertTrue(client.switchOn(1.0))
        reply("""{"id":1,"src":"x","result":{"was_on":true}}""")
        assertTrue(client.switchOn(1.0))
    }

    @Test
    fun offRequest() = runBlocking {
        reply("""{"was_on":true}""")
        client.switchOff()
        assertEquals("""{"id":0,"on":false}""", server.takeRequest().body.readUtf8())
    }

    @Test
    fun statusWithAndWithoutOptionalFields() = runBlocking {
        reply("""{"id":0,"output":true,"apower":148.2,"timer_started_at":1626935739.79,"timer_duration":14.14}""")
        val full = client.status()
        assertTrue(full.output)
        assertEquals(148.2, full.apower!!, 0.0)
        assertEquals(14.14, full.timerDuration!!, 0.0)
        assertEquals("/rpc/Switch.GetStatus?id=0", server.takeRequest().path)
        reply("""{"id":0,"output":false}""")
        val bare = client.status()
        assertFalse(bare.output)
        assertNull(bare.apower)
        assertNull(bare.timerDuration)
    }

    @Test
    fun missingOutputIsAnErrorNotOff() = runBlocking {
        reply("""{"id":0}""")
        assertEquals(PlugError.BAD_RESPONSE, errorOf { client.status() })
    }

    @Test
    fun recognisesGenerations() = runBlocking {
        reply("""{"id":"shellyplugmg3-x","model":"S3PL-00112EU","ver":"1.4.4","gen":3,"auth_en":false,"auth_domain":null}""")
        assertEquals(DeviceInfo(3, false, "S3PL-00112EU", "1.4.4"), client.deviceInfo())
        reply("Not Found", 404)
        reply("""{"type":"SHPLG-S","mac":"X","auth":false}""")
        assertEquals(1, client.deviceInfo().gen)
    }

    @Test
    fun configAndPlugSettings() = runBlocking {
        reply("""{"id":0,"auto_on":false,"auto_off":true,"initial_state":"restore_last"}""")
        val config = client.config()
        assertTrue(config.autoOff)
        assertFalse(config.autoOn)
        assertEquals("restore_last", config.initialState)
        server.takeRequest()
        reply("""{"restart_required":false}""")
        client.setInitialStateOff()
        assertEquals(
            """{"id":0,"config":{"initial_state":"off"}}""",
            server.takeRequest().body.readUtf8(),
        )
    }

    @Test
    fun ledIsCheckedBeforeWriting() = runBlocking {
        reply("""{"leds":{"mode":"power"}}""")
        reply("""{"restart_required":false}""")
        reply("""{"leds":{"mode":"off"}}""")
        assertTrue(client.setLed(false))
        assertEquals("/rpc/PLUGS_UI.GetConfig", server.takeRequest().path)
        assertEquals("""{"config":{"leds":{"mode":"off"}}}""", server.takeRequest().body.readUtf8())
        reply("No handler", 404)
        assertFalse(client.setLed(false))
        assertEquals(4, server.requestCount)
    }

    @Test
    fun ledComesBackOnInDimRed() = runBlocking {
        val red = """{"rgb":[100,0,0],"brightness":10}"""
        val done = """{"leds":{"mode":"switch","colors":{"switch:0":{"on":$red,"off":$red},"power":{"brightness":100}}}}"""
        reply("""{"leds":{"mode":"off"}}""")
        reply("""{"restart_required":false}""")
        reply(done)
        assertTrue(client.setLed(true))
        server.takeRequest()
        assertEquals(
            """{"config":{"leds":{"mode":"switch","colors":{"switch:0":{"on":$red,"off":$red}}}}}""",
            server.takeRequest().body.readUtf8(),
        )
        // Already red: nothing is written again.
        reply(done.replace("100,0,0", "100.0,0,0"))
        assertTrue(client.setLed(true))
        assertEquals(4, server.requestCount)
    }

    @Test
    fun ledThatDoesNotChangeIsReported() = runBlocking {
        repeat(3) { reply("""{"leds":{"mode":"off"}}""") }
        assertEquals(PlugError.BAD_RESPONSE, errorOf { client.setLed(true) })
    }

    @Test
    fun unauthorizedIsReported() = runBlocking {
        reply("", 401)
        assertEquals(PlugError.AUTH, errorOf { client.switchOn(1.0) })
        assertEquals(1, server.requestCount)
    }

    @Test
    fun lostExposureResponseIsNeverRetried() = runBlocking {
        // Warm up a pooled connection: OkHttp's own retry logic targets exactly this case.
        reply("""{"output":false}""")
        client.status()
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST))
        assertEquals(PlugError.NO_RESPONSE, errorOf { client.switchOn(1.0) })
        delay(300)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun closedPortMeansNotSent() = runBlocking {
        val port = server.port
        server.shutdown()
        val dead = ShellyRpcPlugClient("127.0.0.1", port = port, allowLoopback = true)
        assertTrue(errorOf { dead.switchOn(1.0) } in setOf(PlugError.NOT_SENT, PlugError.NO_RESPONSE))
    }

    @Test
    fun stopUsesTheShortTimeout() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        val begin = System.nanoTime()
        assertEquals(PlugError.NO_RESPONSE, errorOf { client.switchOff() })
        val ms = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - begin)
        assertTrue("took $ms ms", ms in 700..1500)
    }

    @Test
    fun cancellingAbortsTheRequestAtOnce() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        val call = async { client.switchOn(1.0) }
        delay(200)
        val begin = System.nanoTime()
        call.cancelAndJoin()
        // Well below the 2000 ms read timeout, with slack for a busy build machine.
        assertTrue(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - begin) < 1000)
    }

    @Test
    fun redirectsAreNotFollowed() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(302).setHeader("Location", "http://8.8.8.8/"))
        assertEquals(PlugError.BAD_RESPONSE, errorOf { client.status() })
    }

    @Test
    fun publicAddressesAndLoopbackAreRefused() = runBlocking {
        for (ip in listOf("8.8.8.8", "example.com", "127.0.0.1")) {
            assertEquals(PlugError.NOT_SENT, errorOf { ShellyRpcPlugClient(ip).status() })
        }
    }
}
