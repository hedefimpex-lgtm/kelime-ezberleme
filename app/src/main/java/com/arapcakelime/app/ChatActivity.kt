package com.arapcakelime.app

import android.Manifest
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Partnerle karşılıklı sesli/yazılı pratik. */
class ChatActivity : Activity() {

    private lateinit var scenario: Scenario
    private var arabic = false
    private var female = true
    private lateinit var voiceKey: String
    private lateinit var nameShown: String
    private lateinit var nameInText: String

    private var turnIndex = 0
    private var voiceReady = false
    private var finished = false
    private val translationViews = mutableListOf<TextView>()

    private lateinit var msgs: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private lateinit var status: TextView
    private lateinit var ring: View
    private lateinit var micBtn: FrameLayout
    private lateinit var hintBox: LinearLayout
    private lateinit var hintScroll: HorizontalScrollView
    private lateinit var trToggle: TextView
    private lateinit var slowToggle: TextView

    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var pulse: ValueAnimator? = null

    private fun d(v: Int) = Ui.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sc = Dialogs.byId(intent.getStringExtra(EXTRA_SCENARIO) ?: "")
        if (sc == null) { finish(); return }
        scenario = sc
        arabic = sc.arabic
        female = Prefs.practiceFemale(this)
        voiceKey = VoiceEngine.voiceKey(arabic, female)
        val names = Prefs.partnerName(arabic, female)
        nameShown = names.first
        nameInText = names.second
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        buildUi()

        setStatus("Ses hazırlanıyor… (ilk açılışta birkaç saniye sürebilir)")
        VoiceEngine.prepare(this, voiceKey) { ok, msg ->
            voiceReady = ok
            if (!ok && msg != null) Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            setStatus(if (ok) "Hazır" else "Ses yok, yazılı devam edebilirsin")
            startTurn(0)
        }
    }

    override fun onPause() {
        super.onPause()
        VoiceEngine.stop()
        stopListening()
        setSpeaking(false)
    }

    override fun onDestroy() {
        recognizer?.destroy()
        recognizer = null
        super.onDestroy()
    }

    // ---------- Akış ----------

    private fun textOf(t: Turn) = t.partner.replace("{name}", nameInText)
    private fun trOf(t: Turn) = t.partnerTr.replace("{name}", nameShown)

    private fun startTurn(i: Int) {
        turnIndex = i
        if (i >= scenario.turns.size) { finishScenario(); return }
        val t = scenario.turns[i]
        addPartner(textOf(t), trOf(t))
        speak(textOf(t))
        fillHints(t)
        hintScroll.visibility = View.GONE
    }

    private fun submit(raw: String) {
        val text = raw.trim()
        if (text.isEmpty() || finished || turnIndex >= scenario.turns.size) return
        input.setText("")
        val turn = scenario.turns[turnIndex]
        val (best, ok) = Dialogs.check(text, turn, arabic)
        addUser(text, ok)
        if (ok) {
            val praise = listOf("Harika!", "Çok iyi!", "Mükemmel!", "Aferin!", "Süper!").random()
            addSystem("✓ $praise")
            msgs.postDelayed({ startTurn(turnIndex + 1) }, 700)
        } else {
            val box = addSystem("Tam olarak anlaşılmadı. Şöyle diyebilirsin:\n${best.text}\n(${best.tr})")
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            row.addView(Ui.pill(this, "🔊 Dinle", false) { speak(best.text) })
            row.addView(Ui.pill(this, "Geç ›", false) { startTurn(turnIndex + 1) },
                LinearLayout.LayoutParams(-2, -2).apply { marginStart = d(10) })
            box.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(8) })
            scrollDown()
        }
    }

    private fun finishScenario() {
        finished = true
        hintScroll.visibility = View.GONE
        val box = addSystem("🎉 Tebrikler! “${scenario.title}” diyaloğunu tamamladın.")
        box.addView(Ui.pill(this, "Baştan başla", true) { restart() },
            LinearLayout.LayoutParams(-2, -2).apply { topMargin = d(10); gravity = Gravity.CENTER_HORIZONTAL })
        scrollDown()
    }

    private fun restart() {
        finished = false
        msgs.removeAllViews()
        addWelcome()
        translationViews.clear()
        startTurn(0)
    }

    // ---------- Ses ----------

    private fun speed() = if (Prefs.slowSpeech(this)) 0.75f else 1.0f

    private fun speak(text: String) {
        if (!voiceReady) return
        stopListening()
        setStatus("ses hazırlanıyor…")
        VoiceEngine.speak(this, voiceKey, text, speed(),
            onStart = { setSpeaking(true) },
            onDone = { setSpeaking(false) },
            onError = { err ->
                addSystem("⚠️ Ses çalınamadı: $err")
                Toast.makeText(this, "Ses hatası: $err", Toast.LENGTH_LONG).show()
            })
    }

    private fun setSpeaking(on: Boolean) {
        pulse?.cancel()
        if (on) {
            setStatus("konuşuyor…")
            ring.alpha = 1f
            pulse = ValueAnimator.ofFloat(1f, 1.12f).apply {
                duration = 450
                repeatMode = ValueAnimator.REVERSE
                repeatCount = ValueAnimator.INFINITE
                addUpdateListener { val s = it.animatedValue as Float; ring.scaleX = s; ring.scaleY = s }
                start()
            }
        } else {
            if (!listening) setStatus(if (voiceReady) "Sıra sende" else "Yazılı pratik")
            ring.alpha = 0.35f; ring.scaleX = 1f; ring.scaleY = 1f
        }
    }

    // ---------- Konuşma tanıma ----------

    private fun toggleMic() {
        if (listening) { stopListening(); return }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQ_MIC)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Telefonunda konuşma tanıma bulunamadı. Google uygulamasını yükleyip tekrar dene.", Toast.LENGTH_LONG).show()
            return
        }
        VoiceEngine.stop(); setSpeaking(false)
        val rec = recognizer ?: SpeechRecognizer.createSpeechRecognizer(this).also { recognizer = it }
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { setStatus("dinliyor… konuş") }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                val s = 1f + (rmsdB.coerceIn(0f, 10f) / 60f)
                micBtn.scaleX = s; micBtn.scaleY = s
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { setStatus("anlaşılıyor…") }
            override fun onError(error: Int) {
                setListening(false)
                val msg = if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                    "Duyamadım, tekrar dene." else "Konuşma tanıma hatası ($error). Yazarak da cevap verebilirsin."
                Toast.makeText(this@ChatActivity, msg, Toast.LENGTH_SHORT).show()
            }
            override fun onResults(results: Bundle?) {
                setListening(false)
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!text.isNullOrBlank()) submit(text)
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!text.isNullOrBlank()) input.setText(text)
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (arabic) "ar-SA" else "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        setListening(true)
        try { rec.startListening(i) } catch (e: Exception) { setListening(false) }
    }

    private fun stopListening() {
        if (listening) {
            try { recognizer?.stopListening() } catch (e: Exception) { }
            setListening(false)
        }
    }

    private fun setListening(on: Boolean) {
        listening = on
        if (!::micBtn.isInitialized) return
        micBtn.background = if (on) Ui.circle(this, "#E05A4F") else Ui.greenGradient(this, 26)
        if (!on) { micBtn.scaleX = 1f; micBtn.scaleY = 1f; setStatus("Sıra sende") }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_MIC) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) toggleMic()
            else Toast.makeText(this, "Mikrofon izni olmadan yazarak pratik yapabilirsin.", Toast.LENGTH_LONG).show()
        }
    }

    // ---------- Arayüz ----------

    private fun setStatus(s: String) { if (::status.isInitialized) status.text = s }

    private fun scrollDown() = scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.bg()
        }

        // Üst bar: ← | ad + durum | TR 🐢 ✕
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(d(14), d(14), d(14), d(8))
        }
        header.addView(Ui.iconCircle(this, R.drawable.ic_back, 42) { finish() }, LinearLayout.LayoutParams(d(42), d(42)))
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        titles.addView(Ui.text(this, scenario.title, 20f, bold = true).apply { gravity = Gravity.CENTER })
        status = Ui.text(this, "", 12f, Ui.ACCENT).apply { gravity = Gravity.CENTER }
        titles.addView(status)
        header.addView(titles, LinearLayout.LayoutParams(0, -2, 1f))

        trToggle = Ui.pill(this, "TR", Prefs.showTranslation(this)) {
            val v = !Prefs.showTranslation(this); Prefs.setShowTranslation(this, v)
            Ui.stylePill(this, trToggle, v)
            translationViews.forEach { it.visibility = if (v) View.VISIBLE else View.GONE }
        }.apply { setPadding(d(10), d(6), d(10), d(6)); setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f) }
        slowToggle = Ui.pill(this, "🐢", Prefs.slowSpeech(this)) {
            val v = !Prefs.slowSpeech(this); Prefs.setSlowSpeech(this, v)
            Ui.stylePill(this, slowToggle, v)
            Toast.makeText(this, if (v) "Yavaş konuşma açık" else "Normal hız", Toast.LENGTH_SHORT).show()
        }.apply { setPadding(d(10), d(6), d(10), d(6)); setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f) }
        header.addView(trToggle)
        header.addView(slowToggle, LinearLayout.LayoutParams(-2, -2).apply { marginStart = d(6) })
        header.addView(Ui.iconCircle(this, R.drawable.ic_close, 42) { finish() },
            LinearLayout.LayoutParams(d(42), d(42)).apply { marginStart = d(8) })
        root.addView(header, LinearLayout.LayoutParams(-1, -2))

        // Mesajlar
        msgs = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(d(18), d(6), d(18), d(16))
        }
        scroll = ScrollView(this).apply { addView(msgs); isFillViewport = true; isVerticalScrollBarEnabled = false }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        addWelcome()

        // İpuçları (örnek cevaplar)
        hintBox = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(d(14), d(6), d(14), d(6)) }
        hintScroll = HorizontalScrollView(this).apply {
            addView(hintBox)
            isHorizontalScrollBarEnabled = false
            visibility = View.GONE
        }
        root.addView(hintScroll, LinearLayout.LayoutParams(-1, -2))

        // Alt bar: 💡 | [yazı alanı  ↑] | 🎙
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(d(14), d(8), d(14), d(16))
        }
        bar.addView(Ui.iconCircle(this, R.drawable.ic_bulb, 46) {
            hintScroll.visibility = if (hintScroll.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }, LinearLayout.LayoutParams(d(46), d(46)))

        val pillBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(d(18), d(4), d(5), d(4))
            background = Ui.glass(this@ChatActivity, 30, "#F2FFFFFF", "#FFFFFFFF")
            elevation = d(3).toFloat()
        }
        input = EditText(this).apply {
            hint = if (arabic) "Arapça yaz…" else "Type in English…"
            setHintTextColor(Color.parseColor("#A3A5B8"))
            setTextColor(Color.parseColor(Ui.TEXT))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            background = null
            setPadding(0, d(10), d(8), d(10))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            imeOptions = EditorInfo.IME_ACTION_SEND
            maxLines = 3
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEND) { submit(text.toString()); true } else false
            }
        }
        pillBox.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        pillBox.addView(Ui.iconCircle(this, R.drawable.ic_arrow_up, 44) { submit(input.text.toString()) },
            LinearLayout.LayoutParams(d(44), d(44)))
        bar.addView(pillBox, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = d(10); marginEnd = d(10) })

        micBtn = iconButton(R.drawable.ic_mic, Ui.greenGradient(this, 26)) { toggleMic() }
        micBtn.background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#6F8BFF"), Color.parseColor("#7466FF"))).apply { shape = GradientDrawable.OVAL }
        micBtn.elevation = d(6).toFloat()
        bar.addView(micBtn, LinearLayout.LayoutParams(d(54), d(54)))
        root.addView(bar, LinearLayout.LayoutParams(-1, -2))

        setContentView(root)
        Ui.applyInsets(root)
    }

    /** Üstteki karşılama: büyük avatar + "Merhaba! Ben ..." */
    private fun addWelcome() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, d(10), 0, d(10))
        }
        val avFrame = FrameLayout(this)
        ring = View(this).apply { background = Ui.circle(this@ChatActivity, "#00000000", Ui.ACCENT); alpha = 0.35f }
        avFrame.addView(ring, FrameLayout.LayoutParams(d(112), d(112)))
        val iv = ImageView(this).apply {
            setImageResource(if (female) R.drawable.avatar_kadin else R.drawable.avatar_erkek)
            scaleType = ImageView.ScaleType.CENTER_CROP
            Ui.clipCircle(this)
            elevation = d(3).toFloat()
            isClickable = true
            setOnClickListener {
                if (turnIndex < scenario.turns.size) speak(textOf(scenario.turns[turnIndex]))
            }
        }
        avFrame.addView(iv, FrameLayout.LayoutParams(d(98), d(98), Gravity.CENTER))
        box.addView(avFrame, LinearLayout.LayoutParams(d(112), d(112)))
        val t = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(d(16), 0, 0, 0) }
        t.addView(Ui.text(this, "Merhaba! Ben $nameShown.", 22f, Ui.SUB))
        t.addView(Ui.text(this, "Hadi konuşalım", 26f, bold = true))
        box.addView(t, LinearLayout.LayoutParams(0, -2, 1f))
        msgs.addView(box, LinearLayout.LayoutParams(-1, -2))
    }

    private fun iconButton(icon: Int, bg: android.graphics.drawable.Drawable, onClick: () -> Unit) =
        FrameLayout(this).apply {
            background = bg
            isClickable = true
            setOnClickListener { onClick() }
            addView(ImageView(this@ChatActivity).apply { setImageResource(icon) },
                FrameLayout.LayoutParams(d(24), d(24), Gravity.CENTER))
        }

    private fun fillHints(t: Turn) {
        hintBox.removeAllViews()
        for (rep in t.replies) {
            val chip = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(d(14), d(8), d(14), d(8))
                background = Ui.glass(this@ChatActivity, 18, "#F2FFFFFF", "#FFFFFFFF")
                elevation = d(2).toFloat()
                isClickable = true
                setOnClickListener {
                    input.setText(rep.text)
                    input.setSelection(input.text.length)
                    speak(rep.text)
                }
            }
            chip.addView(Ui.text(this, rep.text, if (arabic) 18f else 15f, bold = true).apply {
                textDirection = if (arabic) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
            })
            chip.addView(Ui.text(this, rep.tr, 12f, "#CCFFFFFF"))
            hintBox.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = d(8) })
        }
    }

    private fun addPartner(text: String, tr: String) {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(ImageView(this).apply {
            setImageResource(if (female) R.drawable.avatar_kadin else R.drawable.avatar_erkek)
            scaleType = ImageView.ScaleType.CENTER_CROP
            Ui.clipCircle(this)
        }, LinearLayout.LayoutParams(d(40), d(40)))
        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(d(18), d(14), d(18), d(14))
            isClickable = true
            setOnClickListener { speak(text) }
        }
        Ui.card(this, bubble, 24)
        val main = Ui.text(this, text, if (arabic) 24f else 18f, bold = true).apply {
            textDirection = if (arabic) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
            setLineSpacing(d(4).toFloat(), 1f)
        }
        bubble.addView(main)
        val trv = Ui.text(this, tr, 14f, Ui.SUB).apply {
            visibility = if (Prefs.showTranslation(this@ChatActivity)) View.VISIBLE else View.GONE
        }
        translationViews.add(trv)
        bubble.addView(trv, LinearLayout.LayoutParams(-2, -2).apply { topMargin = d(6) })
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        actions.addView(Ui.icon(this, R.drawable.ic_speaker_dark, "#A3A5B8"), LinearLayout.LayoutParams(d(16), d(16)))
        actions.addView(Ui.text(this, "tekrar dinle", 12f, "#A3A5B8"), LinearLayout.LayoutParams(-2, -2).apply { marginStart = d(6) })
        bubble.addView(actions, LinearLayout.LayoutParams(-2, -2).apply { topMargin = d(8) })
        wrap.addView(bubble, LinearLayout.LayoutParams(-2, -2).apply { topMargin = d(8) })
        msgs.addView(wrap, LinearLayout.LayoutParams(-2, -2).apply {
            topMargin = d(14); marginEnd = d(36); gravity = Gravity.START
        })
        scrollDown()
    }

    private fun addUser(text: String, ok: Boolean) {
        val bubble = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(d(18), d(12), d(18), d(12))
            background = if (ok) Ui.primaryGradient(this@ChatActivity, 22)
            else Ui.glass(this@ChatActivity, 22, "#FFFFF1E6", "#FFF6D2B5")
            elevation = d(2).toFloat()
        }
        bubble.addView(TextView(this).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (arabic) 21f else 17f)
            setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD))
            setTextColor(if (ok) Color.WHITE else Color.parseColor("#8A4B12"))
            textDirection = if (arabic) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
        })
        msgs.addView(bubble, LinearLayout.LayoutParams(-2, -2).apply {
            topMargin = d(12); marginStart = d(56); gravity = Gravity.END
        })
        scrollDown()
    }

    private fun addSystem(text: String): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(d(14), d(8), d(14), d(8))
        }
        box.addView(Ui.text(this, text, 14f, Ui.SUB).apply { gravity = Gravity.CENTER })
        msgs.addView(box, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(6) })
        scrollDown()
        return box
    }

    companion object {
        const val EXTRA_SCENARIO = "senaryo"
        private const val REQ_MIC = 7
    }
}
