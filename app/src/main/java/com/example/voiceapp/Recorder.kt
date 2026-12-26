package com.example.voiceapp

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import kotlin.concurrent.thread

class Recorder(private val ctx: Context) {
    private val rate = 16000
    private var ar: AudioRecord? = null
    private var running = false

    fun hasPerm() =
        ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun start() {
        val min = AudioRecord.getMinBufferSize(
            rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        ar = AudioRecord(MediaRecorder.AudioSource.MIC, rate,
            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, min * 2)
        ar!!.startRecording()
        running = true
        val pcm = File(ctx.cacheDir, "rec.pcm")
        thread {
            val buf = ByteArray(min)
            FileOutputStream(pcm).use { fos ->
                while (running) {
                    val n = ar!!.read(buf, 0, buf.size)
                    if (n > 0) fos.write(buf, 0, n)
                }
            }
            toWav(pcm, File(ctx.cacheDir, "rec.wav"))
            pcm.delete()
        }
    }

    fun stop(): File {
        running = false
        try { ar?.stop() } catch (e: Exception) { }
        ar?.release()
        ar = null
        return File(ctx.cacheDir, "rec.wav")
    }

    private fun toWav(pcm: File, wav: File) {
        if (!pcm.exists()) return
        val size = pcm.length().toInt()
        RandomAccessFile(wav, "rw").use { raf ->
            raf.write("RIFF".toByteArray())
            raf.write(le(size + 36, 4))
            raf.write("WAVEfmt ".toByteArray())
            raf.write(le(16, 4)); raf.write(le(1, 2)); raf.write(le(1, 2))
            raf.write(le(rate, 4)); raf.write(le(rate * 2, 4))
            raf.write(le(2, 2)); raf.write(le(16, 2))
            raf.write("data".toByteArray()); raf.write(le(size, 4))
            pcm.inputStream().use { it.copyTo(Channels(raf)) }
        }
    }

    private class Channels(private val raf: RandomAccessFile) : java.io.OutputStream() {
        override fun write(b: ByteArray, off: Int, len: Int) = raf.write(b, off, len)
        override fun write(b: Int) = raf.write(b)
    }

    private fun le(v: Int, n: Int) = ByteArray(n) { i -> (v shr (8 * i)).toByte() }
}
