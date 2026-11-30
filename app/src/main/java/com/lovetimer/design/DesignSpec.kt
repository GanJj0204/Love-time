package com.lovetimer.design

/**
 * 위젯 디자인의 모든 속성. 갤러리 테마와 자유 편집기가 같은 모델을 쓴다.
 * Android 의존성이 없어 JVM 단위 테스트 대상이다. 색은 ARGB Int.
 */
data class DesignSpec(
    // ── 배경 ──
    val bgColor: Int = 0xFFFFFFFF.toInt(),
    val bgColor2: Int? = null,            // 지정하면 위→아래 그라데이션
    val bgAlpha: Int = 46,                // 0~255
    val bgImage: String? = null,          // 앱 내부 파일 이름(filesDir/backgrounds)
    val bgImageDim: Int = 60,             // 이미지 위 어둡게 덮기 0~255
    val cornerDp: Int = 24,
    val borderColor: Int? = null,
    val borderWidthDp: Float = 0f,

    // ── 숫자 ──
    val numberFont: String = FontKeys.SANS_THIN,
    val numberSizeSp: Float = 46f,
    val numberColor: Int = 0xFFFFFFFF.toInt(),
    val numberFormat: String = NumberFormat.D_PLUS,
    val numberLetterSpacing: Float = 0f,  // em
    val numberShadow: Boolean = false,

    // ── 제목 ──
    val showTitle: Boolean = true,
    val titleFont: String = FontKeys.SANS_MEDIUM,
    val titleSizeSp: Float = 12f,
    val titleColor: Int = 0xCCFFFFFF.toInt(),
    val titleUppercase: Boolean = false,
    val titleLetterSpacing: Float = 0.12f,
    val titleBelowNumber: Boolean = false,

    // ── 보조 정보 ──
    val showStartDate: Boolean = true,
    val subColor: Int = 0x99FFFFFF.toInt(),
    val subSizeSp: Float = 12f,
    val showSeconds: Boolean = true,
    val secondsEngine: String = Engine.TEXTCLOCK,
    val secondsSizeSp: Float = 14f,

    // ── 배치 ──
    val align: String = Align.CENTER,
    val paddingDp: Int = 16,
    val spacingDp: Int = 2,

    // ── 장식 ──
    val decoration: String = "",
    val decorationPosition: String = DecorationPosition.BESIDE_TITLE,
    val decorationSizeSp: Float = 14f,
    val decorationColor: Int = 0xFFFFFFFF.toInt(),
) {
    /** 직렬화용 Map (Android에서는 JSONObject로 감싼다). 키 이름은 저장 포맷이므로 바꾸지 말 것. */
    fun toMap(): Map<String, Any?> = linkedMapOf(
        "v" to 1,
        "bgColor" to bgColor, "bgColor2" to bgColor2, "bgAlpha" to bgAlpha, "bgImage" to bgImage,
        "bgImageDim" to bgImageDim, "cornerDp" to cornerDp, "borderColor" to borderColor,
        "borderWidthDp" to borderWidthDp,
        "numberFont" to numberFont, "numberSizeSp" to numberSizeSp, "numberColor" to numberColor,
        "numberFormat" to numberFormat, "numberLetterSpacing" to numberLetterSpacing,
        "numberShadow" to numberShadow,
        "showTitle" to showTitle, "titleFont" to titleFont, "titleSizeSp" to titleSizeSp,
        "titleColor" to titleColor, "titleUppercase" to titleUppercase,
        "titleLetterSpacing" to titleLetterSpacing, "titleBelowNumber" to titleBelowNumber,
        "showStartDate" to showStartDate, "subColor" to subColor, "subSizeSp" to subSizeSp,
        "showSeconds" to showSeconds, "secondsEngine" to secondsEngine, "secondsSizeSp" to secondsSizeSp,
        "align" to align, "paddingDp" to paddingDp, "spacingDp" to spacingDp,
        "decoration" to decoration, "decorationPosition" to decorationPosition,
        "decorationSizeSp" to decorationSizeSp, "decorationColor" to decorationColor,
    )

    companion object {
        /** 없는 키는 기본값으로 채운다 → 앞으로 필드가 늘어도 예전 데이터를 읽을 수 있다. */
        fun fromMap(m: Map<String, Any?>): DesignSpec {
            val d = DesignSpec()
            fun int(k: String, def: Int) = (m[k] as? Number)?.let { toArgb(it) } ?: def
            fun intN(k: String, def: Int?) = if (m.containsKey(k)) (m[k] as? Number)?.let { toArgb(it) } else def
            fun flt(k: String, def: Float) = (m[k] as? Number)?.toFloat() ?: def
            fun bool(k: String, def: Boolean) = m[k] as? Boolean ?: def
            fun str(k: String, def: String) = m[k] as? String ?: def
            fun strN(k: String, def: String?) = if (m.containsKey(k)) m[k] as? String else def
            return DesignSpec(
                bgColor = int("bgColor", d.bgColor), bgColor2 = intN("bgColor2", d.bgColor2),
                bgAlpha = int("bgAlpha", d.bgAlpha), bgImage = strN("bgImage", d.bgImage),
                bgImageDim = int("bgImageDim", d.bgImageDim), cornerDp = int("cornerDp", d.cornerDp),
                borderColor = intN("borderColor", d.borderColor),
                borderWidthDp = flt("borderWidthDp", d.borderWidthDp),
                numberFont = str("numberFont", d.numberFont), numberSizeSp = flt("numberSizeSp", d.numberSizeSp),
                numberColor = int("numberColor", d.numberColor), numberFormat = str("numberFormat", d.numberFormat),
                numberLetterSpacing = flt("numberLetterSpacing", d.numberLetterSpacing),
                numberShadow = bool("numberShadow", d.numberShadow),
                showTitle = bool("showTitle", d.showTitle), titleFont = str("titleFont", d.titleFont),
                titleSizeSp = flt("titleSizeSp", d.titleSizeSp), titleColor = int("titleColor", d.titleColor),
                titleUppercase = bool("titleUppercase", d.titleUppercase),
                titleLetterSpacing = flt("titleLetterSpacing", d.titleLetterSpacing),
                titleBelowNumber = bool("titleBelowNumber", d.titleBelowNumber),
                showStartDate = bool("showStartDate", d.showStartDate), subColor = int("subColor", d.subColor),
                subSizeSp = flt("subSizeSp", d.subSizeSp), showSeconds = bool("showSeconds", d.showSeconds),
                secondsEngine = str("secondsEngine", d.secondsEngine),
                secondsSizeSp = flt("secondsSizeSp", d.secondsSizeSp),
                align = str("align", d.align), paddingDp = int("paddingDp", d.paddingDp),
                spacingDp = int("spacingDp", d.spacingDp),
                decoration = str("decoration", d.decoration),
                decorationPosition = str("decorationPosition", d.decorationPosition),
                decorationSizeSp = flt("decorationSizeSp", d.decorationSizeSp),
                decorationColor = int("decorationColor", d.decorationColor),
            )
        }

        /** JSON 숫자는 Long/Double로 들어올 수 있으므로 32비트 ARGB로 안전하게 접는다. */
        private fun toArgb(n: Number): Int = when (n) {
            is Int -> n
            is Long -> n.toInt()
            else -> n.toDouble().toLong().toInt()
        }
    }
}

object FontKeys {
    const val SANS_THIN = "sys:sans-thin"
    const val SANS_LIGHT = "sys:sans-light"
    const val SANS = "sys:sans"
    const val SANS_MEDIUM = "sys:sans-medium"
    const val SANS_BLACK = "sys:sans-black"
    const val CONDENSED = "sys:condensed"
    const val SERIF = "sys:serif"
    const val MONO = "sys:mono"
    const val CURSIVE = "sys:cursive"

    const val PLAYFAIR = "res:playfair"
    const val DANCING = "res:dancing"
    const val GREAT_VIBES = "res:greatvibes"
    const val ITALIANA = "res:italiana"
    const val BEBAS = "res:bebas"
    const val ABRIL = "res:abril"
    const val PACIFICO = "res:pacifico"
    const val JOSEFIN = "res:josefin"
    const val GOWUN_DODUM = "res:gowun_dodum"
    const val GOWUN_BATANG = "res:gowun_batang"

    const val USER_PREFIX = "user:"

    /** 표시 이름. 사용자 글꼴은 FontCatalog가 따로 붙인다. */
    val builtIn: List<Pair<String, String>> = listOf(
        SANS_THIN to "기본 Thin", SANS_LIGHT to "기본 Light", SANS to "기본 Regular",
        SANS_MEDIUM to "기본 Medium", SANS_BLACK to "기본 Black", CONDENSED to "Condensed",
        SERIF to "Serif", MONO to "Mono", CURSIVE to "Cursive",
        PLAYFAIR to "Playfair Display", DANCING to "Dancing Script", GREAT_VIBES to "Great Vibes",
        ITALIANA to "Italiana", BEBAS to "Bebas Neue", ABRIL to "Abril Fatface",
        PACIFICO to "Pacifico", JOSEFIN to "Josefin Sans",
        GOWUN_DODUM to "고운돋움", GOWUN_BATANG to "고운바탕",
    )
}

object NumberFormat {
    const val D_PLUS = "d_plus"       // D+1,234
    const val DAYS_KO = "days_ko"     // 1,234일
    const val DAYS_EN = "days_en"     // 1,234 DAYS
    const val PLAIN = "plain"         // 1234
    const val HEART = "heart"         // 1,234 ♥
    val all = listOf(D_PLUS to "D+1,234", DAYS_KO to "1,234일", DAYS_EN to "1,234 DAYS", PLAIN to "1234", HEART to "1,234 ♥")
}

object Align {
    const val START = "start"; const val CENTER = "center"; const val END = "end"
    val all = listOf(START to "왼쪽", CENTER to "가운데", END to "오른쪽")
}

object DecorationPosition {
    const val BESIDE_TITLE = "beside_title"
    const val BESIDE_NUMBER = "beside_number"
    const val ABOVE = "above"
    const val BELOW = "below"
    const val CORNERS = "corners"
    val all = listOf(
        BESIDE_TITLE to "제목 옆", BESIDE_NUMBER to "숫자 옆", ABOVE to "맨 위", BELOW to "맨 아래", CORNERS to "모서리",
    )
}

object Engine {
    /** TextClock: 시스템이 매초 그림, 재부팅에도 안전, HH:MM:SS 고정 (과거 날짜 전용) */
    const val TEXTCLOCK = "textclock"
    /** Chronometer: elapsedRealtime 기반, 1시간 미만이면 MM:SS로 표시 */
    const val CHRONOMETER = "chronometer"
}
