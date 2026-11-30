package com.lovetimer.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.lovetimer.ui.SectionTitle
import com.lovetimer.widget.LoveTimerWidget
import com.lovetimer.widget.WidgetUpdater
import com.lovetimer.ui.LabeledSwitch
import androidx.compose.material3.Button
import androidx.compose.runtime.mutableStateOf

@Composable
fun SettingsScreen(onOpenTest: () -> Unit, onOpenLockWallpaper: () -> Unit, onOpenLockOverlay: () -> Unit) {
    val context = LocalContext.current
    var reload by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { reload++; onPauseOrDispose { } }
    val exact = remember(reload) { DeviceInfo.canExactAlarm(context) }
    val battery = remember(reload) { DeviceInfo.ignoringBatteryOpt(context) }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text("설정", style = MaterialTheme.typography.headlineSmall)

        SectionTitle("위젯 갱신")
        Text(
            "초 단위 숫자는 시스템이 직접 그리므로 배터리를 거의 쓰지 않습니다. 앱은 자정·기준 시각에만 깨어나 날짜를 바꿉니다.",
            fontSize = 13.sp,
        )
        Text("정확한 알람: ${if (exact) "허용됨" else "허용 안 됨 (자정 갱신이 몇 분 늦을 수 있음)"}", fontSize = 13.sp)
        if (!exact && Build.VERSION.SDK_INT >= 31) {
            OutlinedButton(onClick = { openExactAlarm(context) }, Modifier.fillMaxWidth()) { Text("정확한 알람 허용하기") }
        }
        Text("배터리 최적화: ${if (battery) "제외됨" else "적용 중"}", fontSize = 13.sp)
        if (!battery) {
            OutlinedButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }, Modifier.fillMaxWidth()) { Text("배터리 최적화 설정 열기") }
            Text(DeviceInfo.batteryGuide(), fontSize = 12.sp)
        }
        OutlinedButton(onClick = { WidgetUpdater.updateAll(context) }, Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text("모든 위젯 지금 새로고침")
        }

        SectionTitle("위젯 그리기 방식")
        var textMode by remember { mutableStateOf(LoveTimerWidget.renderMode(context) == LoveTimerWidget.MODE_TEXT) }
        LabeledSwitch("호환 모드 (텍스트로 그리기)", textMode) {
            textMode = it
            LoveTimerWidget.setRenderMode(context, if (it) LoveTimerWidget.MODE_TEXT else LoveTimerWidget.MODE_RENDER)
            WidgetUpdater.updateAll(context)
        }
        Text(
            "기본은 편집기 미리보기와 똑같이 보이는 이미지 방식입니다. 잠금화면·일부 런처에서 위젯이 비어 보이거나 " +
                "'위젯을 불러올 수 없음'이 뜨면 켜 보세요. 글꼴·사진·장식은 단순화됩니다.",
            fontSize = 12.sp,
        )

        SectionTitle("잠금화면")
        Button(onClick = onOpenLockOverlay, modifier = Modifier.fillMaxWidth()) { Text("잠금화면 위젯 모드") }
        Text("모든 기기에서 잠금화면에 LOVE TIMER(초 단위 포함)를 표시합니다.", fontSize = 12.sp)
        OutlinedButton(onClick = onOpenLockWallpaper, modifier = Modifier.fillMaxWidth()) { Text("잠금화면 배경 모드") }
        OutlinedButton(onClick = onOpenTest, modifier = Modifier.fillMaxWidth()) { Text("잠금화면 호환성 테스트") }

        SectionTitle("정보")
        val version = remember {
            runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
        }
        Text("LOVE TIMER Galaxy Edition $version", fontSize = 13.sp)
        Text("포함 글꼴: Playfair Display, Dancing Script, Great Vibes, Italiana, Bebas Neue, Abril Fatface, Pacifico, Josefin Sans, 고운돋움, 고운바탕 — SIL Open Font License 1.1", fontSize = 11.sp)
    }
}

private fun openExactAlarm(context: Context) {
    if (Build.VERSION.SDK_INT >= 31) {
        context.startActivity(
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
        )
    }
}
