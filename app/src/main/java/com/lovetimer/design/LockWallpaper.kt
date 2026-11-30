package com.lovetimer.design

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import com.lovetimer.data.AnniversaryDao
import com.lovetimer.widget.WidgetEventLog
import java.io.File
import java.time.LocalDate

/**
 * 잠금화면 배경 모드 — 잠금화면에 서드파티 위젯을 둘 수 없는 기기(대부분의 제조사·구형 Android)용 대체 방식.
 * 사용자의 사진 위에 LOVE TIMER 디자인을 그려 잠금화면 배경(FLAG_LOCK)으로 설정하고, 날짜가 바뀌면 다시 그린다.
 *
 * 한계: 배경 이미지이므로 초 단위 타이머는 없다. 일부 제조사(테마 앱이 잠금화면을 관리하는 기기)는
 * 잠금화면 전용 배경 지정을 무시하거나 홈 화면 배경과 같이 바꿀 수 있다.
 */
object LockWallpaper {

    private const val PREFS = "lock_wallpaper"

    data class Config(
        val enabled: Boolean = false,
        val photo: String? = null,         // filesDir/lockwall 안의 파일 이름
        val designId: Long? = null,        // null이면 기본 디자인
        val anniversaryId: Long? = null,   // null이면 대표 기념일
        val centerY: Float = 0.62f,        // 화면 높이 대비 디자인 중심 위치
        val widthFraction: Float = 0.84f,  // 화면 폭 대비 디자인 폭
    )

    fun load(context: Context): Config {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return Config(
            enabled = p.getBoolean("enabled", false),
            photo = p.getString("photo", null),
            designId = p.getLong("designId", -1L).takeIf { it > 0 },
            anniversaryId = p.getLong("anniversaryId", -1L).takeIf { it > 0 },
            centerY = p.getFloat("centerY", 0.62f),
            widthFraction = p.getFloat("widthFraction", 0.84f),
        )
    }

    fun save(context: Context, c: Config) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("enabled", c.enabled)
            .putString("photo", c.photo)
            .putLong("designId", c.designId ?: -1L)
            .putLong("anniversaryId", c.anniversaryId ?: -1L)
            .putFloat("centerY", c.centerY)
            .putFloat("widthFraction", c.widthFraction)
            .apply()
    }

    private fun dir(context: Context) = File(context.filesDir, "lockwall").apply { mkdirs() }

    /** 잠금화면용 사진은 위젯 배경보다 크게(긴 변 2560px) 보관해 화면에서 흐리지 않게 한다. */
    fun importPhoto(context: Context, uri: Uri): String? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 2560) sample *= 2
        val bmp = context.contentResolver.openInputStream(uri)!!.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }!!
        val name = "photo_${System.currentTimeMillis()}.jpg"
        File(dir(context), name).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        // 예전 사진 정리
        dir(context).listFiles()?.filter { it.name != name }?.forEach { it.delete() }
        name
    }.getOrNull()

    /** 실제 화면 해상도(px) — 상태바·내비게이션 바 포함 */
    fun screenSize(context: Context): Pair<Int, Int> {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        return if (Build.VERSION.SDK_INT >= 30) {
            val b = wm.maximumWindowMetrics.bounds
            minOf(b.width(), b.height()) to maxOf(b.width(), b.height())
        } else {
            val m = DisplayMetrics()
            @Suppress("DEPRECATION") wm.defaultDisplay.getRealMetrics(m)
            minOf(m.widthPixels, m.heightPixels) to maxOf(m.widthPixels, m.heightPixels)
        }
    }

    /**
     * 배경 이미지를 만든다.
     * @param scale 1이면 실제 해상도, 미리보기는 0.3 정도로 줄여 빠르게 그린다.
     */
    fun compose(context: Context, c: Config, scale: Float = 1f): Bitmap {
        val (sw, sh) = screenSize(context)
        val w = (sw * scale).toInt().coerceAtLeast(1)
        val h = (sh * scale).toInt().coerceAtLeast(1)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // 1) 바탕: 사진(centerCrop) 또는 기본 그라데이션
        val photo = c.photo?.let { name ->
            val f = File(dir(context), name)
            if (!f.exists()) null else {
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(f.path, o)
                var sample = 1
                while (o.outWidth / (sample * 2) >= w && o.outHeight / (sample * 2) >= h) sample *= 2
                BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })
            }
        }
        if (photo != null) {
            val k = maxOf(w / photo.width.toFloat(), h / photo.height.toFloat())
            val dw = photo.width * k
            val dh = photo.height * k
            canvas.drawBitmap(photo, null, RectF((w - dw) / 2, (h - dh) / 2, (w + dw) / 2, (h + dh) / 2), paint)
        } else {
            paint.shader = LinearGradient(0f, 0f, 0f, h.toFloat(),
                intArrayOf(0xFF3B2A4D.toInt(), 0xFF7A4A63.toInt(), 0xFFD99A8B.toInt()), null, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            paint.shader = null
        }

        // 2) 디자인 (초 단위는 이미지에 넣을 수 없으므로 끈다)
        val dao = AnniversaryDao(context)
        val a = c.anniversaryId?.let { dao.anniversary(it) } ?: dao.primaryAnniversary() ?: return out
        val design = c.designId?.let { dao.design(it) } ?: DesignRepository(context).default()
        val spec = design.spec.copy(showSeconds = false)
        val density = context.resources.displayMetrics.density * scale
        val boxW = w * c.widthFraction
        val boxH = boxW * 0.47f
        val wDp = boxW / density
        val hDp = boxH / density
        val content = DesignText.content("${a.emoji} ${a.title}".trim(), a.date, LocalDate.now(a.zone), a.startDayIsOne, spec)
        val r = DesignRenderer.render(context, spec, content, wDp, hDp, density, maxPixels = 4_000_000)

        val left = (w - boxW) / 2f
        val top = (h * c.centerY - boxH / 2f).coerceIn(0f, h - boxH)
        canvas.drawBitmap(r.background, null, RectF(left, top, left + boxW, top + boxH), paint)
        val pad = spec.paddingDp * density
        canvas.drawBitmap(
            r.content, null as Rect?,
            RectF(left + pad, top + pad, left + boxW - pad, top + boxH - pad),
            paint,
        )
        return out
    }

    /** 잠금화면 배경으로 설정. 성공하면 true. */
    fun apply(context: Context, c: Config): Boolean = runCatching {
        val bmp = compose(context, c)
        val wm = WallpaperManager.getInstance(context)
        wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_LOCK)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("lastSignature", signature(context, c)).apply()
        WidgetEventLog.add(context, "잠금화면 배경 적용 ${bmp.width}x${bmp.height}")
        true
    }.getOrElse {
        WidgetEventLog.add(context, "잠금화면 배경 실패: ${it.javaClass.simpleName} ${it.message}")
        false
    }

    /** 자정 등 갱신 시점에 호출 — 표시 내용이 바뀌었을 때만 다시 설정한다. */
    fun refreshIfEnabled(context: Context) {
        val c = load(context)
        if (!c.enabled) return
        val last = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("lastSignature", null)
        if (last != signature(context, c)) apply(context, c)
    }

    /** 표시 내용 요약 — 같으면 배경을 다시 쓰지 않는다(배경 변경은 무겁고 테마 색 재계산을 부른다). */
    private fun signature(context: Context, c: Config): String {
        val dao = AnniversaryDao(context)
        val a = c.anniversaryId?.let { dao.anniversary(it) } ?: dao.primaryAnniversary()
        val d = c.designId?.let { dao.design(it) } ?: DesignRepository(context).default()
        val text = a?.let { DesignText.content(it.title, it.date, LocalDate.now(it.zone), it.startDayIsOne, d.spec) }
        return listOf(c, a, d.spec, text).hashCode().toString()
    }
}
