package com.lovetimer.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.lovetimer.data.AnniversaryDao
import com.lovetimer.home.pinWidget
import com.lovetimer.ui.SectionTitle
import com.lovetimer.widget.LoveTimerWidget
import com.lovetimer.widget.WidgetEventLog
import com.lovetimer.widget.WidgetUpdater

/**
 * PHASE 4 사전 검증 화면 — "우리 위젯이 LockStar 목록에 뜨고, 추가되고, 실제로 갱신되는가?"
 * LockStar에서 위젯을 추가하고 이 화면으로 돌아오면 새 인스턴스와 이벤트 로그가 보인다.
 */
@Composable
fun DiagnosticsScreen() {
    val context = LocalContext.current
    var reload by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { reload++; onPauseOrDispose { } }
    val info = remember(reload) { DeviceInfo.summary(context) }
    val ids = remember(reload) { WidgetUpdater.allIds(context) }
    val log = remember(reload) { WidgetEventLog.read(context) }
    val dao = remember { AnniversaryDao(context) }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text("LockStar 호환성 테스트", style = MaterialTheme.typography.headlineSmall)

        SectionTitle("1. 기기 환경")
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                info.forEach { (k, v) ->
                    Row { Text(k, Modifier.weight(0.35f), fontSize = 13.sp); Text(v, Modifier.weight(0.65f), fontSize = 13.sp) }
                }
            }
        }

        SectionTitle("2. 테스트 순서")
        Text(
            """
            ① '기념일' 탭에서 기념일을 1개 이상 등록
            ② 홈 화면 위젯 확인: 아래 버튼 또는 홈 화면 길게 누르기 → 위젯 → LOVE TIMER
            ③ Good Lock → LockStar → 잠금화면 편집 → 위젯 추가 → 목록에서 'LOVE TIMER' 검색
               (기본·미니 두 종류가 각각 보이는지 확인)
            ④ 추가 후 이 화면으로 돌아와 아래 '배치된 위젯'에 새 #ID가 생겼는지 확인
            ⑤ 잠금화면에서 확인: 숫자 표시 / 초가 흐르는지 / 디자인 색·투명도 / 탭 동작
            ⑥ AOD에서 확인: 표시 여부와 초 갱신 여부
            ⑦ 재부팅 후 ⑤ 다시 확인 (Chronometer 테스트 디자인 포함)
            ⑧ 잠금화면 위젯이 비어 보이면: 설정 → '호환 모드' 켜고 다시 확인
            ⑨ '로그 복사'로 결과를 공유
            """.trimIndent(),
            fontSize = 13.sp,
        )
        Row {
            OutlinedButton(onClick = { pinWidget(context, false) }, Modifier.weight(1f).padding(end = 4.dp)) { Text("기본 위젯 핀") }
            OutlinedButton(onClick = { pinWidget(context, true) }, Modifier.weight(1f).padding(start = 4.dp)) { Text("미니 위젯 핀") }
        }
        Button(onClick = { openLockStar(context) }, Modifier.fillMaxWidth()) { Text("LockStar / Good Lock 열기") }

        SectionTitle("3. 배치된 위젯 (${ids.size}개)")
        if (ids.isEmpty()) Text("없음", fontSize = 13.sp)
        ids.forEach { (id, compact) ->
            val inst = dao.instance(id)
            Text(
                "#$id ${if (compact) "미니" else "기본"} · host=${LoveTimerWidget.hostName(inst?.hostCategory ?: -1)}" +
                    (inst?.label?.let { " · $it" } ?: ""),
                fontSize = 13.sp,
            )
        }
        Text(
            "※ LockStar가 위젯을 HOME_SCREEN 카테고리로 등록할 수도 있습니다. " +
                "LockStar에서 추가한 직후 새로 생긴 #ID를 '내 위젯'에서 '잠금화면'으로 메모해 두세요.",
            fontSize = 11.sp,
        )

        SectionTitle("4. 위젯 이벤트 로그")
        Row {
            OutlinedButton(onClick = { copyReport(context, info, log) }, Modifier.weight(1f).padding(end = 4.dp)) { Text("로그 복사") }
            OutlinedButton(onClick = { WidgetEventLog.clear(context); reload++ }, Modifier.weight(1f).padding(start = 4.dp)) { Text("로그 지우기") }
        }
        OutlinedButton(onClick = { WidgetUpdater.updateAll(context); reload++ }, Modifier.fillMaxWidth()) { Text("모든 위젯 강제 갱신") }
        Card(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Column(Modifier.padding(12.dp)) {
                if (log.isEmpty()) Text("기록 없음", fontSize = 12.sp)
                log.take(60).forEach { Text(it, fontSize = 11.sp, fontFamily = FontFamily.Monospace) }
            }
        }
    }
}

private fun openLockStar(context: Context) {
    val pm = context.packageManager
    val intent = pm.getLaunchIntentForPackage(DeviceInfo.PKG_LOCKSTAR)
        ?: pm.getLaunchIntentForPackage(DeviceInfo.PKG_GOOD_LOCK)
    if (intent != null) context.startActivity(intent)
    else Toast.makeText(context, "Good Lock이 설치되어 있지 않습니다. Galaxy Store에서 설치하세요.", Toast.LENGTH_LONG).show()
}

private fun copyReport(context: Context, info: List<Pair<String, String>>, log: List<String>) {
    val text = buildString {
        appendLine("LOVE TIMER 호환성 리포트")
        appendLine("그리기 방식: ${LoveTimerWidget.renderMode(context)}")
        info.forEach { (k, v) -> appendLine("$k: $v") }
        appendLine("--- 로그 ---")
        log.forEach { appendLine(it) }
    }
    context.getSystemService(ClipboardManager::class.java)
        .setPrimaryClip(ClipData.newPlainText("LOVE TIMER report", text))
    Toast.makeText(context, "복사됨", Toast.LENGTH_SHORT).show()
}
