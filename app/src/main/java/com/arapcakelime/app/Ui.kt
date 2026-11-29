package com.arapcakelime.app

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.TextView

/** Pratik ekranlarında ortak kullanılan küçük arayüz yardımcıları (cam görünüm). */
object Ui {
    const val GREEN = "#0F7B5A"
    const val LIGHT_GREEN = "#8BE07A"

    fun dp(c: Context, v: Int): Int = (v * c.resources.displayMetrics.density).toInt()

    fun bg(): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(Color.parseColor("#1F4D3B"), Color.parseColor("#0B1F18"))
    )

    fun glass(c: Context, radius: Int = 18, fill: String = "#1FFFFFFF", stroke: String = "#4DFFFFFF") =
        GradientDrawable().apply {
            cornerRadius = dp(c, radius).toFloat()
            setColor(Color.parseColor(fill))
            setStroke(dp(c, 1).coerceAtLeast(2), Color.parseColor(stroke))
        }

    fun greenGradient(c: Context, radius: Int = 16) = GradientDrawable(
        GradientDrawable.Orientation.LEFT_RIGHT,
        intArrayOf(Color.parseColor("#A6DE7E"), Color.parseColor("#5DBB63"), Color.parseColor("#2F9254"))
    ).apply { cornerRadius = dp(c, radius).toFloat() }

    fun text(c: Context, s: String, size: Float, color: String = "#FFFFFF", bold: Boolean = false) =
        TextView(c).apply {
            text = s
            setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
            setTextColor(Color.parseColor(color))
            if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        }

    /** Seçilebilir hap düğme. */
    fun pill(c: Context, s: String, selected: Boolean, onClick: () -> Unit) = TextView(c).apply {
        text = s
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        setPadding(dp(c, 14), dp(c, 10), dp(c, 14), dp(c, 10))
        stylePill(c, this, selected)
        isClickable = true
        setOnClickListener { onClick() }
    }

    fun stylePill(c: Context, v: TextView, selected: Boolean) {
        v.setTextColor(Color.WHITE)
        v.background = if (selected) greenGradient(c, 22)
        else glass(c, 22, "#14FFFFFF", "#66FFFFFF")
    }

    fun shadow(v: TextView) = v.setShadowLayer(8f, 0f, 2f, Color.parseColor("#59000000"))

    fun circle(c: Context, fill: String, stroke: String? = null) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(Color.parseColor(fill))
        if (stroke != null) setStroke(dp(c, 3), Color.parseColor(stroke))
    }

    fun clipCircle(v: View) {
        v.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.WHITE) }
        v.clipToOutline = true
    }
}
