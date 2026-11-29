package com.arapcakelime.app

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.WindowInsets
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView

/**
 * Ortak arayüz: açık lila zemin, beyaz buzlu kartlar, mavi-mor degrade.
 * Eski koyu temadan kalan "beyaz saydam" renkler otomatik olarak açık temaya çevrilir.
 */
object Ui {
    const val TEXT = "#1C1C28"
    const val SUB = "#7B7D92"
    const val ACCENT = "#6C63FF"
    const val CARD = "#D9FFFFFF"
    const val BORDER = "#ECEAF8"

    // Eski adlar (diğer ekranlarda kullanılıyor)
    const val GREEN = ACCENT
    const val LIGHT_GREEN = ACCENT

    fun dp(c: Context, v: Int): Int = (v * c.resources.displayMetrics.density).toInt()

    /** Sayfa zemini: açık lila geçiş. */
    fun bg(): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(Color.parseColor("#F5F3FD"), Color.parseColor("#ECEBFB"), Color.parseColor("#E4E8FB"))
    )

    private val whiteAlpha = Regex("^#([0-9A-Fa-f]{2})FFFFFF$")

    /** Koyu temadaki beyaz-saydam dolguyu açık temada beyaz karta çevirir. */
    private fun fillOf(s: String): Int {
        val m = whiteAlpha.find(s) ?: return Color.parseColor(s)
        val a = m.groupValues[1].toInt(16)
        return Color.parseColor(if (a >= 0x2A) "#F2FFFFFF" else CARD)
    }

    private fun strokeOf(s: String): Int =
        if (whiteAlpha.matches(s) || s.equals("#FFFFFF", true)) Color.parseColor(BORDER) else Color.parseColor(s)

    /** Metin rengi: beyaz tonları koyu metne / ikincil metne çevrilir. */
    fun col(s: String): Int {
        if (s.equals("#FFFFFF", true) || s.equals("#FFFFFFFF", true)) return Color.parseColor(TEXT)
        val m = whiteAlpha.find(s) ?: return Color.parseColor(s)
        return Color.parseColor(if (m.groupValues[1].toInt(16) >= 0xE0) TEXT else SUB)
    }

    fun glass(c: Context, radius: Int = 18, fill: String = CARD, stroke: String = BORDER) =
        GradientDrawable().apply {
            cornerRadius = dp(c, radius).toFloat()
            setColor(fillOf(fill))
            setStroke(dp(c, 1).coerceAtLeast(2), strokeOf(stroke))
        }

    /** Ana degrade (mavi → mor). */
    fun primaryGradient(c: Context, radius: Int = 16) = GradientDrawable(
        GradientDrawable.Orientation.LEFT_RIGHT,
        intArrayOf(Color.parseColor("#5B8CFF"), Color.parseColor("#7466FF"), Color.parseColor("#9A6BF0"))
    ).apply { cornerRadius = dp(c, radius).toFloat() }

    /** Eski ad: artık mavi-mor degrade. */
    fun greenGradient(c: Context, radius: Int = 16) = primaryGradient(c, radius)

    fun text(c: Context, s: String, size: Float, color: String = TEXT, bold: Boolean = false) =
        TextView(c).apply {
            text = s
            setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
            setTextColor(col(color))
            if (bold) setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD))
        }

    /** Seçilebilir hap düğme. */
    fun pill(c: Context, s: String, selected: Boolean, onClick: () -> Unit) = TextView(c).apply {
        text = s
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD))
        setPadding(dp(c, 14), dp(c, 10), dp(c, 14), dp(c, 10))
        stylePill(c, this, selected)
        isClickable = true
        setOnClickListener { onClick() }
    }

    fun stylePill(c: Context, v: TextView, selected: Boolean) {
        v.setTextColor(if (selected) Color.WHITE else Color.parseColor(TEXT))
        v.background = if (selected) primaryGradient(c, 22) else glass(c, 22, "#F2FFFFFF", BORDER)
        v.elevation = if (selected) dp(c, 3).toFloat() else dp(c, 1).toFloat()
    }

    /** Açık temada gölge gerekmez. */
    fun shadow(v: TextView) = v.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)

    fun circle(c: Context, fill: String, stroke: String? = null) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(if (fill == "#00000000") Color.TRANSPARENT else fillOf(fill))
        if (stroke != null) setStroke(dp(c, 3), Color.parseColor(if (whiteAlpha.matches(stroke)) BORDER else stroke))
    }

    fun clipCircle(v: View) {
        v.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.WHITE) }
        v.clipToOutline = true
    }

    /** Kart görünümü: beyaz cam + hafif gölge. */
    fun card(c: Context, v: View, radius: Int = 22) {
        v.background = glass(c, radius, "#F2FFFFFF", "#FFFFFFFF")
        v.elevation = dp(c, 2).toFloat()
    }

    /** Yuvarlak simge düğmesi (beyaz daire içinde koyu simge). */
    fun iconCircle(c: Context, icon: Int, sizeDp: Int = 44, tint: String = TEXT, onClick: (() -> Unit)? = null) =
        FrameLayout(c).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.parseColor("#F7FFFFFF")) }
            elevation = dp(c, 2).toFloat()
            addView(ImageView(c).apply {
                setImageResource(icon)
                imageTintList = ColorStateList.valueOf(Color.parseColor(tint))
            }, FrameLayout.LayoutParams(dp(c, sizeDp * 22 / 44), dp(c, sizeDp * 22 / 44), Gravity.CENTER))
            if (onClick != null) { isClickable = true; setOnClickListener { onClick() } }
        }

    /** Renkli daire içinde beyaz simge (istatistik kartlarındaki gibi). */
    fun badge(c: Context, icon: Int, color1: String, color2: String, sizeDp: Int = 40) = FrameLayout(c).apply {
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor(color1), Color.parseColor(color2))).apply { shape = GradientDrawable.OVAL }
        addView(ImageView(c).apply { setImageResource(icon) },
            FrameLayout.LayoutParams(dp(c, sizeDp / 2), dp(c, sizeDp / 2), Gravity.CENTER))
    }

    fun icon(c: Context, res: Int, tint: String = TEXT) = ImageView(c).apply {
        setImageResource(res)
        imageTintList = ColorStateList.valueOf(Color.parseColor(tint))
    }

    /**
     * Android 15+ uygulamayı kenardan kenara çizer: sistem çubukları (saat, gezinme tuşları)
     * ve klavye kadar iç boşluk ekler ki içerik altlarında kalmasın.
     */
    fun applyInsets(v: View) {
        v.setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= 30) {
                val s = insets.getInsets(WindowInsets.Type.systemBars())
                val ime = insets.getInsets(WindowInsets.Type.ime())
                view.setPadding(s.left, s.top, s.right, maxOf(s.bottom, ime.bottom))
            } else {
                @Suppress("DEPRECATION")
                view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            }
            insets
        }
        v.requestApplyInsets()
    }
}
