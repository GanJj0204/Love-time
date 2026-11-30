package com.lovetimer.home

import android.appwidget.AppWidgetManager
import android.content.ComponentName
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovetimer.anniversary.AnniversaryManager
import com.lovetimer.anniversary.TimeCalculator
import com.lovetimer.ui.AnniversaryEditorDialog
import com.lovetimer.design.DesignPreview
import com.lovetimer.design.DesignRepository
import com.lovetimer.ui.Gap
import com.lovetimer.ui.SectionTitle
import com.lovetimer.ui.rememberNow
import com.lovetimer.widget.LoveTimerCompactProvider
import com.lovetimer.widget.LoveTimerWidgetProvider

@Composable
fun HomeScreen(onOpenTest: () -> Unit, onOpenGallery: () -> Unit) {
    val context = LocalContext.current
    val manager = remember { AnniversaryManager(context) }
    var reload by remember { mutableIntStateOf(0) }
    val primary = remember(reload) { manager.primary() }
    val design = remember { DesignRepository(context).default() }
    var showEditor by remember { mutableStateOf(false) }
    val now by rememberNow()

    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text("LOVE TIMER", style = MaterialTheme.typography.headlineMedium)
        Gap(12)
        DesignPreview(design.spec, primary, Modifier.fillMaxWidth())

        if (primary == null) {
            Gap(16)
            Button(onClick = { showEditor = true }, modifier = Modifier.fillMaxWidth()) { Text("첫 기념일 등록하기") }
        } else {
            val today = now.atZone(primary.zone).toLocalDate()
            val e = TimeCalculator.elapsed(primary.start, now)
            val p = TimeCalculator.period(primary.date, today)
            SectionTitle(if (e.isFuture) "남은 시간" else "함께한 시간")
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("${"%,d".format(e.days)}일 ${e.hms}", fontSize = 22.sp)
                    Text("${p.years}년 ${p.months}개월 ${p.days}일", fontSize = 14.sp)
                    Text("총 ${"%,d".format(e.totalMillis / 1000)}초", fontSize = 12.sp)
                }
            }
            SectionTitle("다가오는 기념일")
            TimeCalculator.upcomingMilestones(primary.date, today, primary.startDayIsOne).forEach { m ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(m.label, Modifier.weight(1f))
                    Text("${m.date}  ·  ${if (m.daysLeft == 0L) "오늘!" else "D-${m.daysLeft}"}")
                }
            }
        }

        SectionTitle("위젯")
        OutlinedButton(onClick = { pinWidget(context, false) }, modifier = Modifier.fillMaxWidth()) {
            Text("홈 화면에 기본 위젯 추가")
        }
        OutlinedButton(onClick = { pinWidget(context, true) }, modifier = Modifier.fillMaxWidth()) {
            Text("홈 화면에 미니 위젯 추가")
        }
        Button(onClick = onOpenGallery, modifier = Modifier.fillMaxWidth()) { Text("디자인 갤러리 둘러보기") }
        OutlinedButton(onClick = onOpenTest, modifier = Modifier.fillMaxWidth()) { Text("잠금화면 호환성 테스트") }
    }

    if (showEditor) {
        AnniversaryEditorDialog(null, onDismiss = { showEditor = false }) {
            manager.save(it.copy(isPrimary = true)); showEditor = false; reload++
        }
    }
}

fun pinWidget(context: Context, compact: Boolean) {
    val mgr = AppWidgetManager.getInstance(context)
    val cn = ComponentName(
        context,
        if (compact) LoveTimerCompactProvider::class.java else LoveTimerWidgetProvider::class.java
    )
    if (android.os.Build.VERSION.SDK_INT >= 26 && mgr.isRequestPinAppWidgetSupported) {
        mgr.requestPinAppWidget(cn, null, null)
    } else {
        Toast.makeText(context, "이 런처는 앱에서 위젯 추가를 지원하지 않습니다. 홈 화면을 길게 눌러 추가하세요.", Toast.LENGTH_LONG).show()
    }
}
