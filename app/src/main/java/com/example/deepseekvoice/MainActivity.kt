package com.example.deepseekvoice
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
    private lateinit var player: AudioPlayer
    private var recording = false

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        setContentView(R.layout.activity_main)
        keyInput = findViewById(R.id.keyInput)
        status = findViewById(R.id.status)
        result = findViewById(R.id.result)
        recorder = Recorder(this)
        player = AudioPlayer(this)

        if (KeyStoreHelper.hasKey()) keyInput.setText("saved")

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            val k = keyInput.text?.toString()?.trim().orEmpty()
            if (k.isBlank()) { toast("请输入 Key"); return@setOnClickListener }
            if (k == "saved") { toast("已保存，无需重复"); return@setOnClickListener }
            status.text = "验证中…"
            lifecycleScope.launch {
                ApiClient.validate(k).fold(
                    { KeyStoreHelper.saveKey(k); status.text = "Key 已保存并验证通过" },
                    { status.text = "验证失败：${it.message}" }
                )
            }
        }
        findViewById<Button>(R.id.btnClear).setOnClickListener {
            KeyStoreHelper.clear(); keyInput.setText(""); status.text = "已清除 Key"
        }

        val btnRec = findViewById<Button>(R.id.btnRecord)
        btnRec.setOnClickListener {
            if (!recorder.hasPermission()) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
                return@setOnClickListener
            }
            if (!KeyStoreHelper.hasKey()) { toast("请先填写并保存 Key"); return@setOnClickListener }
            if (!recording) {
                recording = true; btnRec.text = "松开停止"
                recorder.start(File(cacheDir, "rec.pcm"))
                status.text = "录音中…（最长 120 秒）"
            } else {
                recording = false; btnRec.text = getString(R.string.record)
                val wav = recorder.stop() ?: run { status.text = "录音失败"; return@setOnClickListener }
                status.text = "识别中…"
                lifecycleScope.launch {
                    try {
                        val text = ApiClient.asr(wav)
                        result.text = "你说：$text"
                        status.text = "合成语音…"
                        player.play(ApiClient.tts(text)) { status.text = "就绪" }
                        status.text = "播放中…"
                    } catch (e: Exception) { status.text = "错误：${e.message}" }
                }
            }
        }
    }
    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
}
