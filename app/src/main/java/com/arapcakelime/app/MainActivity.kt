package com.arapcakelime.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Kurulum ekranı: izinler, başlat/durdur, örnek kart ve kelime listesi. */
class MainActivity : Activity() {

    private lateinit var stOverlay: TextView
    private lateinit var stNotif: TextView
    private lateinit var stBattery: TextView
    private lateinit var btnToggle: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvList: TextView
    private val langButtons = mutableMapOf<String, TextView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        if (Prefs.isEnabled(this)) WordService.start(this)
        refresh()
    }

    private fun canOverlay() = Settings.canDrawOverlays(this)

    private fun hasNotif() = Build.VERSION.SDK_INT < 33 ||
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun batteryFree() =
        getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)

    private fun refresh() {
        stOverlay.text = mark(canOverlay()) + "  1. Diğer uygulamaların üzerinde gösterme izni"
        stNotif.text = mark(hasNotif()) + "  2. Bildirim izni"
        stBattery.text = mark(batteryFree()) + "  3. Pil kısıtlamasını kaldır (önerilir)"
        val on = Prefs.isEnabled(this)
        btnToggle.text = if (on) "Durdur" else "Başlat"
        tvStatus.text = if (on)
            "Durum: AKTİF  •  Şimdiye kadar ${Prefs.shownCount(this)} kelime gösterildi"
        else "Durum: kapalı"

        val mode = Prefs.mode(this)
        langButtons.forEach { (code, b) -> style(b, filled = code == mode) }
        val sb = StringBuilder()
        if (mode != Prefs.MOD_EN) appendList(sb, "ARAPÇA", Words.arapca)
        if (mode == Prefs.MOD_IKISI) sb.append("\n")
        if (mode != Prefs.MOD_AR) appendList(sb, "İNGİLİZCE", Words.ingilizce)
        tvList.text = sb.toString()
    }

    private fun appendList(sb: StringBuilder, title: String, list: List<Word>) {
        sb.append("— $title —\n")
        list.forEachIndexed { i, w ->
            sb.append("${i + 1}.  ${w.kelime}   (${w.okunus})  —  ${w.turkce}\n")
        }
    }

    private fun mark(ok: Boolean) = if (ok) "✅" else "⬜"

    private fun toggle() {
        if (Prefs.isEnabled(this)) {
            Prefs.setEnabled(this, false)
            WordService.stop(this)
        } else {
            if (!canOverlay()) {
                Toast.makeText(this, "Önce 1. adımdaki izni vermelisin", Toast.LENGTH_LONG).show()
                openOverlaySettings()
                return
            }
            Prefs.setEnabled(this, true)
            WordService.start(this)
            Toast.makeText(this, "Hazır! Ekranı kilitleyip açınca kelime gelecek.", Toast.LENGTH_LONG).show()
        }
        refresh()
    }

    private fun openOverlaySettings() {
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
    }

    private fun askNotif() {
        if (Build.VERSION.SDK_INT >= 33 && !hasNotif()) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    private fun askBattery() {
        if (batteryFree()) return
        try {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        } catch (e: Exception) {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refresh()
    }

    // ---------- Arayüz ----------

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()

    private fun buildUi() {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dp(), 28.dp(), 20.dp(), 28.dp())
        }
        val mw = LinearLayout.LayoutParams.MATCH_PARENT
        val wc = LinearLayout.LayoutParams.WRAP_CONTENT
        fun add(v: android.view.View, top: Int = 12) =
            col.addView(v, LinearLayout.LayoutParams(mw, wc).apply { topMargin = top.dp() })

        add(text("Arapça Kelime", 28f, bold = true, color = "#0F3D2E"), 0)
        add(text("Ekran kilidini her açtığında ortada yeni bir kelime (Arapça harekeli veya İngilizce), altında okunuşu ve Türkçe anlamı gelir. Seçtiğin listedeki kelimelerin hepsi karışık sırayla gösterilir, bitince yeniden başlar.", 15f, color = "#444444"))

        add(button("🎙️  Konuşma pratiği (sesli / yazılı)", filled = true) {
            startActivity(Intent(this, PracticeActivity::class.java))
        }, 18)
        add(button("📖  Sözlük (TR ↔ EN, TR ↔ AR)", filled = false) {
            startActivity(Intent(this, DictionaryActivity::class.java))
        }, 10)

        add(text("Hangi dilin kelimeleri gelsin?", 20f, bold = true, color = "#0F3D2E"), 24)
        val langRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(Prefs.MOD_AR to "Arapça", Prefs.MOD_EN to "İngilizce", Prefs.MOD_IKISI to "İkisi").forEachIndexed { i, (code, label) ->
            val b = button(label, filled = false) {
                Prefs.setMode(this, code)
                refresh()
            }
            langButtons[code] = b
            langRow.addView(b, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (i > 0) marginStart = 8.dp()
            })
        }
        add(langRow, 8)

        add(text("Kurulum", 20f, bold = true, color = "#0F3D2E"), 24)
        stOverlay = text("", 16f); add(stOverlay)
        add(button("İzni aç", filled = false) { openOverlaySettings() }, 6)
        stNotif = text("", 16f); add(stNotif, 18)
        add(button("Bildirime izin ver", filled = false) { askNotif() }, 6)
        stBattery = text("", 16f); add(stBattery, 18)
        add(button("Pil ayarını aç", filled = false) { askBattery() }, 6)

        tvStatus = text("", 15f, bold = true, color = "#0F7B5A"); add(tvStatus, 26)
        btnToggle = button("Başlat", filled = true) { toggle() }; add(btnToggle, 10)
        add(button("Örnek kartı göster", filled = false) {
            startActivity(Intent(this, WordActivity::class.java))
        }, 10)

        add(text("Kelime listesi", 20f, bold = true, color = "#0F3D2E"), 30)
        tvList = text("", 17f).apply { setLineSpacing(8.dp().toFloat(), 1f) }
        add(tvList, 8)

        add(text("İpucu: Xiaomi, Huawei, Oppo gibi telefonlarda ayrıca uygulama ayarlarından \"Otomatik başlatma\" iznini açman gerekebilir; yoksa telefon servisi kapatabilir.", 13f, color = "#777777"), 16)

        setContentView(ScrollView(this).apply { addView(col) })
    }

    private fun text(s: String, size: Float, bold: Boolean = false, color: String = "#222222") =
        TextView(this).apply {
            text = s
            setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
            setTextColor(Color.parseColor(color))
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun button(s: String, filled: Boolean, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = s
            gravity = Gravity.CENTER
            minHeight = 48.dp()
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTypeface(typeface, Typeface.BOLD)
            style(this, filled)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }

    private fun style(b: TextView, filled: Boolean) {
        b.setTextColor(if (filled) Color.WHITE else Color.parseColor("#0F7B5A"))
        b.background = GradientDrawable().apply {
            cornerRadius = 24.dp().toFloat()
            if (filled) setColor(Color.parseColor("#0F7B5A"))
            else setStroke(2.dp(), Color.parseColor("#0F7B5A"))
        }
    }
}
