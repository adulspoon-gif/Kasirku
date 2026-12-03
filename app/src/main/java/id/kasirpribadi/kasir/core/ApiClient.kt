package id.kasirpribadi.kasir.core

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(message: String, val unauthorized: Boolean = false) : Exception(message)

class ApiClient {
    var baseUrl: String = ""
    var token: String? = null
    var onUnauthorized: (() -> Unit)? = null

    val gson: Gson = Gson()
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun rawRequest(method: String, path: String, jsonBody: String? = null): String = withContext(Dispatchers.IO) {
        val base = baseUrl.trimEnd('/')
        if (base.isBlank()) throw ApiException("Alamat server belum diisi.")
        val url = "$base/api$path"
        val builder = Request.Builder().url(url)
        token?.takeIf { it.isNotBlank() }?.let { builder.header("x-kasir-session", it) }

        val reqBody = jsonBody?.toRequestBody(jsonType)
        when (method) {
            "GET" -> builder.get()
            "DELETE" -> if (reqBody != null) builder.delete(reqBody) else builder.delete()
            "POST" -> builder.post(reqBody ?: "{}".toRequestBody(jsonType))
            "PUT" -> builder.put(reqBody ?: "{}".toRequestBody(jsonType))
            else -> builder.method(method, reqBody)
        }

        val resp = try {
            client.newCall(builder.build()).execute()
        } catch (e: IOException) {
            throw ApiException("Tidak bisa terhubung ke server. Periksa alamat server dan koneksi Anda.")
        }

        resp.use { r ->
            val text = r.body?.string().orEmpty()
            if (!r.isSuccessful) {
                val msg = try {
                    gson.fromJson(text, ServerError::class.java)?.error
                } catch (_: Exception) {
                    null
                }
                if (r.code == 401 && path != "/login") {
                    onUnauthorized?.invoke()
                    throw ApiException(msg ?: "Sesi berakhir. Silakan login kembali.", unauthorized = true)
                }
                throw ApiException(msg ?: "Permintaan gagal (kode ${r.code}).")
            }
            text
        }
    }

    suspend inline fun <reified T> get(path: String): T {
        val text = rawRequest("GET", path)
        val type = object : TypeToken<T>() {}.type
        return gson.fromJson(text, type)
    }

    suspend inline fun <reified T> send(method: String, path: String, body: Any): T {
        val text = rawRequest(method, path, gson.toJson(body))
        val type = object : TypeToken<T>() {}.type
        return gson.fromJson(text, type)
    }

    suspend fun sendNoResult(method: String, path: String, body: Any? = null) {
        rawRequest(method, path, body?.let { gson.toJson(it) })
    }
}
