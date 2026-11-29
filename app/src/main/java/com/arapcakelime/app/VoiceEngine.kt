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
import android.speech.tts.Voice
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsKokoroModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Ses motoru.
 * - İngilizce: Kokoro (sherpa-onnx, cihaz içi, ücretsiz). Kadın = Bella, erkek = Michael.
 * - Arapça: telefonun ücretsiz Google Arapça sesleri (kadın / erkek).
 */
object VoiceEngine {

    const val EN_FEMALE = "en_female"
    const val EN_MALE = "en_male"
    const val AR_FEMALE = "ar_female"
    const val AR_MALE = "ar_male"
    /** Türkçe: telefonun Google Türkçe sesi (sözlükte okunuş için) */
    const val TR = "tr"

    // kokoro-en-v0_19 konuşmacıları: 1 = af_bella, 6 = am_michael
    private const val SID_BELLA = 1
    private const val SID_MICHAEL = 6
    private const val ESPEAK_VERSION = "2"
    private const val MODEL_VERSION = "1"

    private val exec = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var kokoro: OfflineTts? = null
    @Volatile private var token = 0
    private var track: AudioTrack? = null

    private var sysTts: TextToSpeech? = null
    private var sysReady = false
    private var sysHasArabic = false
    private var arFemaleVoice: Voice? = null
    private var arMaleVoice: Voice? = null

    fun voiceKey(arabic: Boolean, female: Boolean): String = when {
        !arabic && female -> EN_FEMALE
        !arabic -> EN_MALE
        female -> AR_FEMALE
        else -> AR_MALE
    }

    fun isArabicKey(key: String) = key == AR_FEMALE || key == AR_MALE

    fun hasKokoro(ctx: Context): Boolean = try {
        ctx.assets.list("voices/kokoro")?.contains("model.onnx") == true
    } catch (e: Exception) { false }

    /** Sesi hazırlar (ilk seferde birkaç saniye sürebilir). onReady ana iş parçacığında çağrılır. */
    fun prepare(ctx: Context, key: String, onReady: (Boolean, String?) -> Unit) {
        val app = ctx.applicationContext
        if (key == TR) {
            initSystemTts(app) { _ ->
                val ok = trAvailable()
                onReady(ok, if (ok) null else "Telefonunda Türkçe Google sesi bulunamadı.")
            }
            return
        }
        if (isArabicKey(key)) {
            initSystemTts(app) { ok ->
                onReady(ok, if (ok) null else
                    "Telefonunda Arapça Google sesi yok. Pratik ekranındaki \"Arapça ses paketini indir\" düğmesini kullan.")
            }
            return
        }
        exec.execute {
            val result = try { loadKokoro(app); true to null }
            catch (t: Throwable) { false to "Ses modeli yüklenemedi: ${t.message}" }
            main.post { onReady(result.first, result.second) }
        }
    }

    private fun loadKokoro(ctx: Context): OfflineTts {
        kokoro?.let { return it }
        if (!hasKokoro(ctx)) throw IllegalStateException("Kokoro modeli APK içinde yok")
        val dataDir = ensureEspeak(ctx)
        val dir = File(ctx.noBackupFilesDir, "kokoro")
        val marker = File(dir, ".tamam.v$MODEL_VERSION")
        if (!marker.exists()) {
            dir.deleteRecursively(); dir.mkdirs()
            for (f in listOf("model.onnx", "voices.bin", "tokens.txt")) {
                ctx.assets.open("voices/kokoro/$f").use { input ->
                    File(dir, f).outputStream().use { input.copyTo(it, 1 shl 16) }
                }
            }
            marker.writeText("ok")
        }
        val cfg = OfflineTtsConfig(
            model = OfflineTtsModelConfig(
                kokoro = OfflineTtsKokoroModelConfig(
                    model = File(dir, "model.onnx").absolutePath,
                    voices = File(dir, "voices.bin").absolutePath,
                    tokens = File(dir, "tokens.txt").absolutePath,
                    dataDir = dataDir
                ),
                numThreads = 2,
                debug = false,
                provider = "cpu"
            )
        )
        return OfflineTts(assetManager = null, config = cfg).also { kokoro = it }
    }

    /** espeak-ng-data klasörünü assets'ten dosya sistemine bir kez kopyalar (telaffuz verisi). */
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

    // ---------- Google Arapça sesleri ----------

    private fun initSystemTts(ctx: Context, done: (Boolean) -> Unit) {
        if (sysReady && sysHasArabic) { done(true); return }
        sysTts?.shutdown()
        val listener = TextToSpeech.OnInitListener { status ->
            val t = sysTts
            if (status == TextToSpeech.SUCCESS && t != null) {
                val r = t.setLanguage(Locale("ar"))
                sysHasArabic = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
                pickArabicVoices(t)
            }
            sysReady = true
            main.post { done(sysHasArabic) }
        }
        val google = "com.google.android.tts"
        val hasGoogle = try { ctx.packageManager.getPackageInfo(google, 0); true } catch (e: Exception) { false }
        sysTts = if (hasGoogle) TextToSpeech(ctx, listener, google) else TextToSpeech(ctx, listener)
    }

    /**
     * Google'ın Arapça sesleri: ar-xa-x-arc / are (kadın), ar-xa-x-ard / arz (erkek).
     * Android ses cinsiyetini bildirmediği için ada göre seçilir; bulunamazsa ton (pitch) ile ayrılır.
     */
    private fun pickArabicVoices(t: TextToSpeech) {
        try {
            val all = t.voices?.filter { it.locale.language == "ar" } ?: emptyList()
            val local = all.filter { !it.isNetworkConnectionRequired }.ifEmpty { all }
            arFemaleVoice = local.firstOrNull { v ->
                listOf("female", "-arc-", "-are-").any { v.name.contains(it, true) }
            } ?: local.firstOrNull()
            arMaleVoice = local.firstOrNull { v ->
                v.name.contains("-ard-", true) || v.name.contains("-arz-", true) ||
                    (v.name.contains("male", true) && !v.name.contains("female", true))
            } ?: local.firstOrNull { it != arFemaleVoice }
        } catch (e: Exception) { }
    }

    private fun trAvailable(): Boolean = try {
        (sysTts?.isLanguageAvailable(Locale("tr")) ?: TextToSpeech.LANG_NOT_SUPPORTED) >= TextToSpeech.LANG_AVAILABLE
    } catch (e: Exception) { false }

    /** Telefonda Google'ın ses paketini indirme ekranını açar. */
    fun installVoiceDataIntent() = android.content.Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)

    // ---------- Konuşma ----------

    /** Metni seslendirir. Geri çağrılar ana iş parçacığında çalışır. */
    fun speak(
        ctx: Context, key: String, text: String, speed: Float,
        onStart: () -> Unit, onDone: () -> Unit, onError: (String) -> Unit = {}
    ) {
        stop()
        val my = ++token
        val app = ctx.applicationContext
        if (isArabicKey(key) || key == TR) {
            val t = sysTts
            if (key == TR) {
                if (t == null || !trAvailable()) { onError("Türkçe Google sesi hazır değil"); onDone(); return }
                try { t.language = Locale("tr") } catch (e: Exception) { }
                t.setPitch(1.0f)
            } else {
                if (t == null || !sysHasArabic) { onError("Arapça Google sesi hazır değil"); onDone(); return }
                val female = key == AR_FEMALE
                val v = if (female) arFemaleVoice else arMaleVoice
                try { if (v != null) t.voice = v else t.language = Locale("ar") } catch (e: Exception) { }
                // Kadın ve erkek için ayrı ses yoksa tonla ayır
                val sameVoice = arMaleVoice == null || arMaleVoice == arFemaleVoice
                t.setPitch(if (!sameVoice) 1.0f else if (female) 1.12f else 0.82f)
            }
            t.setSpeechRate(speed * 0.95f)
            t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) { main.post { if (my == token) onStart() } }
                override fun onDone(utteranceId: String?) { main.post { if (my == token) onDone() } }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    main.post { if (my == token) { onError("Google sesi okuyamadı"); onDone() } }
                }
                override fun onError(utteranceId: String?, errorCode: Int) {
                    main.post { if (my == token) { onError("Google sesi hatası ($errorCode)"); onDone() } }
                }
            })
            val r = t.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), "u$my")
            if (r != TextToSpeech.SUCCESS) { onError("Google sesi başlatılamadı"); onDone() }
            return
        }
        exec.execute {
            var at: AudioTrack? = null
            try {
                val tts = loadKokoro(app)
                val sid = if (key == EN_MALE) SID_MICHAEL else SID_BELLA
                val audio = tts.generate(text = text, sid = sid, speed = speed * 0.95f)
                if (my != token) return@execute
                val samples = audio.samples
                if (samples.isEmpty()) {
                    main.post { if (my == token) { onError("Ses üretilemedi (boş çıktı)"); onDone() } }
                    return@execute
                }
                val rate = audio.sampleRate
                val minBuf = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT)
                val track0 = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                            .setSampleRate(rate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(maxOf(minBuf, rate * 4 / 2))
                    .build()
                at = track0
                synchronized(this) {
                    if (my != token) { track0.release(); return@execute }
                    track = track0
                }
                track0.play()
                main.post { if (my == token) onStart() }
                var off = 0
                val chunk = rate / 10
                while (off < samples.size && my == token) {
                    val n = minOf(chunk, samples.size - off)
                    val w = track0.write(samples, off, n, AudioTrack.WRITE_BLOCKING)
                    if (w <= 0) break
                    off += w
                }
                // Çalma bitene kadar bekle
                val endAt = System.currentTimeMillis() + samples.size * 1000L / rate + 1500
                while (my == token && System.currentTimeMillis() < endAt) {
                    val head = try { track0.playbackHeadPosition } catch (e: Exception) { break }
                    if (head >= samples.size) break
                    Thread.sleep(40)
                }
                if (my == token) { releaseTrack(); main.post { if (my == token) onDone() } }
            } catch (t: Throwable) {
                val msg = "${t.javaClass.simpleName}: ${t.message ?: ""}".trim()
                main.post { if (my == token) { onError(msg); onDone() } }
            }
        }
    }

    /** Ses testi: hazırla, kısa bir cümle seslendir, adım adım sonucu bildir. */
    fun test(ctx: Context, key: String, report: (String) -> Unit) {
        val sample = if (isArabicKey(key)) "مَرْحَبًا! كَيْفَ حَالُكَ؟" else "Hello! Can you hear me?"
        report("1) Ses hazırlanıyor…")
        val t0 = System.currentTimeMillis()
        prepare(ctx, key) { ok, err ->
            if (!ok) { report("✗ Hazırlanamadı: ${err ?: "bilinmeyen hata"}"); return@prepare }
            report("✓ Hazır (${System.currentTimeMillis() - t0} ms)\n2) Ses üretiliyor…")
            val t1 = System.currentTimeMillis()
            speak(ctx, key, sample, 1.0f,
                onStart = { report("✓ Çalıyor (${System.currentTimeMillis() - t1} ms). Duymuyorsan medya sesini aç.") },
                onDone = { },
                onError = { report("✗ Hata: $it") })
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
