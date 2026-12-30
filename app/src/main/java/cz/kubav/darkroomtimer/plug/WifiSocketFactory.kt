package cz.kubav.darkroomtimer.plug

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import java.net.ConnectException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.Socket
import javax.net.SocketFactory

/** Opens sockets on Wi-Fi only, even when that Wi-Fi (the plug's own AP) has no internet. */
class WifiSocketFactory(
    private val connectivity: ConnectivityManager,
    /** Called on a system thread whenever Wi-Fi connects. */
    private val onConnected: () -> Unit = {},
) : SocketFactory() {
    @Volatile
    private var wifi: Network? = null

    init {
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivity.requestNetwork(
            request,
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    wifi = network
                    onConnected()
                }

                override fun onLost(network: Network) {
                    if (wifi == network) wifi = null
                }
            },
        )
    }

    /** The phone's IPv4 address on Wi-Fi, or null when Wi-Fi is not connected. */
    fun ownIp(): String? = wifi?.let { connectivity.getLinkProperties(it) }
        ?.linkAddresses
        ?.firstOrNull { it.address is Inet4Address }
        ?.address?.hostAddress

    private fun network(): Network = wifi ?: throw ConnectException("no Wi-Fi")

    override fun createSocket(): Socket = Socket().also { network().bindSocket(it) }

    override fun createSocket(host: String?, port: Int): Socket =
        network().socketFactory.createSocket(host, port)

    override fun createSocket(host: String?, port: Int, local: InetAddress?, localPort: Int): Socket =
        network().socketFactory.createSocket(host, port, local, localPort)

    override fun createSocket(host: InetAddress?, port: Int): Socket =
        network().socketFactory.createSocket(host, port)

    override fun createSocket(host: InetAddress?, port: Int, local: InetAddress?, localPort: Int): Socket =
        network().socketFactory.createSocket(host, port, local, localPort)
}
