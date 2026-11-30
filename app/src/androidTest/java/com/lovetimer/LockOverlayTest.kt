package com.lovetimer

import android.content.Intent
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.lovetimer.lockscreen.LockOverlay
import com.lovetimer.lockscreen.LockOverlayActivity
import com.lovetimer.lockscreen.LockOverlayService
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 잠금화면 위젯 모드: 화면 UI + 실제 "화면 끄기 → 켜기" 흐름 */
@RunWith(AndroidJUnit4::class)
class LockOverlayTest {

    @get:Rule val rule = createAndroidComposeRule<LockOverlayActivity>()

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val ctx get() = instrumentation.targetContext

    private fun sh(cmd: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(cmd))
            .bufferedReader().use { it.readText() }

    @Test fun overlayScreenRenders() {
        rule.onNodeWithText("위로 밀어서 열기", substring = true).assertExists()
    }

    @Test fun overlayAppearsAfterScreenOffAndOn() {
        val pkg = ctx.packageName
        sh("appops set $pkg SYSTEM_ALERT_WINDOW allow")
        if (Build.VERSION.SDK_INT >= 33) sh("pm grant $pkg android.permission.POST_NOTIFICATIONS")
        rule.activityRule.scenario.onActivity { it.finish() }

        // 포그라운드에서 서비스 시작 (Android 12+ 백그라운드 시작 제한 때문에 앱 화면을 띄운 상태에서)
        ActivityScenario.launch(MainActivity::class.java).use { sc ->
            LockOverlay.save(ctx, LockOverlay.Config(enabled = true))
            sc.onActivity { LockOverlay.sync(it) }
            var waited = 0
            while (!LockOverlayService.running && waited < 5000) { Thread.sleep(100); waited += 100 }
            assertTrue("서비스가 시작되어야 함", LockOverlayService.running)
        }

        try {
            sh("input keyevent KEYCODE_SLEEP")
            Thread.sleep(3000)
            sh("input keyevent KEYCODE_WAKEUP")
            Thread.sleep(3000)
            val dump = sh("dumpsys activity activities")
            assertTrue("화면을 켰을 때 LockOverlayActivity가 떠 있어야 함", dump.contains("LockOverlayActivity"))
        } finally {
            LockOverlay.save(ctx, LockOverlay.Config(enabled = false))
            LockOverlay.sync(ctx)
            ctx.sendBroadcast(Intent(LockOverlayActivity.ACTION_CLOSE).setPackage(ctx.packageName))
            sh("input keyevent KEYCODE_WAKEUP")
            sh("wm dismiss-keyguard")
        }
    }
}
