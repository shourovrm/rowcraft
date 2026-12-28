package io.github.shourovrm.rowcraft.ai

import android.content.SharedPreferences
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.Executors

/** org.json does nothing in unit tests, so a test says what each line it serves stands for. */
internal class FakeJson(private val replies: Map<String, Map<String, Any?>> = emptyMap()) : AiJson {
    val written = mutableListOf<Map<String, Any>>()

    override fun write(value: Map<String, Any>): String {
        written += value
        return "{}"
    }

    override fun read(text: String): Map<String, Any?> = replies.getValue(text)
}

/** A provider on this computer. */
internal class FakeServer(handle: (HttpExchange) -> Unit) : AutoCloseable {
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    private val threads = Executors.newCachedThreadPool()

    init {
        server.createContext("/") { handle(it) }
        server.executor = threads
        server.start()
    }

    val url = "http://127.0.0.1:${server.address.port}"

    override fun close() {
        server.stop(0)
        threads.shutdownNow()
    }
}

internal fun HttpExchange.reply(body: String, status: Int = 200) {
    requestBody.readBytes()
    sendResponseHeaders(status, body.toByteArray().size.toLong())
    responseBody.use { it.write(body.toByteArray()) }
}

internal object FakeCipher : AiCipher {
    override fun encrypt(plain: String) = "locked:${plain.reversed()}"

    override fun decrypt(stored: String) =
        stored.takeIf { it.startsWith("locked:") }?.removePrefix("locked:")?.reversed()
}

internal class FakePreferences : SharedPreferences {
    val values = mutableMapOf<String, Any>()

    override fun getString(key: String, fallback: String?) = values[key] as String? ?: fallback

    override fun contains(key: String) = key in values

    override fun edit(): SharedPreferences.Editor = FakeEditor(values)

    override fun getAll(): Map<String, *> = values

    override fun getStringSet(key: String, fallback: Set<String>?) =
        (values[key] as Set<*>?)?.map { it as String }?.toSet() ?: fallback

    override fun getInt(key: String, fallback: Int) = unused()

    override fun getLong(key: String, fallback: Long) = unused()

    override fun getFloat(key: String, fallback: Float) = unused()

    override fun getBoolean(key: String, fallback: Boolean) = unused()

    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener
    ) = unused()

    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener
    ) = unused()
}

private class FakeEditor(private val values: MutableMap<String, Any>) :
    SharedPreferences.Editor {
    override fun putString(key: String, value: String?) = apply {
        if (value == null) values.remove(key) else values[key] = value
    }

    override fun remove(key: String) = apply { values.remove(key) }

    override fun apply() = Unit

    override fun commit() = true

    override fun clear() = unused()

    override fun putStringSet(key: String, value: Set<String>?) = apply {
        if (value == null) values.remove(key) else values[key] = value
    }

    override fun putInt(key: String, value: Int) = unused()

    override fun putLong(key: String, value: Long) = unused()

    override fun putFloat(key: String, value: Float) = unused()

    override fun putBoolean(key: String, value: Boolean) = unused()
}

private fun unused(): Nothing = error("Not used by the accounts")
