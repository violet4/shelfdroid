package dev.halim.core.network.client

import android.net.TrafficStats
import java.net.InetAddress
import java.net.Socket
import java.net.SocketAddress
import javax.net.SocketFactory

/**
 * Traffic-stats tags, so `dumpsys netstats` splits the app's bytes into API calls and audio. Tags
 * are small positive ints; the system reserves the high range.
 */
object NetworkTag {
  /** Sockets of the API client before their first request is categorized. */
  const val API = 0x4150 // "AP"
  const val AUDIO = 0x4155 // "AU"

  // API categories, set per request by RequestTagInterceptor.
  const val SYNC = 0x5359 // "SY": libraries, items, me
  const val PROGRESS = 0x5047 // "PG": progress and listening sessions
  const val COVER = 0x434F // "CO"
  const val ADMIN = 0x4144 // "AD": users, tags, backups, tasks
  const val AUTH = 0x4154 // "AT": login, refresh, authorize
}

/**
 * Creates sockets whose bytes count under [tag] in netstats.
 *
 * `TrafficStats.tagSocket` cannot be used on a fresh `Socket()`: its file descriptor does not exist
 * until `connect`, so the call logs `tagSocketFd(-1, ...) failed with errno-9` and tags nothing,
 * with no exception. The platform instead tags a socket with the thread's tag when it creates the
 * descriptor, so [TaggedSocket] sets the thread tag around `connect`.
 */
class TaggedSocketFactory(private val tag: Int) : SocketFactory() {

  override fun createSocket(): Socket = TaggedSocket(tag)

  override fun createSocket(host: String, port: Int): Socket =
    TaggedSocket(tag).apply { connect(java.net.InetSocketAddress(host, port)) }

  override fun createSocket(
    host: String,
    port: Int,
    localHost: InetAddress,
    localPort: Int,
  ): Socket =
    TaggedSocket(tag).apply {
      bind(java.net.InetSocketAddress(localHost, localPort))
      connect(java.net.InetSocketAddress(host, port))
    }

  override fun createSocket(host: InetAddress, port: Int): Socket =
    TaggedSocket(tag).apply { connect(java.net.InetSocketAddress(host, port)) }

  override fun createSocket(
    address: InetAddress,
    port: Int,
    localAddress: InetAddress,
    localPort: Int,
  ): Socket =
    TaggedSocket(tag).apply {
      bind(java.net.InetSocketAddress(localAddress, localPort))
      connect(java.net.InetSocketAddress(address, port))
    }
}

private class TaggedSocket(private val tag: Int) : Socket() {
  override fun connect(endpoint: SocketAddress, timeout: Int) {
    val previous = TrafficStats.getAndSetThreadStatsTag(tag)
    try {
      super.connect(endpoint, timeout)
      // The descriptor exists now; tagging it explicitly does not rely on the platform tagging
      // at creation.
      TrafficStats.tagSocket(this)
    } finally {
      TrafficStats.setThreadStatsTag(previous)
    }
  }
}
