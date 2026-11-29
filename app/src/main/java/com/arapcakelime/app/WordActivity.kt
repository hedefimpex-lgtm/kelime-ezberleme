package com.arapcakelime.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/** Kilit açılınca gelen tam ekran kelime kartı: ortada Arapça, altında Türkçe. */
class WordActivity : Activity() {

    private lateinit var tvNo: TextView
    private lateinit var tvAr: TextView
    private lateinit var tvOk: TextView
    private lateinit var tvTr: TextView
    private lateinit var tvEn: TextView
    private var current = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        val saved = savedInstanceState?.getInt(KEY_CURRENT, -1) ?: -1
        if (saved in Words.list.indices) render(saved) else show(intent)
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
        render(if (idx in Words.list.indices) idx else Prefs.nextIndex(this))
    }

    private fun render(index: Int) {
        current = index
        val w = Words.list[index]
        tvNo.text = "Kelime ${index + 1} / ${Words.list.size}"
        tvAr.text = w.arapca
        tvOk.text = w.okunus
        when (Prefs.language(this)) {
            Prefs.DIL_EN -> { tvTr.text = w.ingilizce; tvEn.visibility = View.GONE }
            Prefs.DIL_IKISI -> {
                tvTr.text = w.turkce
                tvEn.text = w.ingilizce
                tvEn.visibility = View.VISIBLE
            }
            else -> { tvTr.text = w.turkce; tvEn.visibility = View.GONE }
        }
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()

    private fun buildUi() {
        val root = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#0F3D2E"), Color.parseColor("#0B1F18"))
            )
        }

        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24.dp(), 0, 24.dp(), 0)
        }

        tvNo = TextView(this).apply {
            setTextColor(Color.parseColor("#8FBFAE"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            letterSpacing = 0.08f
        }
        tvAr = TextView(this).apply {
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            maxLines = 1
            textDirection = View.TEXT_DIRECTION_RTL
            setAutoSizeTextTypeUniformWithConfiguration(28, 88, 2, TypedValue.COMPLEX_UNIT_SP)
        }
        tvOk = TextView(this).apply {
            setTextColor(Color.parseColor("#8FE3C1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTypeface(typeface, Typeface.ITALIC)
            gravity = Gravity.CENTER
        }
        val divider = View(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#0F7B5A")); cornerRadius = 4f
            }
        }
        tvTr = TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
        }

        tvEn = TextView(this).apply {
            setTextColor(Color.parseColor("#C9DED6"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            gravity = Gravity.CENTER
            visibility = View.GONE
        }

        val mw = LinearLayout.LayoutParams.MATCH_PARENT
        val wc = LinearLayout.LayoutParams.WRAP_CONTENT
        center.addView(tvNo, LinearLayout.LayoutParams(mw, wc))
        center.addView(tvAr, LinearLayout.LayoutParams(mw, 150.dp()).apply { topMargin = 12.dp() })
        center.addView(tvOk, LinearLayout.LayoutParams(mw, wc))
        center.addView(divider, LinearLayout.LayoutParams(64.dp(), 3.dp()).apply {
            gravity = Gravity.CENTER_HORIZONTAL; topMargin = 22.dp(); bottomMargin = 22.dp()
        })
        center.addView(tvTr, LinearLayout.LayoutParams(mw, wc))
        center.addView(tvEn, LinearLayout.LayoutParams(mw, wc).apply { topMargin = 8.dp() })

        root.addView(center, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER
        ))

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        buttons.addView(button("Sonraki", filled = false) { render(Prefs.nextIndex(this)) },
            LinearLayout.LayoutParams(0, 52.dp(), 1f).apply { marginEnd = 8.dp() })
        buttons.addView(button("Tamam", filled = true) { finish() },
            LinearLayout.LayoutParams(0, 52.dp(), 1f).apply { marginStart = 8.dp() })
        root.addView(buttons, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
        ).apply { setMargins(24.dp(), 0, 24.dp(), 40.dp()) })

        setContentView(root)
    }

    private fun button(text: String, filled: Boolean, onClick: () -> Unit): TextView =
        TextView(this).apply {
            this.text = text
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = 26.dp().toFloat()
                if (filled) setColor(Color.parseColor("#0F7B5A"))
                else setStroke(2.dp(), Color.parseColor("#0F7B5A"))
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }

    companion object {
        const val EXTRA_INDEX = "index"
        private const val KEY_CURRENT = "current"
    }
}
