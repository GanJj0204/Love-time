package com.lovetimer.design

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DesignTest {

    @Test fun atLeast20GalleryThemes() {
        val gallery = DesignPresets.all.filter { it.category != DesignPresets.CAT_TEST }
        assertTrue(gallery.size >= 20)
    }

    @Test fun presetKeysUnique() {
        assertEquals(DesignPresets.all.size, DesignPresets.all.map { it.key }.toSet().size)
    }

    @Test fun presetsUseKnownFontsAndValues() {
        val fonts = FontKeys.builtIn.map { it.first }.toSet()
        val formats = NumberFormat.all.map { it.first }.toSet()
        val aligns = Align.all.map { it.first }.toSet()
        val decos = DecorationPosition.all.map { it.first }.toSet()
        DesignPresets.all.forEach { p ->
            val s = p.spec
            assertTrue(p.key, s.numberFont in fonts)
            assertTrue(p.key, s.titleFont in fonts)
            assertTrue(p.key, s.numberFormat in formats)
            assertTrue(p.key, s.align in aligns)
            assertTrue(p.key, s.decorationPosition in decos)
            assertTrue(p.key, s.bgAlpha in 0..255)
            assertTrue(p.key, p.category in DesignPresets.categories)
        }
    }

    @Test fun themesAreActuallyDifferent() {
        // 테마마다 (배경, 숫자 글꼴, 숫자 색, 표기) 조합이 서로 달라야 한다
        val sigs = DesignPresets.all.map { listOf(it.spec.bgColor, it.spec.bgColor2, it.spec.numberFont, it.spec.numberColor, it.spec.numberFormat, it.spec.bgAlpha) }
        assertEquals(sigs.size, sigs.toSet().size)
    }

    @Test fun mapRoundTrip() {
        DesignPresets.all.forEach { p ->
            assertEquals(p.key, p.spec, DesignSpec.fromMap(p.spec.toMap()))
        }
    }

    @Test fun mapRoundTripWithJsonLikeNumbers() {
        // JSON 파서는 큰 색상값을 Long, 소수를 Double로 줄 수 있다
        val spec = DesignPresets.byKey.getValue("neon_night").spec
        val jsonish = spec.toMap().mapValues { (_, v) ->
            when (v) {
                is Int -> v.toLong()
                is Float -> v.toDouble()
                else -> v
            }
        }
        assertEquals(spec, DesignSpec.fromMap(jsonish))
    }

    @Test fun missingKeysUseDefaults() {
        val s = DesignSpec.fromMap(mapOf("numberSizeSp" to 30.0))
        assertEquals(30f, s.numberSizeSp)
        assertEquals(DesignSpec().numberFont, s.numberFont)
        assertEquals(null, s.bgColor2)
    }

    @Test fun numberFormats() {
        assertEquals("D+1,234", DesignText.number(1234, true, NumberFormat.D_PLUS))
        assertEquals("1,234일", DesignText.number(1234, true, NumberFormat.DAYS_KO))
        assertEquals("1,234 DAYS", DesignText.number(1234, true, NumberFormat.DAYS_EN))
        assertEquals("1234", DesignText.number(1234, true, NumberFormat.PLAIN))
        assertEquals("1,234 ♥", DesignText.number(1234, true, NumberFormat.HEART))
        assertEquals("25일 남음", DesignText.number(-25, true, NumberFormat.DAYS_KO))
        assertEquals("D-25", DesignText.number(-25, true, NumberFormat.D_PLUS))
    }

    @Test fun contentBuild() {
        val spec = DesignSpec(titleUppercase = true, numberFormat = NumberFormat.DAYS_KO)
        val c = DesignText.content("us", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 4, 9), true, spec)
        assertEquals("US", c.title)
        assertEquals("100일", c.number)
        assertEquals("2024.01.01 ~", c.sub)
        val noSub = DesignText.content("a", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 1), true, spec.copy(showStartDate = false))
        assertEquals(null, noSub.sub)
    }
}
