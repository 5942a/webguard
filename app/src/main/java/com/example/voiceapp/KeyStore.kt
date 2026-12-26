package com.example.voiceapp

import android.content.Context
import android.content.SharedPreferences

object KeyStore {
    private const val F = "voice_prefs"
    private const val K = "api_key"

    private fun sp(c: Context): SharedPreferences =
        c.getSharedPreferences(F, Context.MODE_PRIVATE)

    fun get(c: Context): String? = sp(c).getString(K, null)
    fun save(c: Context, k: String) = sp(c).edit().putString(K, k.trim()).apply()
    fun clear(c: Context) = sp(c).edit().clear().apply()
    fun has(c: Context) = !get(c).isNullOrBlank()
}
