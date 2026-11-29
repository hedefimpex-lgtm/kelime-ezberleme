package com.arapcakelime.app

import android.content.Context
import android.content.SharedPreferences

/** Ayarlar ve kelime sırası. 100 kelimenin hepsi karışık sırayla gösterilir, bitince yeniden karıştırılır. */
object Prefs {
    private fun sp(c: Context): SharedPreferences =
        c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE)

    fun isEnabled(c: Context): Boolean = sp(c).getBoolean("aktif", false)

    fun setEnabled(c: Context, value: Boolean) {
        sp(c).edit().putBoolean("aktif", value).apply()
    }

    fun shownCount(c: Context): Int = sp(c).getInt("gosterilen", 0)

    const val DIL_TR = "tr"
    const val DIL_EN = "en"
    const val DIL_IKISI = "ikisi"

    /** Kartta Arapçanın altında gösterilecek dil: tr, en veya ikisi. */
    fun language(c: Context): String = sp(c).getString("dil", DIL_TR) ?: DIL_TR

    fun setLanguage(c: Context, value: String) {
        sp(c).edit().putString("dil", value).apply()
    }

    /** Seçilen dile göre anlam metni (ikisi seçiliyse "Türkçe / English"). */
    fun meaning(c: Context, w: Word): String = when (language(c)) {
        DIL_EN -> w.ingilizce
        DIL_IKISI -> "${w.turkce} / ${w.ingilizce}"
        else -> w.turkce
    }

    /** Sıradaki kelimenin listedeki indeksini döndürür ve sırayı ilerletir. */
    @Synchronized
    fun nextIndex(c: Context): Int {
        val p = sp(c)
        val total = Words.list.size
        var order: List<Int> = p.getString("sira", null)
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?: emptyList()
        var pos = p.getInt("konum", 0)
        if (order.size != total || pos >= total) {
            val last = order.getOrNull(total - 1)
            order = (0 until total).shuffled()
            // Yeni turun ilk kelimesi bir önceki turun son kelimesiyle aynı olmasın
            if (last != null && order[0] == last) {
                order = order.drop(1) + order[0]
            }
            pos = 0
        }
        val index = order[pos]
        p.edit()
            .putString("sira", order.joinToString(","))
            .putInt("konum", pos + 1)
            .putInt("gosterilen", p.getInt("gosterilen", 0) + 1)
            .apply()
        return index
    }
}
