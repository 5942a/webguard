package com.example.voiceapp

import android.Manifest
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var keyInput: TextInputEditText
    private lateinit var status: TextView
    private lateinit var result: TextView
    private lateinit var recorder: Recorder
    private var recording = false

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setContentView(R.layout.activity_main)
        keyInput = findViewById(R.id.keyInput)
        status = findViewById(R.id.status)
        result = findViewById(R.id.result)
        recorder = Recorder(this)

        if (KeyStore.has(this)) keyInput.setText("已保存")

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            val k = keyInput.text?.toString()?.trim().orEmpty()
            if (k.isEmpty() || k == "已保存") { toast("请输入 Key"); return@setOnClickListener }
            status.text = "验证中…"
            lifecycleScope.launch {
                if (ApiClient.validate(k)) {
                    KeyStore.save(this@MainActivity, k); status.text = "保存成功"
                } else status.text = "验证失败"
            }
        }

        findViewById<Button>(R.id.btnClear).setOnClickListener {
            KeyStore.clear(this); keyInput.setText(""); status.text = "已清除"
        }

        val btn = findViewById<Button>(R.id.btnRecord)
        btn.setOnClickListener {
            if (!recorder.hasPerm()) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
                return@setOnClickListener
            }
            val key = KeyStore.get(this)
            if (key.isNullOrBlank()) { toast("请先保存 Key"); return@setOnClickListener }
            if (!recording) {
                recording = true; btn.text = "松开停止"
                recorder.start(); status.text = "录音中…"
            } else {
                recording = false; btn.text = getString(R.string.record)
                val wav = recorder.stop(); status.text = "识别中…"
                lifecycleScope.launch {
                    try {
                        val t = ApiClient.asr(key, wav)
                        result.text = "你说：$t"
                        status.text = "思考中…"
                        result.text = "你说：$t\n\n回复：${ApiClient.chat(key, t)}"
                        status.text = "就绪"
                    } catch (e: Exception) { status.text = "错误：${e.message}" }
                }
            }
        }
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
}
