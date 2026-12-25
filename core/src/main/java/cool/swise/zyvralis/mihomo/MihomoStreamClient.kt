package cool.swise.zyvralis.mihomo

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

/**
 * Streaming endpoints of the core's External Controller.
 *
 * WebSocket frames carry the same JSON payloads as the REST endpoints and use
 * the same bearer secret.
 */
class MihomoStreamClient(
    private val endpointProvider: suspend () -> ControllerEndpoint
) {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(false)
        .build()

    /** Per-second traffic speed and cumulative totals from `/traffic`. */
    fun traffic(): Flow<TrafficResponse> = stream("/traffic", TrafficResponse.serializer())

    /** Connection snapshots pushed every [intervalMs] milliseconds. */
    fun connections(intervalMs: Long = 1000L): Flow<ConnectionsResponse> =
        stream("/connections?interval=$intervalMs", ConnectionsResponse.serializer())

    private fun <T> stream(
        path: String,
        serializer: DeserializationStrategy<T>
    ): Flow<T> = callbackFlow {
        val endpoint = endpointProvider()
        val url = ("http://127.0.0.1:${endpoint.port}$path").toHttpUrlOrNull()
            ?: throw MihomoApiError.NotRunning()
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer ${endpoint.secret}")
            .build()
        val socket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                val value = runCatching { json.decodeFromString(serializer, text) }.getOrNull() ?: return
                trySend(value)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                close()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                close()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val error = if (response?.code == 401) {
                    MihomoApiError.Unauthorized()
                } else {
                    MihomoApiError.Network(t)
                }
                close(error)
            }
        })
        awaitClose {
            socket.close(1000, null)
            socket.cancel()
        }
    }
}
