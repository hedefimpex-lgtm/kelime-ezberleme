package com.arapcakelime.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Ses motoru.
 * - Piper (sherpa-onnx, cihaz içi, ücretsiz): en_female (lessac), en_male (ryan), ar_male (kareem)
 * - Arapça kadın: Piper'da yok, telefondaki ücretsiz Google Arapça sesi kullanılır.
 */
object VoiceEngine {

    const val EN_FEMALE = "en_female"
    const val EN_MALE = "en_male"
    const val AR_MALE = "ar_male"
    const val AR_FEMALE_SYSTEM = "ar_female_system"

    private const val ESPEAK_VERSION = "1"

    private val exec = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val piper = HashMap<String, OfflineTts>()
    @Volatile private var token = 0
    private var track: AudioTrack? = null

    private var sysTts: TextToSpeech? = null
    private var sysReady = false
    private var sysHasArabic = false

    fun voiceKey(arabic: Boolean, female: Boolean): String = when {
        !arabic && female -> EN_FEMALE
        !arabic -> EN_MALE
        female -> AR_FEMALE_SYSTEM
        else -> AR_MALE
    }

    fun hasPiper(ctx: Context, key: String): Boolean = try {
        ctx.assets.list("voices/$key")?.contains("model.onnx") == true
    } catch (e: Exception) { false }

    /** Ses modelini hazırlar (ilk seferde birkaç saniye sürebilir). onReady ana iş parçacığında çağrılır. */
    fun prepare(ctx: Context, key: String, onReady: (Boolean, String?) -> Unit) {
        val app = ctx.applicationContext
        if (key == AR_FEMALE_SYSTEM) {
            initSystemTts(app) { ok ->
                onReady(ok, if (ok) null else "Telefonunda Arapça Google sesi bulunamadı. Erkek sese geçebilirsin.")
            }
            return
        }
        exec.execute {
            val result = try {
                loadPiper(app, key)
                true to null
            } catch (t: Throwable) {
                false to "Ses modeli yüklenemedi: ${t.message}"
            }
            main.post { onReady(result.first, result.second) }
        }
    }

    private fun loadPiper(ctx: Context, key: String): OfflineTts {
        piper[key]?.let { return it }
        if (!hasPiper(ctx, key)) throw IllegalStateException("$key modeli APK içinde yok")
        val dataDir = ensureEspeak(ctx)
        val cfg = OfflineTtsConfig(
            model = OfflineTtsModelConfig(
                vits = OfflineTtsVitsModelConfig(
                    model = "voices/$key/model.onnx",
                    tokens = "voices/$key/tokens.txt",
                    dataDir = dataDir
                ),
                numThreads = 2,
                debug = false,
                provider = "cpu"
            )
        )
        val tts = OfflineTts(assetManager = ctx.assets, config = cfg)
        piper[key] = tts
        return tts
    }

    /** espeak-ng-data klasörünü assets'ten dosya sistemine bir kez kopyalar (Piper telaffuz verisi). */
    private fun ensureEspeak(ctx: Context): String {
        val dir = File(ctx.filesDir, "espeak-ng-data")
        val marker = File(ctx.filesDir, "espeak-ng-data.v$ESPEAK_VERSION")
        if (!marker.exists()) {
            dir.deleteRecursively()
            copyAssetDir(ctx, "espeak-ng-data", dir)
            marker.writeText("ok")
        }
        return dir.absolutePath
    }

    private fun copyAssetDir(ctx: Context, path: String, dest: File) {
        val children = ctx.assets.list(path) ?: emptyArray()
        if (children.isEmpty()) {
            dest.parentFile?.mkdirs()
            ctx.assets.open(path).use { input -> dest.outputStream().use { input.copyTo(it) } }
        } else {
            dest.mkdirs()
            for (c in children) copyAssetDir(ctx, "$path/$c", File(dest, c))
        }
    }

    private fun initSystemTts(ctx: Context, done: (Boolean) -> Unit) {
        if (sysReady) { done(sysHasArabic); return }
        sysTts = TextToSpeech(ctx) { status ->
            val t = sysTts
            if (status == TextToSpeech.SUCCESS && t != null) {
                val r = t.setLanguage(Locale("ar"))
                sysHasArabic = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
                // Mümkünse kadın sesini seç
                try {
                    val female = t.voices?.filter { it.locale.language == "ar" && !it.isNetworkConnectionRequired }
                        ?.firstOrNull { it.name.contains("female", true) || it.name.contains("-arc-", true) }
                    if (female != null) t.voice = female
                } catch (e: Exception) { }
            }
            sysReady = true
            main.post { done(sysHasArabic) }
        }
    }

    /** Metni seslendirir. onStart ve onDone ana iş parçacığında çağrılır. */
    fun speak(ctx: Context, key: String, text: String, speed: Float, onStart: () -> Unit, onDone: () -> Unit) {
        stop()
        val my = ++token
        val app = ctx.applicationContext
        if (key == AR_FEMALE_SYSTEM) {
            val t = sysTts
            if (t == null || !sysHasArabic) { onDone(); return }
            t.setSpeechRate(speed)
            t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) { main.post { if (my == token) onStart() } }
                override fun onDone(utteranceId: String?) { main.post { if (my == token) onDone() } }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { main.post { if (my == token) onDone() } }
            })
            t.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), "u$my")
            return
        }
        exec.execute {
            try {
                val tts = loadPiper(app, key)
                // Ryan doğal olarak hızlı konuşur; öğrenenler için biraz yavaşlatılır
                val base = if (key == EN_MALE) 0.82f else 1.0f
                val audio = tts.generate(text = text, sid = 0, speed = speed * base)
                if (my != token) return@execute
                val samples = audio.samples
                if (samples.isEmpty()) { main.post { if (my == token) onDone() }; return@execute }
                val at = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                            .setSampleRate(audio.sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(samples.size * 4)
                    .build()
                at.write(samples, 0, samples.size, AudioTrack.WRITE_BLOCKING)
                synchronized(this) {
                    if (my != token) { at.release(); return@execute }
                    track = at
                }
                at.play()
                val ms = samples.size * 1000L / audio.sampleRate
                main.post { if (my == token) onStart() }
                main.postDelayed({
                    if (my == token) { releaseTrack(); onDone() }
                }, ms + 200)
            } catch (t: Throwable) {
                main.post { if (my == token) onDone() }
            }
        }
    }

    fun stop() {
        token++
        releaseTrack()
        try { sysTts?.stop() } catch (e: Exception) { }
    }

    @Synchronized
    private fun releaseTrack() {
        track?.let {
            try { it.stop() } catch (e: Exception) { }
            it.release()
        }
        track = null
    }
}
