package com.lovetimer

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.lovetimer.anniversary.AnniversaryManager
import com.lovetimer.data.AnniversaryEntity
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** 앱을 실제로 띄워 모든 탭·갤러리·상세·편집기 화면을 열어 보고 크래시가 없는지 확인한다. */
@RunWith(AndroidJUnit4::class)
class AppSmokeTest {

    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Before fun data() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        if (AnniversaryManager(ctx).all().isEmpty()) {
            AnniversaryManager(ctx).save(
                AnniversaryEntity(title = "우리", epochDay = LocalDate.now().minusDays(99).toEpochDay(), isPrimary = true)
            )
        }
    }

    private fun tab(label: String) {
        rule.onNode(hasText(label) and hasClickAction()).performClick()
        rule.waitForIdle()
    }

    @Test fun walkThroughAllScreens() {
        rule.onNodeWithText("LOVE TIMER").assertIsDisplayed()

        tab("기념일")
        rule.onNodeWithText("기념일 관리").assertIsDisplayed()

        tab("내 위젯")
        rule.onNodeWithText("내 위젯", useUnmergedTree = true)

        tab("설정")
        rule.onNodeWithText("호환 모드 (텍스트로 그리기)").assertIsDisplayed()
        rule.onNodeWithText("잠금화면 배경 모드").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("바탕 사진").performScrollTo().assertIsDisplayed()

        tab("설정")
        rule.onNodeWithText("잠금화면 위젯 모드").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("1. 권한").performScrollTo().assertIsDisplayed()

        tab("설정")
        rule.onNodeWithText("잠금화면 호환성 테스트").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("1. 기기 환경").assertIsDisplayed()
        rule.onNodeWithText("2. 이 기기에서 잠금화면에 띄우는 방법").assertIsDisplayed()

        tab("갤러리")
        rule.onNodeWithText("디자인 갤러리").assertIsDisplayed()
        rule.onNodeWithText("Frosted Glass").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("위젯에 적용").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("복제해서 편집").performScrollTo().performClick()
        rule.waitForIdle()

        // 편집기: 탭 5개를 모두 열어 본다
        rule.onNodeWithText("자유 편집기").assertIsDisplayed()
        for (t in listOf("숫자", "제목·정보", "배치", "장식", "배경")) {
            rule.onAllNodesWithText(t).onFirst().performClick()
            rule.waitForIdle()
        }
        rule.onNodeWithText("저장").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("위젯에 적용").performScrollTo().assertIsDisplayed() // 저장 후 상세 화면으로 이동
    }
}
