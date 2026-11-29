package com.arapcakelime.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Kilit açılınca gelen kelime kartı: gün batımı manzarası üzerinde buzlu cam kart.
 * Ortada kelime (Arapça / İngilizce), altında okunuş ve Türkçe anlam.
 */
class WordActivity : Activity() {

    private lateinit var tvNo: TextView
    private lateinit var tvAr: TextView
    private lateinit var tvOk: TextView
    private lateinit var tvTr: TextView
    private var current = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        val saved = savedInstanceState?.getInt(KEY_CURRENT, -1) ?: -1
        if (saved in Words.all.indices) render(saved) else show(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        show(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_CURRENT, current)
    }

    private fun show(i: Intent?) {
        val idx = i?.getIntExtra(EXTRA_INDEX, -1) ?: -1
        render(if (idx in Words.all.indices) idx else Prefs.nextIndex(this))
    }

    private fun render(index: Int) {
        current = index
        val w = Words.all[index]
        val list = if (w.arapcaMi) Words.arapca else Words.ingilizce
        val no = if (w.arapcaMi) index + 1 else index - Words.arapca.size + 1
        tvNo.text = "${if (w.arapcaMi) "Arapça" else "İngilizce"} kelime  •  $no / ${list.size}"
        tvAr.textDirection = if (w.arapcaMi) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
        tvAr.text = w.kelime
        tvOk.text = w.okunus
        tvTr.text = w.turkce
    }

    // ---------- Arayüz ----------

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()

    private fun shadow(tv: TextView) = tv.setShadowLayer(10f, 0f, 2f, Color.parseColor("#59000000"))

    private fun buildUi() {
        val root = FrameLayout(this)

        // Arka plan manzarası
        val bg = ImageView(this).apply {
            setImageResource(R.drawable.bg_manzara)
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        root.addView(bg, FrameLayout.LayoutParams(-1, -1))

        // Buzlu cam kart
        val card = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                cornerRadius = 30.dp().toFloat()
                setColor(Color.parseColor("#2EFFFFFF"))
                setStroke(3, Color.parseColor("#80FFFFFF"))
            }
            clipToOutline = true
            elevation = 10.dp().toFloat()
        }

        // Android 12+ : kartın arkasındaki manzarayı gerçekten bulanıklaştır
        if (Build.VERSION.SDK_INT >= 31) {
            val blur = ImageView(this).apply {
                setImageResource(R.drawable.bg_manzara)
                scaleType = ImageView.ScaleType.MATRIX
                setRenderEffect(RenderEffect.createBlurEffect(60f, 60f, Shader.TileMode.CLAMP))
            }
            card.addView(blur, FrameLayout.LayoutParams(-1, -1))
            val tint = View(this).apply { setBackgroundColor(Color.parseColor("#26FFFFFF")) }
            card.addView(tint, FrameLayout.LayoutParams(-1, -1))
            card.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                alignBlur(blur, root, card)
            }
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24.dp(), 34.dp(), 24.dp(), 26.dp())
        }

        // Başlık: kelimenin kendisi
        tvAr = TextView(this).apply {
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            maxLines = 1
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setAutoSizeTextTypeUniformWithConfiguration(26, 76, 2, TypedValue.COMPLEX_UNIT_SP)
        }
        shadow(tvAr)

        // Alt başlık: dil ve sıra
        tvNo = TextView(this).apply {
            setTextColor(Color.parseColor("#F2FFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = Gravity.CENTER
        }
        shadow(tvNo)

        tvOk = TextView(this)
        tvTr = TextView(this)

        val mw = -1
        val wc = -2
        content.addView(tvAr, LinearLayout.LayoutParams(mw, 110.dp()))
        content.addView(tvNo, LinearLayout.LayoutParams(mw, wc).apply { topMargin = 2.dp() })
        content.addView(field(R.drawable.ic_ses, "Okunuşu", tvOk, 18f, bold = false),
            LinearLayout.LayoutParams(mw, wc).apply { topMargin = 30.dp() })
        content.addView(field(R.drawable.ic_ceviri, "Türkçe anlamı", tvTr, 20f, bold = true),
            LinearLayout.LayoutParams(mw, wc).apply { topMargin = 14.dp() })

        // Yeşil degrade düğme
        val ok = TextView(this).apply {
            text = "Tamam"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#A6DE7E"), Color.parseColor("#5DBB63"), Color.parseColor("#2F9254"))
            ).apply { cornerRadius = 16.dp().toFloat() }
            elevation = 4.dp().toFloat()
            isClickable = true
            isFocusable = true
            setOnClickListener { finish() }
        }
        content.addView(ok, LinearLayout.LayoutParams(mw, 56.dp()).apply { topMargin = 30.dp() })

        // "Başka kelime? Sonraki"
        val next = TextView(this).apply {
            val s = "Başka bir kelime?  Sonraki"
            val start = s.indexOf("Sonraki")
            text = SpannableString(s).apply {
                setSpan(ForegroundColorSpan(Color.parseColor("#8BE07A")), start, s.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(StyleSpan(Typeface.BOLD), start, s.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            gravity = Gravity.CENTER
            setPadding(0, 12.dp(), 0, 12.dp())
            isClickable = true
            setOnClickListener { render(Prefs.nextIndex(this@WordActivity)) }
        }
        shadow(next)
        content.addView(next, LinearLayout.LayoutParams(mw, wc).apply { topMargin = 12.dp() })

        card.addView(content, FrameLayout.LayoutParams(-1, -2))
        root.addView(card, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER).apply {
            setMargins(26.dp(), 0, 26.dp(), 0)
        })

        setContentView(root)
    }

    /** Cam kutu: solda simge, üstte küçük etiket, altında değer. */
    private fun field(icon: Int, label: String, value: TextView, size: Float, bold: Boolean): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(18.dp(), 12.dp(), 18.dp(), 12.dp())
            minimumHeight = 64.dp()
            background = GradientDrawable().apply {
                cornerRadius = 16.dp().toFloat()
                setColor(Color.parseColor("#1AFFFFFF"))
                setStroke(2, Color.parseColor("#B3FFFFFF"))
            }
        }
        val iv = ImageView(this).apply { setImageResource(icon); alpha = 0.95f }
        box.addView(iv, LinearLayout.LayoutParams(22.dp(), 22.dp()))

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val lb = TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#CCFFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        }
        value.apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
            if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        }
        shadow(lb); shadow(value)
        col.addView(lb)
        col.addView(value)
        box.addView(col, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = 18.dp() })
        return box
    }

    /** Bulanık kopyayı arka plandaki manzarayla birebir hizalar (centerCrop + kart konumu). */
    private fun alignBlur(blur: ImageView, root: View, card: View) {
        val d = blur.drawable ?: return
        val dw = d.intrinsicWidth.toFloat()
        val dh = d.intrinsicHeight.toFloat()
        if (dw <= 0f || dh <= 0f || root.width == 0) return
        val scale = maxOf(root.width / dw, root.height / dh)
        val dx = (root.width - dw * scale) / 2f - card.left
        val dy = (root.height - dh * scale) / 2f - card.top
        blur.imageMatrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }
    }

    companion object {
        const val EXTRA_INDEX = "index"
        private const val KEY_CURRENT = "current"
    }
}
