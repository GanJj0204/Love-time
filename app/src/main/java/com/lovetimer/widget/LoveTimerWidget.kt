package com.lovetimer.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.lovetimer.MainActivity
import com.lovetimer.R
import com.lovetimer.anniversary.TimeCalculator
import com.lovetimer.data.AnniversaryDao
import com.lovetimer.data.AnniversaryEntity
import com.lovetimer.design.DesignRenderer
import com.lovetimer.design.DesignRepository
import com.lovetimer.design.DesignSpec
import com.lovetimer.design.DesignText
import com.lovetimer.design.Engine
import com.lovetimer.design.FontKeys
import java.time.Instant
import java.time.LocalDate

/**
 * 위젯 RemoteViews 생성기. 홈 화면과 LockStar 위젯 모두 같은 DB 데이터로 그려진다.
 *
 * 두 가지 그리기 방식
 *  - RENDER (기본): DesignRenderer 이미지 → 편집기 미리보기와 동일한 모습
 *  - TEXT (호환 모드): 순수 TextView. 이미지 위젯이 특정 호스트에서 안 뜰 때를 대비
 */
object LoveTimerWidget {

    const val MODE_RENDER = "render"
    const val MODE_TEXT = "text"
    private const val PREFS = "widget_prefs"

    fun renderMode(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("mode", MODE_RENDER) ?: MODE_RENDER

    fun setRenderMode(context: Context, mode: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("mode", mode).apply()
    }

    private data class Resolved(val anniversary: AnniversaryEntity?, val spec: DesignSpec)

    private fun resolve(context: Context, appWidgetId: Int): Resolved {
        val dao = AnniversaryDao(context)
        val inst = dao.instance(appWidgetId)
        val a = inst?.anniversaryId?.let { dao.anniversary(it) } ?: dao.primaryAnniversary()
        val d = inst?.designId?.let { dao.design(it) } ?: DesignRepository(context).default()
        return Resolved(a, d.spec)
    }

    fun build(context: Context, appWidgetId: Int, compact: Boolean, forceText: Boolean = false): RemoteViews {
        val r = resolve(context, appWidgetId)
        return if (forceText || renderMode(context) == MODE_TEXT) buildText(context, appWidgetId, compact, r)
        else buildRendered(context, appWidgetId, compact, r)
    }

    // ───────────────────────── 렌더러 방식 ─────────────────────────

    private fun buildRendered(context: Context, appWidgetId: Int, compact: Boolean, r: Resolved): RemoteViews {
        val sizes = sizesDp(context, appWidgetId, compact)
        if (sizes.size == 1 || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            val (w, h) = sizes.first()
            return renderAt(context, appWidgetId, r, w, h, maxPixels = 380_000)
        }
        // Android 12+: 세로/가로, 접힘/펼침 크기마다 따로 그려 두면 시스템이 맞는 것을 고른다.
        // 전송 용량 한도를 지키도록 크기 수만큼 픽셀 예산을 나눈다.
        val budget = (760_000 / sizes.size).coerceAtMost(380_000)
        return RemoteViews(sizes.associate { (w, h) -> SizeF(w, h) to renderAt(context, appWidgetId, r, w, h, budget) })
    }

    private fun renderAt(context: Context, appWidgetId: Int, r: Resolved, wDp: Float, hDp: Float, maxPixels: Int): RemoteViews {
        val spec = r.spec.let { if (r.anniversary == null) it.copy(showSeconds = false) else it }
        val content = contentFor(r.anniversary, spec)
        val density = context.resources.displayMetrics.density
        val img = DesignRenderer.render(context, spec, content, wDp, hDp, density, maxPixels)

        val rv = RemoteViews(context.packageName, R.layout.widget_render)
        rv.setImageViewBitmap(R.id.bg, img.background)
        rv.setImageViewBitmap(R.id.content, img.content)
        val pad = (spec.paddingDp * density).toInt()
        rv.setViewPadding(R.id.content_col, pad, pad, pad, pad)
        rv.setInt(R.id.sub_row, "setGravity", DesignRenderer.gravity(spec))
        listOf(R.id.clock_hms, R.id.chrono_hms).forEach {
            rv.setTextColor(it, spec.subColor)
            rv.setTextViewTextSize(it, TypedValue.COMPLEX_UNIT_DIP, spec.secondsSizeSp) // 미리보기와 같은 dp 기준
        }
        rv.setContentDescription(R.id.widget_root, "${content.title} ${content.number}")
        setClick(context, rv, appWidgetId)
        applySeconds(rv, r.anniversary, spec, Instant.now())
        return rv
    }

    /** 세로 화면 기준 대표 크기 (미리보기·잠금화면 배경 등에서 사용) */
    fun sizeDp(context: Context, appWidgetId: Int, compact: Boolean): Pair<Float, Float> =
        sizesDp(context, appWidgetId, compact).first()

    /**
     * 호스트가 알려준 실제 위젯 크기 목록(dp).
     *  - Android 12+: OPTION_APPWIDGET_SIZES (세로·가로·폴더블 상태별, 최대 4개)
     *  - 그 이하: (minWidth × maxHeight) 세로, (maxWidth × minHeight) 가로
     *  - 정보가 없으면 위젯 종류별 기본값
     */
    fun sizesDp(context: Context, appWidgetId: Int, compact: Boolean): List<Pair<Float, Float>> {
        val o: Bundle? = runCatching { AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId) }.getOrNull()
        if (o != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val sizes: List<SizeF>? = if (Build.VERSION.SDK_INT >= 33) {
                o.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
            } else {
                @Suppress("DEPRECATION") o.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES)
            }
            val valid = sizes.orEmpty()
                .filter { it.width > 0 && it.height > 0 }
                .map { (Math.round(it.width)).toFloat() to (Math.round(it.height)).toFloat() }
                .distinct().take(4)
            if (valid.isNotEmpty()) return valid
        }
        val minW = o?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) ?: 0
        val maxH = o?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT) ?: 0
        if (minW > 0 && maxH > 0) return listOf(minW.toFloat() to maxH.toFloat())
        return listOf(if (compact) 150f to 64f else 300f to 140f)
    }

    fun contentFor(a: AnniversaryEntity?, spec: DesignSpec): DesignText.Content =
        if (a == null) DesignText.Content("LOVE TIMER", "♥", "앱에서 기념일을 등록하세요")
        else DesignText.content("${a.emoji} ${a.title}".trim(), a.date, LocalDate.now(a.zone), a.startDayIsOne, spec)

    // ───────────────────────── 텍스트 방식(호환 모드) ─────────────────────────

    private fun buildText(context: Context, appWidgetId: Int, compact: Boolean, r: Resolved): RemoteViews {
        val compactRv = renderText(context, R.layout.widget_compact, r, appWidgetId, small = true)
        if (compact) return compactRv
        val full = renderText(context, R.layout.widget_full, r, appWidgetId, small = false)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            RemoteViews(mapOf(SizeF(80f, 40f) to compactRv, SizeF(170f, 90f) to full))
        } else full
    }

    private fun renderText(context: Context, layout: Int, r: Resolved, appWidgetId: Int, small: Boolean): RemoteViews {
        val rv = RemoteViews(context.packageName, layout)
        val d = r.spec
        val a = r.anniversary
        val scale = if (small) 0.58f else 1f

        rv.setInt(R.id.bg, "setColorFilter", d.bgColor or 0xFF000000.toInt())
        rv.setInt(R.id.bg, "setImageAlpha", d.bgAlpha.coerceIn(0, 255))

        // 글꼴은 바꿀 수 없으므로 가장 비슷한 계열의 TextView를 고른다
        val numberId = when (d.numberFont) {
            FontKeys.SERIF, FontKeys.PLAYFAIR, FontKeys.ITALIANA, FontKeys.GOWUN_BATANG,
            FontKeys.GREAT_VIBES, FontKeys.DANCING -> R.id.number_serif
            FontKeys.SANS_BLACK, FontKeys.ABRIL, FontKeys.BEBAS, FontKeys.PACIFICO -> R.id.number_bold
            else -> R.id.number_thin
        }
        listOf(R.id.number_thin, R.id.number_serif, R.id.number_bold).forEach {
            rv.setViewVisibility(it, if (it == numberId) View.VISIBLE else View.GONE)
        }
        rv.setTextColor(numberId, d.numberColor)
        rv.setTextViewTextSize(numberId, TypedValue.COMPLEX_UNIT_SP, d.numberSizeSp * scale)
        rv.setTextColor(R.id.title, d.titleColor)
        rv.setTextColor(R.id.sub, d.subColor)
        rv.setTextColor(R.id.clock_hms, d.subColor)
        rv.setTextColor(R.id.chrono_hms, d.subColor)
        setClick(context, rv, appWidgetId)

        val c = contentFor(a, d)
        rv.setTextViewText(R.id.title, c.title)
        rv.setViewVisibility(R.id.title, if (d.showTitle) View.VISIBLE else View.GONE)
        rv.setTextViewText(numberId, c.number)
        if (!small || a == null) {
            rv.setViewVisibility(R.id.sub, if (c.sub != null) View.VISIBLE else View.GONE)
            rv.setTextViewText(R.id.sub, c.sub ?: "")
        }
        applySeconds(rv, a, if (a == null) d.copy(showSeconds = false) else d, Instant.now())
        return rv
    }

    // ───────────────────────── 공통 ─────────────────────────

    private fun setClick(context: Context, rv: RemoteViews, appWidgetId: Int) {
        val open = Intent(context, MainActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        rv.setOnClickPendingIntent(
            R.id.widget_root,
            PendingIntent.getActivity(context, appWidgetId, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
        )
    }

    private fun applySeconds(rv: RemoteViews, a: AnniversaryEntity?, d: DesignSpec, now: Instant) {
        if (a == null || !d.showSeconds) {
            rv.setViewVisibility(R.id.clock_hms, View.GONE)
            rv.setViewVisibility(R.id.chrono_hms, View.GONE)
            return
        }
        val isFuture = TimeCalculator.elapsed(a.start, now).isFuture
        if (d.secondsEngine == Engine.TEXTCLOCK && !isFuture) {
            // TextClock 시간대 트릭: "기준 시각 이후 경과"를 HH:mm:ss로 표시 (시스템이 매초 그림)
            val offsetSec = a.zone.rules.getOffset(now).totalSeconds
            rv.setString(R.id.clock_hms, "setTimeZone", TimeCalculator.textClockZoneId(offsetSec, a.minuteOfDay ?: 0))
            rv.setViewVisibility(R.id.clock_hms, View.VISIBLE)
            rv.setViewVisibility(R.id.chrono_hms, View.GONE)
        } else {
            // Chronometer: elapsedRealtime 기준 → 재부팅 시 SystemEventReceiver가 다시 그린다
            val part = TimeCalculator.chronometerMillis(a.start, now)
            val base = if (isFuture) SystemClock.elapsedRealtime() + part else SystemClock.elapsedRealtime() - part
            rv.setChronometer(R.id.chrono_hms, base, null, true)
            rv.setChronometerCountDown(R.id.chrono_hms, isFuture)
            rv.setViewVisibility(R.id.chrono_hms, View.VISIBLE)
            rv.setViewVisibility(R.id.clock_hms, View.GONE)
        }
    }

    fun hostName(category: Int): String = when (category) {
        android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN -> "HOME_SCREEN"
        android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD -> "KEYGUARD"
        android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_SEARCHBOX -> "SEARCHBOX"
        -1 -> "미확인"
        else -> "기타($category)"
    }

    fun describeOptions(o: Bundle?): String {
        if (o == null) return "options=null"
        val cat = o.getInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY, -1)
        val w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
        val mw = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH)
        val mh = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        return "host=${hostName(cat)} size=${w}x$h~${mw}x${mh}dp"
    }
}
