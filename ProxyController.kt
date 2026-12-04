package com.engemenler.network

import java.net.ServerSocket
import java.net.Socket
import java.net.InetSocketAddress
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Minimal HTTP forward proxy for trusted LAN use.
 * Supports absolute-form HTTP requests and CONNECT tunnels.
 * No authentication: do not expose it to untrusted networks.
 */
object ProxyController {
    private var server: ServerSocket? = null
    private val active = AtomicBoolean(false)
    private val pool = Executors.newCachedThreadPool()

    @Synchronized fun toggle(isRunning: Boolean, port: Int) {
        if (isRunning) stop() else start(port)
    }

    @Synchronized fun start(port: Int) {
        if (active.get() || port !in 1024..65535) return
        try {
            server = ServerSocket(port)
            active.set(true)
            pool.execute {
                while (active.get()) {
                    try {
                        val client = server?.accept() ?: break
                        pool.execute { handle(client) }
                    } catch (_: Exception) { }
                }
            }
        } catch (_: Exception) { active.set(false) }
    }

    @Synchronized fun stop() {
        active.set(false)
        try { server?.close() } catch (_: Exception) { }
        server = null
    }

    private fun handle(client: Socket) {
        client.use { c ->
            c.soTimeout = 15000
            val reader = BufferedReader(InputStreamReader(c.getInputStream()))
            val request = reader.readLine() ?: return
            val parts = request.split(" ")
            if (parts.size < 3) return
            val method = parts[0]
            val target = parts[1]
            val headers = mutableListOf<String>()
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isEmpty()) break
                headers.add(line)
            }

            if (method.equals("CONNECT", true)) {
                val hostPort = target.split(":")
                val host = hostPort[0]
                val port = hostPort.getOrNull(1)?.toIntOrNull() ?: 443
                Socket().use { remote ->
                    remote.connect(InetSocketAddress(host, port), 10000)
                    c.getOutputStream().write("HTTP/1.1 200 Connection Established\r\n\r\n".toByteArray())
                    val t1 = Thread { c.getInputStream().copyTo(remote.getOutputStream()) }
                    val t2 = Thread { remote.getInputStream().copyTo(c.getOutputStream()) }
                    t1.start(); t2.start(); t1.join(); t2.join()
                }
            } else {
                val url = java.net.URI(target)
                val host = url.host ?: headers.firstOrNull { it.startsWith("Host:", true) }?.substringAfter(":")?.trim()
                if (host.isNullOrBlank()) return
                val port = if (url.port > 0) url.port else 80
                Socket().use { remote ->
                    remote.connect(InetSocketAddress(host, port), 10000)
                    val out = remote.getOutputStream()
                    val path = (url.rawPath.ifBlank { "/" }) + (if (url.rawQuery != null) "?${url.rawQuery}" else "")
                    out.write("$method $path ${parts[2]}\r\n".toByteArray())
                    headers.filterNot { it.startsWith("Proxy-Connection:", true) }.forEach { out.write("$it\r\n".toByteArray()) }
                    out.write("\r\n".toByteArray())
                    out.flush()
                    remote.getInputStream().copyTo(c.getOutputStream())
                }
            }
        }
    }
}
