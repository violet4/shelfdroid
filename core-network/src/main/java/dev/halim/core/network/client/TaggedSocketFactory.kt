package dev.halim.core.network.client

import android.net.TrafficStats
import android.util.Log
import java.net.InetAddress
import java.net.Socket
import java.net.SocketException
import javax.net.SocketFactory

/**
 * Traffic-stats tags, so `dumpsys netstats` splits the app's bytes into API calls and audio. Tags
 * are small positive ints; the system reserves the high range.
 */
object NetworkTag {
  const val API = 0x4150 // "AP"
  const val AUDIO = 0x4155 // "AU"
}

/** Tags every socket it creates with [tag], so its bytes show under that tag in netstats. */
class TaggedSocketFactory(
  private val tag: Int,
  private val delegate: SocketFactory = getDefault(),
) : SocketFactory() {

  override fun createSocket(): Socket = tagged(delegate.createSocket())

  override fun createSocket(host: String, port: Int): Socket =
    tagged(delegate.createSocket(host, port))

  override fun createSocket(
    host: String,
    port: Int,
    localHost: InetAddress,
    localPort: Int,
  ): Socket = tagged(delegate.createSocket(host, port, localHost, localPort))

  override fun createSocket(host: InetAddress, port: Int): Socket =
    tagged(delegate.createSocket(host, port))

  override fun createSocket(
    address: InetAddress,
    port: Int,
    localAddress: InetAddress,
    localPort: Int,
  ): Socket = tagged(delegate.createSocket(address, port, localAddress, localPort))

  private fun tagged(socket: Socket): Socket {
    // tagSocket applies the calling thread's tag.
    val previous = TrafficStats.getAndSetThreadStatsTag(tag)
    try {
      TrafficStats.tagSocket(socket)
    } catch (e: SocketException) {
      // The socket still works; only its bytes show untagged in netstats.
      Log.w("TaggedSocketFactory", "could not tag socket with $tag", e)
    } finally {
      TrafficStats.setThreadStatsTag(previous)
    }
    return socket
  }
}
