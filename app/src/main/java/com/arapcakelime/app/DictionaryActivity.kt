package com.arapcakelime.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import java.util.Locale

/**
 * Sözlük: Türkçe ↔ İngilizce, Türkçe ↔ Arapça.
 * 1) Önce uygulamadaki 1000 kelimede arar (harekeli Arapça ve okunuş ile).
 * 2) Sonra Google ML Kit ile cihaz içinde çevirir (dil paketi bir kez indirilir, sonra internetsiz).
 */
class DictionaryActivity : Activity() {

    private data class Dir(
        val code: String, val label: String,
        val src: String, val dst: String,      // "tr", "en", "ar"
        val mlSrc: String, val mlDst: String
    )

    private val dirs = listOf(
        Dir("tr_en", "Türkçe → İngilizce", "tr", "en", TranslateLanguage.TURKISH, TranslateLanguage.ENGLISH),
        Dir("en_tr", "İngilizce → Türkçe", "en", "tr", TranslateLanguage.ENGLISH, TranslateLanguage.TURKISH),
        Dir("tr_ar", "Türkçe → Arapça", "tr", "ar", TranslateLanguage.TURKISH, TranslateLanguage.ARABIC),
        Dir("ar_tr", "Arapça → Türkçe", "ar", "tr", TranslateLanguage.ARABIC, TranslateLanguage.TURKISH)
    )

    private lateinit var dir: Dir
    private val translators = HashMap<String, Translator>()
    private val dirPills = HashMap<String, TextView>()

    private lateinit var input: EditText
    private lateinit var results: LinearLayout
    private lateinit var micBtn: FrameLayout
    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var searchId = 0

    private fun d(v: Int) = Ui.dp(this, v)
    private val trLocale = Locale("tr")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val saved = prefs().getString("sozluk_yon", "tr_en")
        dir = dirs.firstOrNull { it.code == saved } ?: dirs[0]
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        buildUi()
        showHistory()
    }

    override fun onPause() {
        super.onPause()
        VoiceEngine.stop()
        stopListening()
    }

    override fun onDestroy() {
        translators.values.forEach { try { it.close() } catch (e: Exception) { } }
        recognizer?.destroy()
        super.onDestroy()
    }

    private fun prefs() = getSharedPreferences("ayarlar", Context.MODE_PRIVATE)

    // ---------- Arama ----------

    private fun search(raw: String) {
        val q = raw.trim()
        if (q.isEmpty()) return
        val my = ++searchId
        hideKeyboard()
        addHistory(q)
        results.removeAllViews()

        // 1) Uygulamadaki kelimeler
        val matches = localMatches(q)
        if (matches.isNotEmpty()) {
            results.addView(section("Uygulamadaki kelimeler"))
            for (w in matches) results.addView(wordRow(w))
        }

        // 2) ML Kit çevirisi
        results.addView(section("Çeviri"))
        val status = Ui.text(this, "Çevriliyor…", 14f, "#CCFFFFFF")
        results.addView(status, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(6) })
        val tr = translator(dir)
        val cond = DownloadConditions.Builder().build()
        val t0 = System.currentTimeMillis()
        tr.downloadModelIfNeeded(cond)
            .addOnSuccessListener {
                if (my != searchId) return@addOnSuccessListener
                tr.translate(q)
                    .addOnSuccessListener { out ->
                        if (my != searchId) return@addOnSuccessListener
                        val idx = results.indexOfChild(status)
                        results.removeView(status)
                        results.addView(translationRow(q, out), idx)
                    }
                    .addOnFailureListener { e ->
                        if (my == searchId) status.text = "Çeviri yapılamadı: ${e.message}"
                    }
            }
            .addOnFailureListener { e ->
                if (my == searchId) status.text =
                    "Dil paketi indirilemedi. İlk kullanımda internet gerekir (yaklaşık 30 MB).\n${e.message ?: ""}"
            }
        // İndirme uzun sürerse bilgi ver
        results.postDelayed({
            if (my == searchId && status.parent != null && System.currentTimeMillis() - t0 > 1500) {
                status.text = "Dil paketi indiriliyor (yalnızca ilk sefer, yaklaşık 30 MB)…"
            }
        }, 1600)
    }

    private fun translator(dd: Dir): Translator = translators.getOrPut(dd.code) {
        Translation.getClient(
            TranslatorOptions.Builder().setSourceLanguage(dd.mlSrc).setTargetLanguage(dd.mlDst).build()
        )
    }

    private val harakat = Regex("[\\u064B-\\u0652\\u0670\\u0640]")

    private fun normAr(s: String) = s.replace(harakat, "")
        .replace(Regex("[أإآٱ]"), "ا").replace('ة', 'ه').replace('ى', 'ي').trim()

    private fun normTr(s: String) = s.lowercase(trLocale).trim()

    /** Uygulamadaki 1000 kelimede eşleşenler (en çok 10). */
    private fun localMatches(q: String): List<Word> {
        val list = when (if (dir.src == "tr") dir.dst else dir.src) {
            "ar" -> Words.arapca
            else -> Words.ingilizce
        }
        return when (dir.src) {
            "tr" -> {
                val nq = normTr(q)
                val exact = list.filter { w ->
                    normTr(w.turkce).split(Regex("[,;()]")).any { part ->
                        val p = part.trim().removePrefix("-")
                        p == nq || p.split(" ").contains(nq)
                    }
                }
                val partial = list.filter { it !in exact && normTr(it.turkce).contains(nq) && nq.length >= 3 }
                (exact + partial).take(10)
            }
            "ar" -> {
                val nq = normAr(q)
                val exact = list.filter { normAr(it.kelime) == nq }
                val partial = list.filter { it !in exact && nq.length >= 2 && normAr(it.kelime).startsWith(nq) }
                (exact + partial).take(10)
            }
            else -> {
                val nq = q.lowercase(Locale.ENGLISH)
                val exact = list.filter { w -> w.kelime.lowercase(Locale.ENGLISH).split(" / ").contains(nq) }
                val partial = list.filter { it !in exact && nq.length >= 2 && it.kelime.lowercase(Locale.ENGLISH).startsWith(nq) }
                (exact + partial).take(10)
            }
        }
    }

    // ---------- Ses ----------

    private fun voiceFor(lang: String) = when (lang) {
        "en" -> VoiceEngine.EN_FEMALE
        "ar" -> VoiceEngine.AR_FEMALE
        else -> VoiceEngine.TR
    }

    private fun say(text: String, lang: String) {
        val key = voiceFor(lang)
        VoiceEngine.prepare(this, key) { ok, err ->
            if (!ok) { Toast.makeText(this, err ?: "Ses hazır değil", Toast.LENGTH_LONG).show(); return@prepare }
            VoiceEngine.speak(this, key, text, 1.0f, onStart = {}, onDone = {},
                onError = { Toast.makeText(this, "Ses hatası: $it", Toast.LENGTH_LONG).show() })
        }
    }

    // ---------- Mikrofonla arama ----------

    private fun toggleMic() {
        if (listening) { stopListening(); return }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 8); return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Telefonunda konuşma tanıma bulunamadı.", Toast.LENGTH_LONG).show(); return
        }
        VoiceEngine.stop()
        val rec = recognizer ?: SpeechRecognizer.createSpeechRecognizer(this).also { recognizer = it }
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                setListening(false)
                Toast.makeText(this@DictionaryActivity, "Duyamadım, tekrar dene.", Toast.LENGTH_SHORT).show()
            }
            override fun onResults(r: Bundle?) {
                setListening(false)
                val text = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!text.isNullOrBlank()) { input.setText(text); search(text) }
            }
            override fun onPartialResults(r: Bundle?) {
                val text = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!text.isNullOrBlank()) input.setText(text)
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val lang = when (dir.src) { "en" -> "en-US"; "ar" -> "ar-SA"; else -> "tr-TR" }
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        setListening(true)
        try { rec.startListening(i) } catch (e: Exception) { setListening(false) }
    }

    private fun stopListening() {
        if (listening) { try { recognizer?.stopListening() } catch (e: Exception) { }; setListening(false) }
    }

    private fun setListening(on: Boolean) {
        listening = on
        if (::micBtn.isInitialized) micBtn.background = if (on) Ui.circle(this, "#E05A4F") else Ui.greenGradient(this, 24)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 8 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) toggleMic()
    }

    // ---------- Geçmiş ----------

    private fun history(): List<String> =
        prefs().getString("sozluk_gecmis", "")!!.split("\n").filter { it.contains("|") }

    private fun addHistory(q: String) {
        val item = "${dir.code}|$q"
        val list = (listOf(item) + history().filter { it != item }).take(20)
        prefs().edit().putString("sozluk_gecmis", list.joinToString("\n")).apply()
    }

    private fun showHistory() {
        results.removeAllViews()
        val h = history()
        if (h.isEmpty()) {
            results.addView(Ui.text(this,
                "Bir kelime ya da kısa bir ifade yaz, ya da 🎙️ ile söyle.\n\n" +
                    "Önce uygulamadaki 1000 kelimede (harekeli Arapça ve okunuşla) aranır, " +
                    "sonra Google ML Kit ile telefonun içinde çevrilir. Her dil paketi ilk kullanımda bir kez indirilir " +
                    "(yaklaşık 30 MB), sonra internetsiz çalışır.", 14f, "#CCFFFFFF"),
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(10) })
            return
        }
        results.addView(section("Son aramalar"))
        for (item in h) {
            val code = item.substringBefore("|"); val q = item.substringAfter("|")
            val dd = dirs.firstOrNull { x -> x.code == code } ?: continue
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(d(14), d(10), d(14), d(10))
                background = Ui.glass(this@DictionaryActivity, 14, "#14FFFFFF", "#33FFFFFF")
                isClickable = true
                setOnClickListener { selectDir(dd); input.setText(q); search(q) }
            }
            row.addView(Ui.text(this, q, 16f, bold = true), LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(Ui.text(this, dd.label, 12f, "#99FFFFFF"))
            results.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(6) })
        }
        results.addView(Ui.pill(this, "Geçmişi temizle", false) {
            prefs().edit().remove("sozluk_gecmis").apply(); showHistory()
        }, LinearLayout.LayoutParams(-2, -2).apply { topMargin = d(12); gravity = Gravity.CENTER_HORIZONTAL })
    }

    // ---------- Arayüz ----------

    private fun selectDir(dd: Dir) {
        dir = dd
        prefs().edit().putString("sozluk_yon", dd.code).apply()
        dirPills.forEach { (code, v) -> Ui.stylePill(this, v, code == dd.code) }
        input.hint = when (dd.src) {
            "en" -> "İngilizce kelime yaz…"
            "ar" -> "Arapça kelime yaz… (harekesiz de olur)"
            else -> "Türkçe kelime yaz…"
        }
        input.textDirection = if (dd.src == "ar") View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = Ui.bg() }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(d(10), d(16), d(16), d(6))
        }
        header.addView(Ui.text(this, "‹", 34f, bold = true).apply {
            setPadding(d(8), 0, d(12), 0); isClickable = true; setOnClickListener { finish() }
        })
        header.addView(Ui.text(this, "📖 Sözlük", 24f, bold = true).also { Ui.shadow(it) })
        root.addView(header)

        // Yön seçimi (2 x 2)
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(d(16), d(6), d(16), d(6)) }
        for (row in dirs.chunked(2)) {
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.forEachIndexed { i, dd ->
                val p = Ui.pill(this, dd.label, dd.code == dir.code) {
                    selectDir(dd)
                    val q = input.text.toString()
                    if (q.isNotBlank()) search(q)
                }.apply { setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f) }
                dirPills[dd.code] = p
                r.addView(p, LinearLayout.LayoutParams(0, -2, 1f).apply { if (i > 0) marginStart = d(8) })
            }
            grid.addView(r, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(6) })
        }
        root.addView(grid)

        // Arama satırı
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(d(16), d(10), d(16), d(6))
        }
        input = EditText(this).apply {
            setHintTextColor(Color.parseColor("#99FFFFFF"))
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            background = Ui.glass(this@DictionaryActivity, 24, "#1AFFFFFF", "#80FFFFFF")
            setPadding(d(18), d(12), d(18), d(12))
            inputType = InputType.TYPE_CLASS_TEXT
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            maxLines = 1
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEARCH) { search(text.toString()); true } else false
            }
        }
        bar.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        micBtn = iconButton(R.drawable.ic_mic, Ui.greenGradient(this, 24)) { toggleMic() }
        bar.addView(micBtn, LinearLayout.LayoutParams(d(48), d(48)).apply { marginStart = d(8) })
        val go = Ui.text(this, "Ara", 15f, bold = true).apply {
            gravity = Gravity.CENTER
            background = Ui.glass(this@DictionaryActivity, 24, "#26FFFFFF", "#80FFFFFF")
            isClickable = true
            setOnClickListener { search(input.text.toString()) }
        }
        bar.addView(go, LinearLayout.LayoutParams(d(60), d(48)).apply { marginStart = d(8) })
        root.addView(bar)

        results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(d(16), d(4), d(16), d(24)) }
        root.addView(ScrollView(this).apply { addView(results) }, LinearLayout.LayoutParams(-1, 0, 1f))

        setContentView(root)
        selectDir(dir)
    }

    private fun iconButton(icon: Int, bg: android.graphics.drawable.Drawable, onClick: () -> Unit) =
        FrameLayout(this).apply {
            background = bg
            isClickable = true
            setOnClickListener { onClick() }
            addView(ImageView(this@DictionaryActivity).apply { setImageResource(icon) },
                FrameLayout.LayoutParams(d(24), d(24), Gravity.CENTER))
        }

    private fun section(title: String) = Ui.text(this, title, 15f, Ui.LIGHT_GREEN, bold = true).apply {
        setPadding(0, d(16), 0, d(2))
    }

    private fun speakerPill(onClick: () -> Unit) = Ui.text(this, "🔊", 20f).apply {
        gravity = Gravity.CENTER
        background = Ui.glass(this@DictionaryActivity, 20, "#1FFFFFFF", "#66FFFFFF")
        isClickable = true
        setOnClickListener { onClick() }
    }

    /** Uygulamadaki kelime satırı: kelime (harekeli), okunuş, Türkçe. */
    private fun wordRow(w: Word): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(d(16), d(12), d(12), d(12))
            background = Ui.glass(this@DictionaryActivity, 16)
        }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(Ui.text(this, w.kelime, if (w.arapcaMi) 26f else 20f, bold = true).apply {
            textDirection = if (w.arapcaMi) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
        })
        col.addView(Ui.text(this, "Okunuşu: ${w.okunus}", 13f, "#8FE3C1").apply { setTypeface(typeface, Typeface.ITALIC) })
        col.addView(Ui.text(this, w.turkce, 16f, "#F2FFFFFF"))
        row.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(speakerPill { say(w.kelime, if (w.arapcaMi) "ar" else "en") }, LinearLayout.LayoutParams(d(44), d(44)))
        return row.also {
            it.layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(8) }
        }
    }

    /** ML Kit çeviri sonucu satırı. */
    private fun translationRow(src: String, out: String): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(d(16), d(14), d(12), d(14))
            background = Ui.glass(this@DictionaryActivity, 16, "#26FFFFFF", "#66FFFFFF")
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(Ui.text(this, out, if (dir.dst == "ar") 26f else 21f, bold = true).apply {
            textDirection = if (dir.dst == "ar") View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
            setTextIsSelectable(true)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(speakerPill { say(out, dir.dst) }, LinearLayout.LayoutParams(d(44), d(44)))
        box.addView(top)
        val srcRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        srcRow.addView(Ui.text(this, src, 14f, "#B3FFFFFF").apply {
            textDirection = if (dir.src == "ar") View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
        }, LinearLayout.LayoutParams(0, -2, 1f))
        srcRow.addView(Ui.text(this, "🔊 kaynağı dinle", 12f, "#99FFFFFF").apply {
            isClickable = true; setPadding(d(8), d(6), d(4), d(6))
            setOnClickListener { say(src, dir.src) }
        })
        box.addView(srcRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(6) })
        box.addView(Ui.text(this, "Google ML Kit çevirisi (cihaz içi)", 11f, "#80FFFFFF"),
            LinearLayout.LayoutParams(-2, -2).apply { topMargin = d(6) })
        box.layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(8) }
        return box
    }

    private fun hideKeyboard() {
        try {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .hideSoftInputFromWindow(input.windowToken, 0)
        } catch (e: Exception) { }
    }
}
