package com.lovetimer.design

import com.lovetimer.design.DecorationPosition.ABOVE
import com.lovetimer.design.DecorationPosition.BESIDE_NUMBER
import com.lovetimer.design.DecorationPosition.BESIDE_TITLE
import com.lovetimer.design.DecorationPosition.CORNERS

/** 갤러리 테마 1개 */
data class DesignPreset(
    val key: String,
    val name: String,
    val category: String,
    val spec: DesignSpec,
)

/**
 * 디자인 갤러리 기본 테마 (22종 + 엔진 비교용 1종).
 * 테마마다 배경·글꼴·색·숫자 표기·배치·장식을 다르게 구성한다.
 * Android 의존성 없음 — 단위 테스트에서 개수·유효성을 검사한다.
 */
object DesignPresets {

    const val CAT_MINIMAL = "미니멀"
    const val CAT_ROMANTIC = "로맨틱"
    const val CAT_GLASS = "글래스"
    const val CAT_DARK = "다크"
    const val CAT_VIVID = "비비드"
    const val CAT_CLASSIC = "클래식"
    const val CAT_TEST = "테스트"

    val categories = listOf(CAT_MINIMAL, CAT_ROMANTIC, CAT_GLASS, CAT_DARK, CAT_VIVID, CAT_CLASSIC, CAT_TEST)

    private fun c(v: Long) = v.toInt()
    private val base = DesignSpec()

    val all: List<DesignPreset> = listOf(
        DesignPreset("frosted_glass", "Frosted Glass", CAT_GLASS, base.copy(
            bgColor = c(0xFFFFFFFF), bgAlpha = 46, numberFont = FontKeys.SANS_THIN, numberSizeSp = 48f,
        )),
        DesignPreset("glass_dark", "Smoke Glass", CAT_GLASS, base.copy(
            bgColor = c(0xFF000000), bgAlpha = 90, numberFont = FontKeys.SANS_LIGHT, numberSizeSp = 46f,
            titleFont = FontKeys.SANS, titleUppercase = true, titleLetterSpacing = 0.25f,
        )),
        DesignPreset("ocean_glass", "Ocean Glass", CAT_GLASS, base.copy(
            bgColor = c(0xFF4FC3F7), bgColor2 = c(0xFF1A237E), bgAlpha = 130,
            numberFont = FontKeys.JOSEFIN, numberSizeSp = 46f, titleFont = FontKeys.GOWUN_DODUM,
            decoration = "🌊", decorationPosition = BESIDE_TITLE,
        )),
        DesignPreset("blush_rose", "Blush Rose", CAT_ROMANTIC, base.copy(
            bgColor = c(0xFFF7D6DC), bgAlpha = 210, numberFont = FontKeys.PLAYFAIR, numberSizeSp = 44f,
            numberColor = c(0xFF7A2E3E), titleColor = c(0xFF9C4A5B), subColor = c(0xFFB0707E),
            titleFont = FontKeys.GOWUN_BATANG, titleLetterSpacing = 0.05f,
        )),
        DesignPreset("love_letter", "Love Letter", CAT_ROMANTIC, base.copy(
            bgColor = c(0xFFFFF4E6), bgAlpha = 235, numberFont = FontKeys.GREAT_VIBES, numberSizeSp = 50f,
            numberColor = c(0xFF8B3A3A), titleFont = FontKeys.GOWUN_BATANG, titleColor = c(0xFF8B5A4A),
            subColor = c(0xFFA0806E), decoration = "♡", decorationColor = c(0xFFC75B6B),
            numberFormat = NumberFormat.DAYS_KO,
        )),
        DesignPreset("cherry_blossom", "Cherry Blossom", CAT_ROMANTIC, base.copy(
            bgColor = c(0xFFFFD1DC), bgColor2 = c(0xFFFFF0F5), bgAlpha = 225,
            numberFont = FontKeys.DANCING, numberSizeSp = 48f, numberColor = c(0xFFC2185B),
            titleFont = FontKeys.GOWUN_DODUM, titleColor = c(0xFFAD1457), subColor = c(0xFFD06A8E),
            decoration = "🌸", decorationPosition = CORNERS, decorationSizeSp = 16f,
        )),
        DesignPreset("lavender_dream", "Lavender Dream", CAT_ROMANTIC, base.copy(
            bgColor = c(0xFFE1BEE7), bgColor2 = c(0xFFB39DDB), bgAlpha = 210,
            numberFont = FontKeys.PLAYFAIR, numberColor = c(0xFF4A148C), titleColor = c(0xFF6A1B9A),
            subColor = c(0xFF7E57C2), decoration = "✦", decorationColor = c(0xFF6A1B9A),
        )),
        DesignPreset("couple_heart", "Couple Heart", CAT_ROMANTIC, base.copy(
            bgColor = c(0xFFFF6F91), bgAlpha = 235, numberFont = FontKeys.ABRIL, numberSizeSp = 44f,
            numberColor = c(0xFFFFFFFF), titleFont = FontKeys.GOWUN_DODUM, titleColor = c(0xEEFFFFFF),
            subColor = c(0xCCFFFFFF), decoration = "❤", decorationPosition = BESIDE_NUMBER,
            decorationSizeSp = 22f,
        )),
        DesignPreset("midnight", "Midnight", CAT_DARK, base.copy(
            bgColor = c(0xFF101018), bgAlpha = 170, numberFont = FontKeys.SANS_BLACK, numberSizeSp = 44f,
            numberColor = c(0xFFF2F2F7), titleColor = c(0xFFB9B9C8), subColor = c(0xFF8A8A9A),
        )),
        DesignPreset("neon_night", "Neon Night", CAT_DARK, base.copy(
            bgColor = c(0xFF0D0221), bgAlpha = 225, borderColor = c(0xFFFF2E88), borderWidthDp = 1.5f,
            numberFont = FontKeys.SANS_BLACK, numberColor = c(0xFFFF2E88), numberShadow = true,
            titleFont = FontKeys.MONO, titleColor = c(0xFF00F0FF), titleUppercase = true,
            subColor = c(0xFF7FE7F2),
        )),
        DesignPreset("starry", "Starry Night", CAT_DARK, base.copy(
            bgColor = c(0xFF0B1026), bgColor2 = c(0xFF2B2F77), bgAlpha = 225,
            numberFont = FontKeys.SANS_THIN, numberSizeSp = 50f, titleFont = FontKeys.GOWUN_DODUM,
            decoration = "✧ ✦ ✧", decorationPosition = ABOVE, decorationSizeSp = 11f,
            decorationColor = c(0xFFFFE9A8),
        )),
        DesignPreset("noir_serif", "Noir", CAT_DARK, base.copy(
            bgColor = c(0xFF000000), bgAlpha = 205, numberFont = FontKeys.ITALIANA, numberSizeSp = 50f,
            titleFont = FontKeys.GOWUN_BATANG, titleColor = c(0xFFD9D9D9), subColor = c(0xFF9E9E9E),
            numberLetterSpacing = 0.04f,
        )),
        DesignPreset("mono_minimal", "Pure Type", CAT_MINIMAL, base.copy(
            bgAlpha = 0, numberFont = FontKeys.SANS_THIN, numberSizeSp = 54f, numberShadow = true,
            align = Align.START, paddingDp = 12,
        )),
        DesignPreset("mint_cream", "Mint Cream", CAT_MINIMAL, base.copy(
            bgColor = c(0xFFE0F2F1), bgAlpha = 230, numberFont = FontKeys.JOSEFIN, numberSizeSp = 44f,
            numberColor = c(0xFF00695C), titleColor = c(0xFF00796B), subColor = c(0xFF4DB6AC),
            titleFont = FontKeys.GOWUN_DODUM,
        )),
        DesignPreset("pastel_peach", "Pastel Peach", CAT_MINIMAL, base.copy(
            bgColor = c(0xFFFFE0D0), bgAlpha = 225, numberFont = FontKeys.PACIFICO, numberSizeSp = 40f,
            numberColor = c(0xFFE57373), titleFont = FontKeys.GOWUN_DODUM, titleColor = c(0xFFD06B5E),
            subColor = c(0xFFE0907F),
        )),
        DesignPreset("latte", "Latte", CAT_MINIMAL, base.copy(
            bgColor = c(0xFFC8A27A), bgAlpha = 225, numberFont = FontKeys.GOWUN_DODUM, numberSizeSp = 40f,
            numberColor = c(0xFFF8F1E7), numberFormat = NumberFormat.DAYS_KO,
            titleFont = FontKeys.GOWUN_DODUM, titleColor = c(0xFFFFF8EE), subColor = c(0xDDFFF8EE),
            decoration = "☕",
        )),
        DesignPreset("sunset", "Sunset", CAT_VIVID, base.copy(
            bgColor = c(0xFFFF8A65), bgColor2 = c(0xFF8E24AA), bgAlpha = 215,
            numberFont = FontKeys.ABRIL, numberSizeSp = 44f, numberShadow = true,
            titleFont = FontKeys.GOWUN_DODUM,
        )),
        DesignPreset("bold_poster", "Bold Poster", CAT_VIVID, base.copy(
            bgColor = c(0xFFFFEB3B), bgAlpha = 255, numberFont = FontKeys.BEBAS, numberSizeSp = 58f,
            numberColor = c(0xFF111111), numberFormat = NumberFormat.DAYS_EN, numberLetterSpacing = 0.03f,
            titleFont = FontKeys.BEBAS, titleSizeSp = 15f, titleColor = c(0xFF111111),
            titleUppercase = true, titleLetterSpacing = 0.2f, subColor = c(0xFF333333),
            align = Align.START, cornerDp = 8,
        )),
        DesignPreset("aurora", "Aurora", CAT_VIVID, base.copy(
            bgColor = c(0xFF00C9A7), bgColor2 = c(0xFF845EC2), bgAlpha = 215,
            numberFont = FontKeys.JOSEFIN, numberSizeSp = 46f, titleFont = FontKeys.GOWUN_DODUM,
            decoration = "✨",
        )),
        DesignPreset("forest", "Forest", CAT_CLASSIC, base.copy(
            bgColor = c(0xFF1B3B2F), bgAlpha = 215, numberFont = FontKeys.GOWUN_BATANG, numberSizeSp = 40f,
            numberColor = c(0xFFF1E9D2), numberFormat = NumberFormat.DAYS_KO,
            titleFont = FontKeys.GOWUN_BATANG, titleColor = c(0xFFD8CBA8), subColor = c(0xFFA8B89A),
            decoration = "🌿",
        )),
        DesignPreset("paper_kraft", "Kraft Paper", CAT_CLASSIC, base.copy(
            bgColor = c(0xFFD7C4A3), bgAlpha = 240, numberFont = FontKeys.PLAYFAIR, numberSizeSp = 42f,
            numberColor = c(0xFF4E342E), titleFont = FontKeys.GOWUN_BATANG, titleColor = c(0xFF5D4037),
            subColor = c(0xFF795548), titleBelowNumber = true, cornerDp = 12,
        )),
        DesignPreset("typewriter", "Typewriter", CAT_CLASSIC, base.copy(
            bgColor = c(0xFFF5F5F0), bgAlpha = 235, numberFont = FontKeys.MONO, numberSizeSp = 38f,
            numberColor = c(0xFF222222), titleFont = FontKeys.MONO, titleColor = c(0xFF444444),
            titleUppercase = true, subColor = c(0xFF777777), align = Align.START, cornerDp = 6,
            borderColor = c(0xFF222222), borderWidthDp = 1f,
        )),
        DesignPreset("test_chronometer", "Test · Chronometer", CAT_TEST, base.copy(
            bgColor = c(0xFF000000), bgAlpha = 90, subColor = c(0xFFFFD27A),
            secondsEngine = Engine.CHRONOMETER,
        )),
    )

    val byKey: Map<String, DesignPreset> = all.associateBy { it.key }

    const val DEFAULT_KEY = "frosted_glass"
}
