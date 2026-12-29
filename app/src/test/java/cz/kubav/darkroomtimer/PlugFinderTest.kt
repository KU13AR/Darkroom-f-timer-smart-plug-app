package cz.kubav.darkroomtimer

import cz.kubav.darkroomtimer.plug.FoundPlug
import cz.kubav.darkroomtimer.plug.PlugFinder
import javax.net.SocketFactory
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlugFinderTest {
    private val gen3 =
        """{"name":null,"id":"shellyplugmg3-aabb","mac":"AABB","model":"S3PL-00112EU","gen":3,"auth_en":false}"""

    @Test
    fun readsNameOrId() {
        assertEquals(FoundPlug("10.0.0.2", "shellyplugmg3-aabb"), PlugFinder.parse("10.0.0.2", gen3))
        val named = gen3.replace("null", "\"Enlarger\"")
        assertEquals("Enlarger", PlugFinder.parse("10.0.0.2", named)?.name)
    }

    @Test
    fun ignoresGen1AndOtherDevices() {
        assertNull(PlugFinder.parse("10.0.0.2", """{"type":"SHPLG-S","mac":"X","auth":false}"""))
        assertNull(PlugFinder.parse("10.0.0.2", "<html>printer</html>"))
        assertNull(PlugFinder.parse("10.0.0.2", "[]"))
        assertNull(PlugFinder.parse("10.0.0.2", ""))
    }

    @Test
    fun searchesOnlyTheOwnPrivateNetwork() {
        val hosts = PlugFinder.neighbours("192.168.86.23")
        assertEquals(253, hosts.size)
        assertTrue("192.168.86.1" in hosts && "192.168.86.254" in hosts)
        assertTrue("192.168.86.23" !in hosts)
        assertTrue(PlugFinder.neighbours("8.8.8.8").isEmpty())
    }

    @Test
    fun findsAPlugAmongSilentAddresses() = runBlocking {
        val server = MockWebServer()
        server.start(java.net.InetAddress.getByName("127.0.0.1"), 0)
        server.enqueue(MockResponse().setBody(gen3))
        val found = PlugFinder(SocketFactory.getDefault(), server.port)
            .search(listOf("127.0.0.1", "127.0.0.2", "127.0.0.3"))
        assertEquals(listOf(FoundPlug("127.0.0.1", "shellyplugmg3-aabb")), found)
        assertEquals("/shelly", server.takeRequest().path)
        server.shutdown()
    }
}
