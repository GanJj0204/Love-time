package com.lovetimer.design

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lovetimer.anniversary.TimeCalculator
import com.lovetimer.data.AnniversaryEntity
import com.lovetimer.ui.rememberNow
import java.time.LocalDate
import java.time.LocalTime

/** 미리보기 뒤에 깔 "배경화면" — 배경화면과 어울리는지 확인용 */
enum class PreviewWallpaper(val label: String, val brush: Brush) {
    DUSK("노을", Brush.linearGradient(listOf(Color(0xFF3B2A4D), Color(0xFF7A4A63), Color(0xFFD99A8B)))),
    LIGHT("밝은", Brush.linearGradient(listOf(Color(0xFFF3F1EE), Color(0xFFDCD8D2)))),
    PINK("핑크", Brush.linearGradient(listOf(Color(0xFFFFC1CC), Color(0xFFF48FB1)))),
    SEA("바다", Brush.linearGradient(listOf(Color(0xFF0F4C75), Color(0xFF3282B8), Color(0xFFBBE1FA)))),
    BLACK("AOD", Brush.linearGradient(listOf(Color.Black, Color.Black))),
}

/** 위젯 크기 기준값(dp). 실제 크기는 기기·런처·LockStar 칸에 따라 달라진다. */
object PreviewSize {
    const val FULL_W = 320f
    const val FULL_H = 150f
    const val MINI_W = 160f
    const val MINI_H = 70f
}

/** 기념일이 없을 때 쓰는 예시 */
fun sampleAnniversary() = AnniversaryEntity(
    id = -1, title = "우리", epochDay = LocalDate.now().minusDays(522).toEpochDay(),
    minuteOfDay = LocalTime.now().minusHours(3).let { it.hour * 60 + it.minute },
)

/**
 * 위젯과 같은 렌더러로 그린 미리보기.
 * 위젯 실제 크기(widgetW × widgetH dp)로 렌더링한 뒤 화면 폭에 맞게 축소해서 보여준다
 * → 글자 크기·줄바꿈·축소 비율이 위젯과 동일하다.
 */
@Composable
fun DesignPreview(
    spec: DesignSpec,
    anniversary: AnniversaryEntity?,
    modifier: Modifier = Modifier,
    widgetW: Float = PreviewSize.FULL_W,
    widgetH: Float = PreviewSize.FULL_H,
    wallpaper: PreviewWallpaper? = PreviewWallpaper.DUSK,
    wallpaperPadding: Float = 14f,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val now by rememberNow()
    val a = anniversary ?: remember { sampleAnniversary() }
    val today = now.atZone(a.zone).toLocalDate()
    val content = remember(spec, a, today) {
        DesignText.content("${a.emoji} ${a.title}".trim(), a.date, today, a.startDayIsOne, spec)
    }
    val img = remember(spec, content, widgetW, widgetH) {
        DesignRenderer.render(context, spec, content, widgetW, widgetH, density.density)
    }
    val bgBitmap = remember(img) { img.background.asImageBitmap() }
    val fgBitmap = remember(img) { img.content.asImageBitmap() }

    val outerPad = if (wallpaper != null) wallpaperPadding else 0f
    BoxWithConstraints(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .then(if (wallpaper != null) Modifier.background(wallpaper.brush) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        val avail = maxWidth.value - outerPad * 2
        val scale = (avail / widgetW).coerceAtMost(1.6f)
        Box(
            Modifier
                .padding(outerPad.dp)
                .size((widgetW * scale).dp, (widgetH * scale).dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .requiredSize(widgetW.dp, widgetH.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale },
            ) {
                Image(bgBitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                Column(Modifier.fillMaxSize().padding(spec.paddingDp.dp)) {
                    Image(
                        fgBitmap, null, Modifier.fillMaxWidth().weight(1f),
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.Center,
                    )
                    if (spec.showSeconds) {
                        val ms = TimeCalculator.chronometerMillis(a.start, now)
                        val sec = ms / 1000
                        val h = sec / 3600
                        val chronoShort = spec.secondsEngine == Engine.CHRONOMETER && h == 0L
                        val text = if (chronoShort) "%02d:%02d".format((sec % 3600) / 60, sec % 60)
                        else "%02d:%02d:%02d".format(h, (sec % 3600) / 60, sec % 60)
                        Text(
                            text,
                            Modifier.fillMaxWidth(),
                            color = Color(spec.subColor),
                            fontSize = with(density) { spec.secondsSizeSp.dp.toSp() },
                            fontWeight = FontWeight.Light,
                            fontFamily = FontFamily.SansSerif,
                            textAlign = when (spec.align) {
                                Align.START -> TextAlign.Start
                                Align.END -> TextAlign.End
                                else -> TextAlign.Center
                            },
                        )
                    }
                }
            }
        }
    }
}
