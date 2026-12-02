package com.cleanesia.feature.profile

import android.content.Context
import androidx.core.content.edit
import kotlin.random.Random

/**
 * ID kontributor anonim, contoh "WRG-GV3SNQ". Dibuat sekali lalu disimpan di SharedPreferences,
 * jadi tetap sama sampai data aplikasi dihapus. Membaca disk, jadi panggil di thread latar.
 */
internal object ContributorId {
    private const val PREFS = "profil"
    private const val KEY_ID = "contributor_id"
    private const val PREFIX = "WRG-"
    private const val LENGTH = 6
    // A-Z dan 0-9 tanpa O, 0, I, 1 supaya ID tidak tertukar saat dibaca.
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun get(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.getString(KEY_ID, null)?.let { return it }
        val id = PREFIX + (1..LENGTH).map { ALPHABET[Random.nextInt(ALPHABET.length)] }.joinToString("")
        prefs.edit { putString(KEY_ID, id) }
        return id
    }
}
