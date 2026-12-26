package com.example.deepseekvoice
import android.Manifest
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.content.pm.PackageManager
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.channels.Channels
import kotlin.concurrent.thread

class Recorder(private val ctx: Context) {
    companion object { const val SAMPLE_RATE = 16000 }
    private val ch = AudioFormat.CHANNEL_IN_MONO
    private val enc = AudioFormat.ENCODING_PCM_16BIT
    private var ar: AudioRecord? = null
    private var recording = false
    private var th: Thread? = null

    fun hasPermission() =
        ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun start(pcm: File) {
        val min = AudioRecord.getMinBufferSize(SAMPLE_RATE, ch, enc)
        ar = AudioRecord(MediaRecorder.AudioSource.MIC, SAMPLE_RATE, ch, enc, min * 2)
        ar!!.startRecording()
        recording = true
        th = thread {
            val buf = ByteArray(min)
            FileOutputStream(pcm).use { fos ->
                while (recording) {
                    val n = ar!!.read(buf, 0, buf.size)
                    if (n > 0) fos.write(buf, 0, n)
                }
            }
        }
    }

    fun stop(): File? {
        if (!recording) return null
        recording = false
        try { ar?.stop() } catch (e: Exception) {}
        ar?.release(); ar = null
        th?.join(2000); th = null
        val pcm = File(ctx.cacheDir, "rec.pcm")
        val wav = File(ctx.cacheDir, "rec.wav")
        if (pcm.exists()) { pcmToWav(pcm, wav); pcm.delete() }
        return if (wav.exists()) wav else null
    }

    private fun pcmToWav(pcm: File, wav: File) {
        val size = pcm.length().toInt()
        RandomAccessFile(wav, "rw").use { raf ->
            raf.setLength(44L + size)
            raf.write("RIFF".toByteArray())
            raf.write(le(36 + size, 4)); raf.write("WAVE".toByteArray())
            raf.write("fmt ".toByteArray()); raf.write(le(16, 4))
            raf.write(le(1, 2)); raf.write(le(1, 2))
            raf.write(le(SAMPLE_RATE, 4)); raf.write(le(SAMPLE_RATE * 2, 4))
            raf.write(le(2, 2)); raf.write(le(16, 2))
            raf.write("data".toByteArray()); raf.write(le(size, 4))
            raf.seek(44)
            pcm.inputStream().use { ins ->
                Channels.newOutputStream(raf.channel).use { os ->
                    val b = ByteArray(8192); var n: Int
                    while (ins.read(b).also { n = it } > 0) os.write(b, 0, n)
                }
            }
        }
    }

    private fun le(v: Int, len: Int) = ByteArray(len) { i -> (v shr (8 * i)).toByte() }
}
