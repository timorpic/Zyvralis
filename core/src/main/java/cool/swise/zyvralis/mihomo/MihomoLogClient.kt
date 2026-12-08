package cool.swise.zyvralis.mihomo

import java.util.concurrent.TimeUnit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

@Serializable
private data class LogFrame(val type: String = "", val payload: String = "")

/**
 * Streams the core's log events over the External Controller's WebSocket.
 *
 * The controller authenticates browser WebSocket upgrades with the `token`
 * query parameter, so the secret travels there rather than in a header.
 */
class MihomoLogClient {

    private val json = Json { ignoreUnknownKeys = true }
    // No ping: the core's /logs handler never answers pong, so a ping interval
    // would fail the socket every ~60s. The repository reconnects on close.
    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    fun connect(
        port: Int,
        secret: String,
        level: String,
        onOpen: () -> Unit,
        onFrame: (type: String, payload: String) -> Unit,
        onClosed: () -> Unit
    ): WebSocket {
        // OkHttp upgrades an http URL to a WebSocket; HttpUrl rejects "ws".
        val url = "http://127.0.0.1:$port/logs".toHttpUrl().newBuilder()
            .addQueryParameter("level", level)
            .addQueryParameter("token", secret)
            .build()

        val request = Request.Builder().url(url).build()
        return client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                onOpen()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                val frame = runCatching {
                    json.decodeFromString(LogFrame.serializer(), text)
                }.getOrNull() ?: return
                if (frame.payload.isNotBlank()) {
                    onFrame(frame.type, frame.payload)
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                onClosed()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                onClosed()
            }
        })
    }

    fun close(socket: WebSocket) {
        runCatching { socket.close(1000, null) }
        runCatching { socket.cancel() }
    }
}
