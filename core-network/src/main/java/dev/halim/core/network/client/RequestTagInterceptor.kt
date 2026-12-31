package dev.halim.core.network.client

import android.net.TrafficStats
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Re-tags the connection's socket with the category of each request, so `dumpsys netstats` splits
 * the app's API bytes into [NetworkTag] categories. The socket keeps the tag until the next request
 * re-tags it, so the bytes of a request count under its own category.
 *
 * Exact on HTTP/1.1, where one connection carries one request at a time. Under HTTP/2 concurrent
 * streams share a socket, so a request's bytes can count under the category of a request that
 * started on the same connection a moment later or earlier: the split is approximate.
 */
class RequestTagInterceptor : Interceptor {

  override fun intercept(chain: Interceptor.Chain): Response {
    val socket = chain.connection()?.socket()
    if (socket == null || socket.isClosed) return chain.proceed(chain.request())
    val tag = categoryFor(chain.request().url.encodedPath)
    val previous = TrafficStats.getAndSetThreadStatsTag(tag)
    try {
      TrafficStats.tagSocket(socket)
    } catch (_: Exception) {
      // Tagging is accounting only; a failure must never fail the request.
    } finally {
      TrafficStats.setThreadStatsTag(previous)
    }
    return chain.proceed(chain.request())
  }

  companion object {
    /** The tag for a request to [path] (an encoded URL path, e.g. `/api/me/progress/ID`). */
    fun categoryFor(path: String): Int {
      val p = path.trimStart('/')
      return when {
        p == "login" || p == "logout" || p.startsWith("auth/") || p == "api/authorize" ->
          NetworkTag.AUTH
        p.startsWith("api/items/") && p.endsWith("/cover") -> NetworkTag.COVER
        p.startsWith("api/me/progress") ||
          p.startsWith("api/session/") ||
          p.startsWith("api/sessions") -> NetworkTag.PROGRESS
        p.startsWith("api/users") ||
          p.startsWith("api/tags") ||
          p.startsWith("api/backups") ||
          p.startsWith("api/api-keys") ||
          p.startsWith("api/tasks") ||
          p.startsWith("api/filesystem") -> NetworkTag.ADMIN
        else -> NetworkTag.SYNC
      }
    }
  }
}
