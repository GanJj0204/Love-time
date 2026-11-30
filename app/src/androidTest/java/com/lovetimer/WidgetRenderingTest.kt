package com.lovetimer

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.lovetimer.anniversary.AnniversaryManager
import com.lovetimer.data.AnniversaryDao
import com.lovetimer.data.AnniversaryEntity
import com.lovetimer.data.DesignJson
import com.lovetimer.data.WidgetInstanceEntity
import com.lovetimer.design.DesignPresets
import com.lovetimer.design.DesignRenderer
import com.lovetimer.design.DesignRepository
import com.lovetimer.design.DesignText
import com.lovetimer.design.DesignSpec
import com.lovetimer.widget.LoveTimerWidget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalTime

/**
 * 실제 Android(에뮬레이터)에서 실행되는 테스트.
 *  - 모든 테마가 렌더러로 그려지는지
 *  - 위젯 RemoteViews가 실제로 펼쳐지는지(원격 호출 가능한 메서드만 썼는지)
 *  - DB 저장·JSON 직렬화가 실제 org.json과 SQLite에서 동작하는지
 */
@RunWith(AndroidJUnit4::class)
class WidgetRenderingTest {

    private lateinit var ctx: Context
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    @Before fun setUp() {
        ctx = instrumentation.targetContext
        DesignRepository.seed(ctx)
    }

    @Test fun allPresetsSeededIntoDb() {
        val keys = DesignRepository(ctx).all().mapNotNull { it.presetKey }.toSet()
        DesignPresets.all.forEach { assertTrue(it.key, it.key in keys) }
    }

    @Test fun designJsonRoundTripOnDevice() {
        DesignPresets.all.forEach { p ->
            assertEquals(p.key, p.spec, DesignJson.decode(DesignJson.encode(p.spec)))
        }
    }

    @Test fun rendererDrawsEveryPresetAtWidgetSizes() {
        val content = DesignText.content("♥ 우리", LocalDate.of(2024, 1, 1), LocalDate.of(2026, 11, 30), true, DesignSpec())
        val density = ctx.resources.displayMetrics.density
        DesignPresets.all.forEach { p ->
            for ((w, h) in listOf(320f to 150f, 160f to 70f, 110f to 40f, 400f to 400f)) {
                val r = DesignRenderer.render(ctx, p.spec, content, w, h, density)
                assertTrue("${p.key} bg", r.background.width > 0 && r.background.height > 0)
                assertTrue("${p.key} content", r.content.width > 0 && r.content.height > 0)
                assertTrue("${p.key} pixel cap", r.background.width * r.background.height <= 400_000)
                // 내용 이미지에 실제로 뭔가 그려졌는지 (완전 투명이 아님)
                assertTrue("${p.key} drew text", hasVisiblePixel(r.content))
            }
        }
    }

    @Test fun widgetRemoteViewsInflateForEveryDesignBothModes() {
        val dao = AnniversaryDao(ctx)
        val annivId = AnniversaryManager(ctx).save(
            AnniversaryEntity(title = "테스트", epochDay = LocalDate.now().minusDays(400).toEpochDay(),
                minuteOfDay = LocalTime.of(19, 30).let { it.hour * 60 + it.minute }, isPrimary = true)
        )
        val future = AnniversaryManager(ctx).save(
            AnniversaryEntity(title = "미래", epochDay = LocalDate.now().plusDays(30).toEpochDay())
        )
        val designs = DesignRepository(ctx).all()
        var fakeId = 900_000
        for (mode in listOf(LoveTimerWidget.MODE_RENDER, LoveTimerWidget.MODE_TEXT)) {
            LoveTimerWidget.setRenderMode(ctx, mode)
            for (d in designs) for (a in listOf(annivId, future)) for (compact in listOf(false, true)) {
                val id = fakeId++
                dao.upsertInstance(WidgetInstanceEntity(id, a, d.id, "test"))
                val rv = LoveTimerWidget.build(ctx, id, compact)
                var view: View? = null
                var error: Throwable? = null
                instrumentation.runOnMainSync {
                    try {
                        val parent = FrameLayout(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(900, 420)
                        }
                        view = rv.apply(ctx, parent)
                    } catch (t: Throwable) { error = t }
                }
                if (error != null) throw AssertionError("$mode ${d.name} compact=$compact", error)
                assertNotNull("$mode ${d.name}", view)
                dao.deleteInstance(id)
            }
        }
        LoveTimerWidget.setRenderMode(ctx, LoveTimerWidget.MODE_RENDER)
    }

    @Test fun lockWallpaperComposesAndApplies() {
        AnniversaryManager(ctx).save(
            AnniversaryEntity(title = "배경", epochDay = LocalDate.now().minusDays(10).toEpochDay(), isPrimary = true)
        )
        val (sw, sh) = com.lovetimer.design.LockWallpaper.screenSize(ctx)
        assertTrue(sw > 0 && sh >= sw)
        for (d in DesignRepository(ctx).all().take(5)) {
            val cfg = com.lovetimer.design.LockWallpaper.Config(designId = d.id, centerY = 0.3f)
            val preview = com.lovetimer.design.LockWallpaper.compose(ctx, cfg, scale = 0.25f)
            assertTrue(d.name, preview.width > 0 && preview.height > preview.width)
        }
        // 실제 잠금화면 배경 설정 (에뮬레이터에서는 항상 지원되어야 함)
        assertTrue(com.lovetimer.design.LockWallpaper.apply(ctx, com.lovetimer.design.LockWallpaper.Config()))
    }

    @Test fun noAnniversaryStillRenders() {
        val rv = LoveTimerWidget.build(ctx, 899_999, compact = false)
        instrumentation.runOnMainSync { rv.apply(ctx, FrameLayout(ctx)) }
    }

    private fun hasVisiblePixel(b: android.graphics.Bitmap): Boolean {
        val step = maxOf(1, minOf(b.width, b.height) / 40)
        var y = 0
        while (y < b.height) {
            var x = 0
            while (x < b.width) {
                if ((b.getPixel(x, y) ushr 24) > 0) return true
                x += step
            }
            y += step
        }
        return false
    }
}
