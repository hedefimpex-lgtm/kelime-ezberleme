package com.arapcakelime.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Konuşma pratiği: dil, partner (kadın/erkek) ve senaryo seçimi. */
class PracticeActivity : Activity() {

    private lateinit var col: LinearLayout
    private fun d(v: Int) = Ui.dp(this, v)

    override fun onPause() {
        super.onPause()
        VoiceEngine.stop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(d(20), d(28), d(20), d(28))
        }
        val sv = ScrollView(this).apply {
            background = Ui.bg()
            isFillViewport = true
            clipToPadding = false
            addView(col)
        }
        setContentView(sv)
        Ui.applyInsets(sv)
        render()
    }

    private fun render() {
        col.removeAllViews()
        val arabic = Prefs.practiceArabic(this)
        val female = Prefs.practiceFemale(this)
        val mw = LinearLayout.LayoutParams.MATCH_PARENT
        val wc = LinearLayout.LayoutParams.WRAP_CONTENT
        fun add(v: View, top: Int = 12, lp: LinearLayout.LayoutParams = LinearLayout.LayoutParams(mw, wc)) {
            lp.topMargin = d(top); col.addView(v, lp)
        }

        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(Ui.iconCircle(this, R.drawable.ic_back, 42) { finish() },
            LinearLayout.LayoutParams(d(42), d(42)).apply { marginEnd = d(14) })
        head.addView(Ui.text(this, "Konuşma pratiği", 28f, bold = true))
        add(head, 0)
        add(Ui.text(this, "Partnerinle sesli ya da yazılı konuş. Sesler telefonun içinde üretilir, internet gerekmez.", 15f, "#D9FFFFFF"), 6)

        add(Ui.text(this, "Dil", 18f, bold = true), 26)
        val langRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        langRow.addView(Ui.pill(this, "İngilizce", !arabic) { Prefs.setPracticeArabic(this, false); render() },
            LinearLayout.LayoutParams(0, wc, 1f).apply { marginEnd = d(6) })
        langRow.addView(Ui.pill(this, "Arapça", arabic) { Prefs.setPracticeArabic(this, true); render() },
            LinearLayout.LayoutParams(0, wc, 1f).apply { marginStart = d(6) })
        add(langRow, 8)

        add(Ui.text(this, "Partner", 18f, bold = true), 24)
        val avRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        avRow.addView(avatarCard(arabic, true, female), LinearLayout.LayoutParams(0, wc, 1f).apply { marginEnd = d(6) })
        avRow.addView(avatarCard(arabic, false, !female), LinearLayout.LayoutParams(0, wc, 1f).apply { marginStart = d(6) })
        add(avRow, 8)

        if (arabic) {
            add(Ui.text(this, "Ses: telefonun ücretsiz Google Arapça sesi (kadın ve erkek). Ses paketi indirildikten sonra internetsiz çalışır.", 13f, "#B3FFFFFF"), 10)
            add(Ui.pill(this, "Arapça ses paketini indir / kontrol et", false) {
                try { startActivity(VoiceEngine.installVoiceDataIntent()) }
                catch (e: Exception) { startActivity(Intent("com.android.settings.TTS_SETTINGS")) }
            }, 8)
        } else {
            val note = if (VoiceEngine.hasKokoro(this)) "Ses: Kokoro yapay zekâ sesi (cihaz içi, ücretsiz, internet gerekmez)."
                else "Uyarı: Kokoro ses modeli bu sürümde bulunamadı."
            add(Ui.text(this, note, 13f, "#B3FFFFFF"), 10)
        }

        val testResult = Ui.text(this, "", 13f, Ui.LIGHT_GREEN)
        add(Ui.pill(this, "🔊 Sesi test et", false) {
            testResult.text = ""
            VoiceEngine.test(this, VoiceEngine.voiceKey(arabic, female)) { line ->
                testResult.text = if (testResult.text.isEmpty()) line else "${testResult.text}\n$line"
            }
        }, 10)
        add(testResult, 6)

        add(Ui.text(this, "Senaryolar", 18f, bold = true), 26)
        val list = if (arabic) Dialogs.arabic else Dialogs.english
        for (s in list) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(d(18), d(16), d(18), d(16))
                background = Ui.glass(this@PracticeActivity, 20, "#F2FFFFFF", "#FFFFFFFF")
                elevation = d(2).toFloat()
                isClickable = true
                setOnClickListener {
                    startActivity(Intent(this@PracticeActivity, ChatActivity::class.java)
                        .putExtra(ChatActivity.EXTRA_SCENARIO, s.id))
                }
            }
            val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            texts.addView(Ui.text(this, s.title, 17f, bold = true))
            texts.addView(Ui.text(this, "${s.turns.size} adım", 13f, "#B3FFFFFF"))
            row.addView(texts, LinearLayout.LayoutParams(0, wc, 1f))
            row.addView(Ui.text(this, "›", 28f, Ui.LIGHT_GREEN, bold = true))
            add(row, 10)
        }
    }

    private fun avatarCard(arabic: Boolean, female: Boolean, selected: Boolean): View {
        val (name, _) = Prefs.partnerName(arabic, female)
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(d(10), d(16), d(10), d(14))
            background = if (selected) Ui.glass(this@PracticeActivity, 24, "#F2FFFFFF", Ui.ACCENT)
            else Ui.glass(this@PracticeActivity, 24, "#F2FFFFFF", "#FFFFFFFF")
            elevation = Ui.dp(this@PracticeActivity, if (selected) 4 else 2).toFloat()
            isClickable = true
            setOnClickListener { Prefs.setPracticeFemale(this@PracticeActivity, female); render() }
        }
        val frame = FrameLayout(this).apply {
            background = Ui.circle(this@PracticeActivity, "#00000000", if (selected) Ui.LIGHT_GREEN else "#66FFFFFF")
            setPadding(d(4), d(4), d(4), d(4))
        }
        val iv = ImageView(this).apply {
            setImageResource(if (female) R.drawable.avatar_kadin else R.drawable.avatar_erkek)
            scaleType = ImageView.ScaleType.CENTER_CROP
            Ui.clipCircle(this)
        }
        frame.addView(iv, FrameLayout.LayoutParams(d(84), d(84)))
        card.addView(frame)
        card.addView(Ui.text(this, name, 17f, bold = true).apply { gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(8) })
        card.addView(Ui.text(this, if (female) "Kadın" else "Erkek", 13f, "#B3FFFFFF").apply { gravity = Gravity.CENTER })
        return card
    }
}
