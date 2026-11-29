package com.arapcakelime.app

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Ayarlar ve kelime sırası. Seçilen havuzdaki (Arapça / İngilizce / ikisi) kelimelerin
 * hepsi karışık sırayla gösterilir, bitince yeniden karıştırılır.
 */
object Prefs {
    private fun sp(c: Context): SharedPreferences =
        c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE)

    fun isEnabled(c: Context): Boolean = sp(c).getBoolean("aktif", false)

    fun setEnabled(c: Context, value: Boolean) {
        sp(c).edit().putBoolean("aktif", value).apply()
    }

    fun shownCount(c: Context): Int = sp(c).getInt("gosterilen", 0)

    const val MOD_AR = "ar"
    const val MOD_EN = "en"
    const val MOD_IKISI = "ikisi"

    /** Gösterilecek kelimeler: ar, en veya ikisi (karışık). */
    fun mode(c: Context): String = sp(c).getString("mod", MOD_AR) ?: MOD_AR

    fun setMode(c: Context, value: String) {
        sp(c).edit().putString("mod", value).apply()
    }

    // ---------- Ana sayfa: ad, günlük hedef, seri ----------
    fun userName(c: Context): String = sp(c).getString("ad", "") ?: ""
    fun setUserName(c: Context, v: String) { sp(c).edit().putString("ad", v.trim()).apply() }
    fun dailyGoal(c: Context): Int = sp(c).getInt("hedef", 20)
    fun setDailyGoal(c: Context, v: Int) { sp(c).edit().putInt("hedef", v).apply() }

    private fun dayKey(offset: Int = 0): String {
        val cal = Calendar.getInstance(); cal.add(Calendar.DAY_OF_YEAR, offset)
        return SimpleDateFormat("yyyyMMdd", Locale.US).format(cal.time)
    }

    /** Bugün gösterilen kelime sayısı. */
    fun todayCount(c: Context): Int =
        if (sp(c).getString("son_gun", "") == dayKey()) sp(c).getInt("bugun", 0) else 0

    /** Art arda kelime görülen gün sayısı. */
    fun streak(c: Context): Int {
        val last = sp(c).getString("son_gun", "")
        return if (last == dayKey() || last == dayKey(-1)) sp(c).getInt("seri", 0) else 0
    }

    /** Bir kelime gösterildiğinde bugünü ve seriyi günceller. */
    fun recordShown(c: Context) {
        val p = sp(c)
        val today = dayKey()
        val last = p.getString("son_gun", "")
        val e = p.edit()
        when (last) {
            today -> e.putInt("bugun", p.getInt("bugun", 0) + 1)
            dayKey(-1) -> e.putInt("seri", p.getInt("seri", 0) + 1).putInt("bugun", 1)
            else -> e.putInt("seri", 1).putInt("bugun", 1)
        }
        e.putString("son_gun", today).apply()
    }

    // ---------- Pratik ayarları ----------
    fun practiceArabic(c: Context): Boolean = sp(c).getBoolean("pratik_ar", false)
    fun setPracticeArabic(c: Context, v: Boolean) { sp(c).edit().putBoolean("pratik_ar", v).apply() }
    fun practiceFemale(c: Context): Boolean = sp(c).getBoolean("pratik_kadin", true)
    fun setPracticeFemale(c: Context, v: Boolean) { sp(c).edit().putBoolean("pratik_kadin", v).apply() }
    fun showTranslation(c: Context): Boolean = sp(c).getBoolean("pratik_ceviri", true)
    fun setShowTranslation(c: Context, v: Boolean) { sp(c).edit().putBoolean("pratik_ceviri", v).apply() }
    fun slowSpeech(c: Context): Boolean = sp(c).getBoolean("pratik_yavas", false)
    fun setSlowSpeech(c: Context, v: Boolean) { sp(c).edit().putBoolean("pratik_yavas", v).apply() }

    /** Partnerin görünen adı (Türkçe harflerle) ve cümle içinde kullanılan adı. */
    fun partnerName(arabic: Boolean, female: Boolean): Pair<String, String> = when {
        !arabic && female -> "Emma" to "Emma"
        !arabic -> "Adam" to "Adam"
        female -> "Leyla" to "لَيْلَى"
        else -> "Kerim" to "كَرِيمٌ"
    }

    /** Words.all içindeki, seçili moda ait indeksler. */
    fun pool(c: Context): List<Int> {
        val ar = Words.arapca.size
        val en = Words.ingilizce.size
        return when (mode(c)) {
            MOD_EN -> (ar until ar + en).toList()
            MOD_IKISI -> (0 until ar + en).toList()
            else -> (0 until ar).toList()
        }
    }

    /** Sıradaki kelimenin Words.all içindeki indeksini döndürür ve sırayı ilerletir. */
    @Synchronized
    fun nextIndex(c: Context): Int {
        val p = sp(c)
        val mode = mode(c)
        val pool = pool(c)
        var order: List<Int> = p.getString("sira", null)
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?: emptyList()
        var pos = p.getInt("konum", 0)
        val poolChanged = p.getString("havuz", MOD_AR) != mode ||
            order.size != pool.size || !order.all { it in pool }
        if (poolChanged || pos >= order.size) {
            val last = if (poolChanged) null else order.lastOrNull()
            order = pool.shuffled()
            // Yeni turun ilk kelimesi bir önceki turun son kelimesiyle aynı olmasın
            if (last != null && order.size > 1 && order[0] == last) {
                order = order.drop(1) + order[0]
            }
            pos = 0
        }
        val index = order[pos]
        p.edit()
            .putString("havuz", mode)
            .putString("sira", order.joinToString(","))
            .putInt("konum", pos + 1)
            .putInt("gosterilen", p.getInt("gosterilen", 0) + 1)
            .apply()
        recordShown(c)
        return index
    }
}
