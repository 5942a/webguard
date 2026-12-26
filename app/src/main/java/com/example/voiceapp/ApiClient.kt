package com.example.voiceapp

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

object ApiClient {
    private const val BASE = "https://api.deepseek.com"
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun validate(key: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val body = "{\"model\":\"deepseek-chat\",\"messages\":[{\"role\":\"user\",\"content\":\"hi\"}],\"max_tokens\":1}"
            val req = Request.Builder().url("$BASE/v1/chat/completions")
                .header("Authorization", "Bearer $key")
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()
            http.newCall(req).execute().use { it.isSuccessful }
        } catch (e: Exception) { false }
    }

    suspend fun asr(key: String, wav: File): String = withContext(Dispatchers.IO) {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", "a.wav", wav.asRequestBody("audio/wav".toMediaType()))
            .addFormDataPart("model", "whisper-1")
            .build()
        val req = Request.Builder().url("$BASE/v1/audio/transcriptions")
            .header("Authorization", "Bearer $key").post(body).build()
        http.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw Exception("ASR ${r.code}")
            JSONObject(r.body!!.string()).getString("text")
        }
    }

    suspend fun chat(key: String, q: String): String = withContext(Dispatchers.IO) {
        val body = JSONObject().put("model", "deepseek-chat")
            .put("messages", org.json.JSONArray()
                .put(JSONObject().put("role", "user").put("content", q))).toString()
        val req = Request.Builder().url("$BASE/v1/chat/completions")
            .header("Authorization", "Bearer $key")
            .post(body.toRequestBody("application/json".toMediaType())).build()
        http.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw Exception("Chat ${r.code}")
            r.body!!.string().let { JSONObject(it)
                .getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content") }
        }
    }
}
