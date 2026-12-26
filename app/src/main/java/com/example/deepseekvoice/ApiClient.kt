package com.example.deepseekvoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class ApiException(val code: Int, msg: String) : Exception("HTTP $code: $msg")

object ApiClient {
    private const val BASE = "https://api.deepseek.com"
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS).build()

    private fun key(): String =
        KeyStoreHelper.getKey() ?: throw IllegalStateException("未设置 API Key")

    suspend fun validate(k: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder().url("$BASE/v1/tools/tts")
                .header("Authorization", "Bearer $k")
                .post("{\"text\":\"test\",\"voice_id\":\"stella\"}".toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { r ->
                if (r.isSuccessful) Result.success(Unit) else Result.failure(ApiException(r.code, r.body?.string().orEmpty()))
            }
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun asr(wav: File): String = withContext(Dispatchers.IO) {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", "speech.wav", wav.asRequestBody("audio/wav".toMediaType())).build()
        val req = Request.Builder().url("$BASE/v1/tools/asr")
            .header("Authorization", "Bearer ${key()}").post(body).build()
        client.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw ApiException(r.code, r.body?.string().orEmpty())
            JSONObject(r.body!!.string()).getString("text")
        }
    }

    suspend fun tts(text: String, voice: String = "stella"): ByteArray = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("text", text).put("voice_id", voice).toString()
        val req = Request.Builder().url("$BASE/v1/tools/tts")
            .header("Authorization", "Bearer ${key()}")
            .post(payload.toRequestBody("application/json".toMediaType())).build()
        client.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw ApiException(r.code, r.body?.string().orEmpty())
            r.body!!.bytes()
        }
    }
}
