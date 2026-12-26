package com.example.deepseekvoice
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import java.io.File

class AudioPlayer(private val ctx: Context) {
    private var mp: MediaPlayer? = null
    fun play(wav: ByteArray, onDone: () -> Unit = {}) {
        stop()
        val f = File(ctx.cacheDir, "tts.wav").apply { writeBytes(wav) }
        mp = MediaPlayer().apply {
            setAudioAttributes(AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .setUsage(AudioAttributes.USAGE_MEDIA).build())
            setDataSource(f.absolutePath)
            setOnCompletionListener { onDone() }
            prepare(); start()
        }
    }
    fun stop() { mp?.let { if (it.isPlaying) it.stop(); it.release() }; mp = null }
}
