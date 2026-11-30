package com.lovetimer.design

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.res.ResourcesCompat
import com.lovetimer.R
import java.io.File

/**
 * 글꼴 목록과 Typeface 로딩.
 *  - sys:*  : 기기 내장 글꼴 패밀리
 *  - res:*  : 앱에 포함한 OFL 글꼴 (licenses/OFL.txt)
 *  - user:* : 사용자가 가져온 .ttf/.otf (filesDir/fonts)
 */
object FontCatalog {

    private val cache = HashMap<String, Typeface>()

    private val resIds = mapOf(
        FontKeys.PLAYFAIR to R.font.font_playfair,
        FontKeys.DANCING to R.font.font_dancing,
        FontKeys.GREAT_VIBES to R.font.font_greatvibes,
        FontKeys.ITALIANA to R.font.font_italiana,
        FontKeys.BEBAS to R.font.font_bebas,
        FontKeys.ABRIL to R.font.font_abril,
        FontKeys.PACIFICO to R.font.font_pacifico,
        FontKeys.JOSEFIN to R.font.font_josefin,
        FontKeys.GOWUN_DODUM to R.font.font_gowun_dodum,
        FontKeys.GOWUN_BATANG to R.font.font_gowun_batang,
    )

    private val sysFamilies = mapOf(
        FontKeys.SANS_THIN to "sans-serif-thin",
        FontKeys.SANS_LIGHT to "sans-serif-light",
        FontKeys.SANS to "sans-serif",
        FontKeys.SANS_MEDIUM to "sans-serif-medium",
        FontKeys.SANS_BLACK to "sans-serif-black",
        FontKeys.CONDENSED to "sans-serif-condensed",
        FontKeys.SERIF to "serif",
        FontKeys.MONO to "monospace",
        FontKeys.CURSIVE to "cursive",
    )

    data class FontOption(val key: String, val label: String)

    fun options(context: Context): List<FontOption> =
        FontKeys.builtIn.map { FontOption(it.first, it.second) } +
            userFontDir(context).listFiles().orEmpty().sortedBy { it.name }.map {
                FontOption(FontKeys.USER_PREFIX + it.name, "내 글꼴: ${it.nameWithoutExtension}")
            }

    fun label(context: Context, key: String): String =
        options(context).firstOrNull { it.key == key }?.label ?: key

    @Synchronized
    fun typeface(context: Context, key: String): Typeface {
        cache[key]?.let { return it }
        val tf = runCatching {
            when {
                key in sysFamilies -> Typeface.create(sysFamilies.getValue(key), Typeface.NORMAL)
                key in resIds -> ResourcesCompat.getFont(context, resIds.getValue(key))
                key.startsWith(FontKeys.USER_PREFIX) ->
                    Typeface.createFromFile(File(userFontDir(context), key.removePrefix(FontKeys.USER_PREFIX)))
                else -> null
            }
        }.getOrNull() ?: Typeface.DEFAULT
        cache[key] = tf
        return tf
    }

    private fun userFontDir(context: Context) = File(context.filesDir, "fonts").apply { mkdirs() }

    /** 사용자 글꼴 가져오기. 실패하면 null (깨진 파일 등). */
    fun import(context: Context, uri: Uri, displayName: String?): String? {
        val safe = (displayName ?: "font_${System.currentTimeMillis()}.ttf")
            .replace(Regex("[^A-Za-z0-9가-힣._-]"), "_")
            .let { if (it.endsWith(".ttf", true) || it.endsWith(".otf", true)) it else "$it.ttf" }
        val dest = File(userFontDir(context), safe)
        return runCatching {
            context.contentResolver.openInputStream(uri)!!.use { input -> dest.outputStream().use { input.copyTo(it) } }
            Typeface.createFromFile(dest) // 읽을 수 없는 파일이면 예외
            cache.remove(FontKeys.USER_PREFIX + safe)
            FontKeys.USER_PREFIX + safe
        }.getOrElse { dest.delete(); null }
    }
}
