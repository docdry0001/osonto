package com.emergent.stryker.tools

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.concurrent.TimeUnit

/**
 * Network probing primitives — all pure coroutine code, no permissions
 * beyond INTERNET. None of these require root.
 */
object NetworkTools {

    // ------ HTTP probe ------------------------------------------------------

    data class HttpProbe(
        val url: String,
        val status: Int?,
        val finalUrl: String?,
        val server: String?,
        val contentType: String?,
        val contentLength: Long?,
        val latencyMs: Long,
        val error: String? = null,
    )

    private val http by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun httpProbe(rawUrl: String): HttpProbe = withContext(Dispatchers.IO) {
        val url = normalizeUrl(rawUrl)
        val req = Request.Builder().url(url).head().build()
        val started = System.nanoTime()
        try {
            http.newCall(req).execute().use { resp ->
                HttpProbe(
                    url = url,
                    status = resp.code,
                    finalUrl = resp.request.url.toString(),
                    server = resp.header("Server"),
                    contentType = resp.header("Content-Type"),
                    contentLength = resp.header("Content-Length")?.toLongOrNull(),
                    latencyMs = elapsedMs(started),
                )
            }
        } catch (t: Throwable) {
            HttpProbe(
                url = url,
                status = null,
                finalUrl = null,
                server = null,
                contentType = null,
                contentLength = null,
                latencyMs = elapsedMs(started),
                error = t::class.java.simpleName + ": " + (t.message ?: ""),
            )
        }
    }

    private fun normalizeUrl(raw: String): String {
        val t = raw.trim()
        return when {
            t.startsWith("http://", true) || t.startsWith("https://", true) -> t
            else -> "https://$t"
        }
    }

    // ------ TCP port scan ---------------------------------------------------

    data class PortProbe(val port: Int, val open: Boolean, val latencyMs: Long)

    val COMMON_PORTS = listOf(
        21, 22, 23, 25, 53, 80, 110, 143, 443, 465, 587, 993, 995,
        3306, 3389, 5432, 5900, 6379, 8080, 8443, 9000, 9090, 27017,
    )

    suspend fun portScan(
        host: String,
        ports: List<Int> = COMMON_PORTS,
        timeoutMs: Int = 800,
        parallelism: Int = 16,
    ): List<PortProbe> = coroutineScope {
        val cleanHost = host.trim().removePrefix("http://").removePrefix("https://").substringBefore('/').substringBefore(':')
        val chunks = ports.chunked(
            (ports.size + parallelism - 1).coerceAtLeast(1) / parallelism.coerceAtLeast(1)
        )
        val deferred = chunks.map { group ->
            async(Dispatchers.IO) {
                group.map { p -> probePort(cleanHost, p, timeoutMs) }
            }
        }
        deferred.flatMap { it.await() }.sortedBy { it.port }
    }

    private fun probePort(host: String, port: Int, timeoutMs: Int): PortProbe {
        val started = System.nanoTime()
        val open = Socket().use { socket ->
            runCatching { socket.connect(InetSocketAddress(host, port), timeoutMs) }.isSuccess
        }
        return PortProbe(port = port, open = open, latencyMs = elapsedMs(started))
    }

    // ------ TCP reachability ("ping") --------------------------------------

    data class Reachability(val host: String, val port: Int, val reachable: Boolean, val latencyMs: Long)

    suspend fun tcpPing(host: String, port: Int = 443, timeoutMs: Int = 2000): Reachability =
        withContext(Dispatchers.IO) {
            val started = System.nanoTime()
            val ok = Socket().use { s ->
                runCatching { s.connect(InetSocketAddress(host, port), timeoutMs) }.isSuccess
            }
            Reachability(host, port, ok, elapsedMs(started))
        }

    private fun elapsedMs(startedNs: Long): Long =
        ((System.nanoTime() - startedNs) / 1_000_000.0).toLong()

    // ------ DNS lookup ------------------------------------------------------

    data class DnsAddress(val family: String, val address: String)
    data class DnsLookup(
        val host: String,
        val addresses: List<DnsAddress>,
        val reverse: String?,
        val latencyMs: Long,
        val error: String? = null,
    )

    suspend fun dnsLookup(host: String): DnsLookup = withContext(Dispatchers.IO) {
        val cleanHost = host.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore('/')
            .substringBefore(':')
        val started = System.nanoTime()
        try {
            val all = InetAddress.getAllByName(cleanHost)
            val addrs = all.map { addr ->
                val fam = when (addr) {
                    is Inet4Address -> "A"
                    is Inet6Address -> "AAAA"
                    else -> "?"
                }
                DnsAddress(family = fam, address = addr.hostAddress ?: "?")
            }
            val reverse = runCatching {
                val canonical = all.first().canonicalHostName
                if (canonical == all.first().hostAddress) null else canonical
            }.getOrNull()
            DnsLookup(
                host = cleanHost,
                addresses = addrs,
                reverse = reverse,
                latencyMs = elapsedMs(started),
            )
        } catch (t: Throwable) {
            DnsLookup(
                host = cleanHost,
                addresses = emptyList(),
                reverse = null,
                latencyMs = elapsedMs(started),
                error = t::class.java.simpleName + ": " + (t.message ?: ""),
            )
        }
    }

    // ------ Hop-count probe (traceroute-ish, no root) ----------------------

    data class HopProbe(val ttl: Int, val reachable: Boolean, val latencyMs: Long)
    data class HopCount(
        val host: String,
        val minTtl: Int?,
        val maxHops: Int,
        val probes: List<HopProbe>,
        val error: String? = null,
    )

    /**
     * Pseudo-traceroute that does NOT require root: calls
     * `InetAddress.isReachable(nif, ttl, timeout)` for increasing TTLs and
     * records the smallest TTL that succeeds. Intermediate hop IPs cannot
     * be retrieved without raw sockets (CAP_NET_RAW), so we report hop
     * *count* only. This is still useful for path-length changes, NAT
     * detection and connectivity sanity checks.
     */
    suspend fun hopCount(
        host: String,
        maxHops: Int = 20,
        perHopTimeoutMs: Int = 1200,
    ): HopCount = withContext(Dispatchers.IO) {
        val cleanHost = host.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore('/')
            .substringBefore(':')
        val addr = runCatching { InetAddress.getByName(cleanHost) }.getOrElse { t ->
            return@withContext HopCount(
                host = cleanHost,
                minTtl = null,
                maxHops = maxHops,
                probes = emptyList(),
                error = t::class.java.simpleName + ": " + (t.message ?: ""),
            )
        }
        val nif: NetworkInterface? = runCatching { NetworkInterface.getByInetAddress(addr) }.getOrNull()
        val probes = mutableListOf<HopProbe>()
        var minTtl: Int? = null
        for (ttl in 1..maxHops) {
            val started = System.nanoTime()
            val ok = runCatching { addr.isReachable(nif, ttl, perHopTimeoutMs) }.getOrDefault(false)
            val latency = elapsedMs(started)
            probes.add(HopProbe(ttl, ok, latency))
            if (ok && minTtl == null) {
                minTtl = ttl
                break
            }
        }
        HopCount(cleanHost, minTtl, maxHops, probes)
    }
}
