package com.example.deepseekvoice
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
object KeyStoreHelper {
    private const val FILE = "secure_prefs"
    private const val KEY = "deepseek_api_key"
    private val prefs by lazy {
        val mk = MasterKey.Builder(App.instance).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        EncryptedSharedPreferences.create(App.instance, FILE, mk,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)
    }
    fun getKey(): String? = prefs.getString(KEY, null)
    fun saveKey(k: String) = prefs.edit().putString(KEY, k.trim()).apply()
    fun clear() = prefs.edit().clear().apply()
    fun hasKey() = !getKey().isNullOrBlank()
}
