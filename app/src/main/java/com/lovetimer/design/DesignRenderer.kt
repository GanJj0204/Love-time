package com.lovetimer.design

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.text.TextPaint
import android.text.TextUtils
import android.view.Gravity
import java.io.File

/**
 * 디자인 렌더러 — 앱 미리보기와 위젯이 "같은 코드로 그린 같은 이미지"를 쓰게 해서
 * 편집기에서 본 모습이 홈 화면·잠금화면에서도 최대한 똑같이 나오게 한다.
 *
 * 결과물 2장:
 *  - background: 배경색/그라데이션/사진/투명도/모서리/테두리
 *  - content   : 장식 + 제목 + 큰 숫자 + 시작일 (임의 글꼴·그림자·이모지)
 * 초 단위 줄만 위젯의 TextClock/Chronometer가 그린다(매초 비트맵을 보낼 수 없으므로).
 */
object DesignRenderer {

    class Rendered(val background: Bitmap, val content: Bitmap, val scale: Float)

    /** 초 단위 줄이 차지하는 높이(dp). 위젯 레이아웃과 미리보기가 같은 값을 쓴다. */
    fun secondsRowDp(spec: DesignSpec): Float =
        if (spec.showSeconds) spec.secondsSizeSp * 1.45f + spec.spacingDp else 0f

    fun gravity(spec: DesignSpec): Int = when (spec.align) {
        Align.START -> Gravity.START or Gravity.CENTER_VERTICAL
        Align.END -> Gravity.END or Gravity.CENTER_VERTICAL
        else -> Gravity.CENTER
    }

    /**
     * @param density 화면 밀도. 위젯 전송 한도를 넘지 않도록 픽셀 수를 [maxPixels] 이하로 낮춘다.
     */
    fun render(
        context: Context,
        spec: DesignSpec,
        content: DesignText.Content,
        widthDp: Float,
        heightDp: Float,
        density: Float,
        maxPixels: Int = 380_000,
    ): Rendered {
        val w = widthDp.coerceAtLeast(40f)
        val h = heightDp.coerceAtLeast(30f)
        var s = density.coerceIn(1f, 3f)
        while (w * h * s * s > maxPixels && s > 0.75f) s *= 0.9f

        val bg = renderBackground(context, spec, w, h, s)
        val cw = (w - spec.paddingDp * 2).coerceAtLeast(10f)
        val ch = (h - spec.paddingDp * 2 - secondsRowDp(spec)).coerceAtLeast(10f)
        val fg = renderContent(context, spec, content, cw, ch, s)
        return Rendered(bg, fg, s)
    }

    // ───────────────────────── 배경 ─────────────────────────

    private fun renderBackground(context: Context, spec: DesignSpec, wDp: Float, hDp: Float, s: Float): Bitmap {
        val bw = (wDp * s).toInt().coerceAtLeast(1)
        val bh = (hDp * s).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        bmp.density = (s * 160).toInt()
        val canvas = Canvas(bmp)
        val rect = RectF(0f, 0f, bw.toFloat(), bh.toFloat())
        val r = spec.cornerDp * s
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val photo = spec.bgImage?.let { loadPhoto(context, it, bw, bh) }
        when {
            photo != null -> {
                val shader = BitmapShader(photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                val k = maxOf(bw / photo.width.toFloat(), bh / photo.height.toFloat()) // centerCrop
                shader.setLocalMatrix(Matrix().apply {
                    setScale(k, k)
                    postTranslate((bw - photo.width * k) / 2f, (bh - photo.height * k) / 2f)
                })
                paint.shader = shader
                paint.alpha = spec.bgAlpha
                canvas.drawRoundRect(rect, r, r, paint)
                if (spec.bgImageDim > 0) {
                    val dim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(spec.bgImageDim * spec.bgAlpha / 255, 0, 0, 0)
                    }
                    canvas.drawRoundRect(rect, r, r, dim)
                }
            }
            spec.bgColor2 != null -> {
                paint.shader = LinearGradient(
                    0f, 0f, 0f, bh.toFloat(),
                    spec.bgColor or OPAQUE, spec.bgColor2 or OPAQUE, Shader.TileMode.CLAMP,
                )
                paint.alpha = spec.bgAlpha
                canvas.drawRoundRect(rect, r, r, paint)
            }
            else -> {
                paint.color = spec.bgColor or OPAQUE
                paint.alpha = spec.bgAlpha
                canvas.drawRoundRect(rect, r, r, paint)
            }
        }

        val border = spec.borderColor
        if (border != null && spec.borderWidthDp > 0f) {
            val bwPx = spec.borderWidthDp * s
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = bwPx
                color = border
            }
            val inset = RectF(rect).apply { inset(bwPx / 2, bwPx / 2) }
            canvas.drawRoundRect(inset, r, r, stroke)
        }
        return bmp
    }

    private fun loadPhoto(context: Context, name: String, targetW: Int, targetH: Int): Bitmap? = runCatching {
        val f = File(DesignRepository.backgroundDir(context), name)
        if (!f.exists()) return null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        var sample = 1
        while (o.outWidth / (sample * 2) >= targetW && o.outHeight / (sample * 2) >= targetH) sample *= 2
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }.getOrNull()

    // ───────────────────────── 내용 ─────────────────────────

    private class Seg(var text: String, val paint: TextPaint) {
        val width get() = paint.measureText(text)
    }

    private class Line(val segs: List<Seg>) {
        val width get() = segs.sumOf { it.width.toDouble() }.toFloat()
        val ascent get() = segs.minOf { it.paint.fontMetrics.ascent }
        val descent get() = segs.maxOf { it.paint.fontMetrics.descent }
        val height get() = descent - ascent
    }

    private fun renderContent(
        context: Context,
        spec: DesignSpec,
        c: DesignText.Content,
        wDp: Float,
        hDp: Float,
        s: Float,
    ): Bitmap {
        val bw = (wDp * s).toInt().coerceAtLeast(1)
        val bh = (hDp * s).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        bmp.density = (s * 160).toInt()
        val canvas = Canvas(bmp)

        fun paint(font: String, sizeSp: Float, color: Int, spacing: Float = 0f) =
            TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                typeface = FontCatalog.typeface(context, font)
                textSize = sizeSp * s
                this.color = color
                letterSpacing = spacing
            }

        val numberPaint = paint(spec.numberFont, spec.numberSizeSp, spec.numberColor, spec.numberLetterSpacing).apply {
            if (spec.numberShadow) setShadowLayer(4f * s, 0f, 1.5f * s, 0x80000000.toInt())
        }
        val titlePaint = paint(spec.titleFont, spec.titleSizeSp, spec.titleColor, spec.titleLetterSpacing)
        val subPaint = paint(spec.titleFont, spec.subSizeSp, spec.subColor)
        val decoPaint = paint(FontKeys.SANS, spec.decorationSizeSp, spec.decorationColor)
        val deco = spec.decoration.trim()

        // 줄 구성
        val titleLine = if (spec.showTitle && c.title.isNotBlank()) {
            val segs = mutableListOf<Seg>()
            if (deco.isNotEmpty() && spec.decorationPosition == DecorationPosition.BESIDE_TITLE) {
                segs += Seg("$deco ", decoPaint)
            }
            segs += Seg(c.title, titlePaint)
            Line(segs)
        } else null
        val numberSegs = mutableListOf(Seg(c.number, numberPaint))
        if (deco.isNotEmpty() && spec.decorationPosition == DecorationPosition.BESIDE_NUMBER) {
            numberSegs += Seg(" $deco", decoPaint)
        }
        val numberLine = Line(numberSegs)
        val subLine = c.sub?.let { Line(listOf(Seg(it, subPaint))) }

        val lines = mutableListOf<Line>()
        if (deco.isNotEmpty() && spec.decorationPosition == DecorationPosition.ABOVE) lines += Line(listOf(Seg(deco, decoPaint)))
        if (spec.titleBelowNumber) {
            lines += numberLine; titleLine?.let { lines += it }
        } else {
            titleLine?.let { lines += it }; lines += numberLine
        }
        subLine?.let { lines += it }
        if (deco.isNotEmpty() && spec.decorationPosition == DecorationPosition.BELOW) lines += Line(listOf(Seg(deco, decoPaint)))

        // 긴 제목·보조 문구는 말줄임 (숫자는 줄이지 않고 전체 축소로 맞춘다)
        lines.filter { it !== numberLine }.forEach { line ->
            val last = line.segs.last()
            val others = line.width - last.width
            if (line.width > bw) {
                last.text = TextUtils.ellipsize(last.text, last.paint, (bw - others).coerceAtLeast(0f), TextUtils.TruncateAt.END).toString()
            }
        }

        // 전체가 영역에 들어오도록 균일 축소
        val gap = spec.spacingDp * s
        fun totalH() = lines.sumOf { it.height.toDouble() }.toFloat() + gap * (lines.size - 1)
        val f = minOf(1f, bw / lines.maxOf { it.width }.coerceAtLeast(1f), bh / totalH().coerceAtLeast(1f))
        if (f < 1f) {
            (lines.flatMap { it.segs }.map { it.paint }.distinct()).forEach { it.textSize *= f * 0.98f }
        }

        // 그리기
        var y = (bh - totalH()) / 2f
        lines.forEach { line ->
            val lw = line.width
            var x = when (spec.align) {
                Align.START -> 0f
                Align.END -> bw - lw
                else -> (bw - lw) / 2f
            }
            val baseline = y - line.ascent
            line.segs.forEach { seg ->
                canvas.drawText(seg.text, x, baseline, seg.paint)
                x += seg.width
            }
            y += line.height + gap
        }

        if (deco.isNotEmpty() && spec.decorationPosition == DecorationPosition.CORNERS) {
            val fm = decoPaint.fontMetrics
            canvas.drawText(deco, 0f, -fm.ascent, decoPaint)
            canvas.drawText(deco, bw - decoPaint.measureText(deco), bh - fm.descent, decoPaint)
        }
        return bmp
    }

    private const val OPAQUE = 0xFF000000.toInt()
}
