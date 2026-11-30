package com.lovetimer.lockscreen

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.lovetimer.anniversary.AnniversaryManager
import com.lovetimer.design.ChoiceRow
import com.lovetimer.design.DesignPreview
import com.lovetimer.design.DesignRepository
import com.lovetimer.design.PreviewWallpaper
import com.lovetimer.settings.DeviceInfo
import com.lovetimer.ui.LabeledSwitch
import com.lovetimer.ui.Rose
import com.lovetimer.ui.SectionTitle

/** 잠금화면 위젯 모드 설정 */
@Composable
fun LockOverlayScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var cfg by remember { mutableStateOf(LockOverlay.load(context)) }
    var reload by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { reload++; onPauseOrDispose { } }
    val canOverlay = remember(reload) { LockOverlay.canDrawOverlays(context) }
    val needNotif = remember(reload) { LockOverlay.needsNotificationPermission(context) }
    val designs = remember { DesignRepository(context).all() }
    val anniversaries = remember { AnniversaryManager(context).all() }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { reload++ }

    fun update(c: LockOverlay.Config) {
        cfg = c
        LockOverlay.save(context, c)
        LockOverlay.sync(context)
    }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ 설정") }
            Text("잠금화면 위젯 모드", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            "잠금화면 위젯을 지원하지 않는 기기에서도 화면을 켜면 잠금화면에 LOVE TIMER가 보이게 합니다. " +
                "초 단위까지 실시간으로 움직이며, 위로 밀면 평소처럼 지문·PIN으로 잠금이 풀립니다.",
            fontSize = 12.sp,
        )

        SectionTitle("1. 권한")
        PermissionRow(
            "다른 앱 위에 표시",
            "화면이 꺼진 동안 잠금화면용 화면을 준비하는 데 필요합니다",
            canOverlay,
        ) { context.startActivity(LockOverlay.overlaySettingsIntent(context)) }
        if (Build.VERSION.SDK_INT >= 33) {
            PermissionRow("알림", "실행 중 표시(작은 알림)에 필요합니다", !needNotif) {
                notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (DeviceInfo.isXiaomiFamily) {
            Text(
                "샤오미: 설정 → 앱 → LOVE TIMER → 기타 권한 → '잠금화면에 표시'와 '백그라운드에서 팝업 창 표시'도 켜 주세요.",
                fontSize = 12.sp, color = Rose,
            )
        }

        SectionTitle("2. 표시할 내용")
        ChoiceRow(
            "디자인", listOf<Pair<Long?, String>>(null to "기본") + designs.map { it.id to it.name }, cfg.designId,
        ) { update(cfg.copy(designId = it)) }
        ChoiceRow(
            "기념일", listOf<Pair<Long?, String>>(null to "대표 기념일") + anniversaries.map { it.id to "${it.emoji} ${it.title}" },
            cfg.anniversaryId,
        ) { update(cfg.copy(anniversaryId = it)) }
        LabeledSwitch("시계·날짜 표시", cfg.showClock) { update(cfg.copy(showClock = it)) }
        val design = designs.firstOrNull { it.id == cfg.designId } ?: DesignRepository(context).default()
        val anniv = anniversaries.firstOrNull { it.id == cfg.anniversaryId } ?: anniversaries.firstOrNull()
        DesignPreview(design.spec, anniv, Modifier.fillMaxWidth().padding(vertical = 8.dp), wallpaper = PreviewWallpaper.BLACK)

        SectionTitle("3. 켜기")
        LabeledSwitch("잠금화면 위젯 모드 사용", cfg.enabled) { on ->
            update(cfg.copy(enabled = on))
            if (on && !canOverlay) context.startActivity(LockOverlay.overlaySettingsIntent(context))
            if (on && needNotif) notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        if (cfg.enabled && !canOverlay) {
            Text("⚠ '다른 앱 위에 표시' 권한을 허용해야 동작합니다.", color = Rose, fontSize = 12.sp)
        }
        OutlinedButton(onClick = { LockOverlay.showNow(context) }, modifier = Modifier.fillMaxWidth()) {
            Text("지금 미리 보기")
        }
        Text(
            "※ 시스템 잠금화면의 알림은 LOVE TIMER 화면 뒤에 있습니다. 위로 밀면 바로 보입니다.\n" +
                "※ 삼성 LockStar나 Android 16+ 잠금화면 위젯을 쓸 수 있는 기기는 그쪽이 더 자연스럽습니다.\n" +
                "※ 상시 알림 1개가 표시됩니다(최소 중요도). 화면이 꺼질 때만 동작해 배터리 영향은 거의 없습니다.",
            fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun PermissionRow(title: String, desc: String, granted: Boolean, onRequest: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp)
            Text(desc, fontSize = 11.sp)
        }
        if (granted) Text("허용됨 ✓", color = Rose, fontSize = 13.sp)
        else Button(onClick = onRequest) { Text("허용하기") }
    }
}
