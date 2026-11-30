package com.lovetimer.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovetimer.anniversary.AnniversaryManager
import com.lovetimer.design.ChoiceRow
import com.lovetimer.design.DesignRepository
import com.lovetimer.design.LockWallpaper
import com.lovetimer.design.SliderRow
import com.lovetimer.ui.LabeledSwitch
import com.lovetimer.ui.SectionTitle
import com.lovetimer.widget.WidgetUpdater

/**
 * 잠금화면 배경 모드 — 잠금화면 위젯을 지원하지 않는 기기에서도 LOVE TIMER를 잠금화면에 표시한다.
 */
@Composable
fun LockWallpaperScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var cfg by remember { mutableStateOf(LockWallpaper.load(context)) }
    val designs = remember { DesignRepository(context).all() }
    val anniversaries = remember { AnniversaryManager(context).all() }
    var busy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val name = LockWallpaper.importPhoto(context, uri)
            if (name == null) Toast.makeText(context, "사진을 불러오지 못했습니다", Toast.LENGTH_SHORT).show()
            else cfg = cfg.copy(photo = name)
        }
    }

    // 실제 화면 비율로 줄여 그린 미리보기 (적용 결과와 같은 코드)
    val preview = remember(cfg, designs, anniversaries) { LockWallpaper.compose(context, cfg, scale = 0.28f).asImageBitmap() }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ 설정") }
            Text("잠금화면 배경 모드", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            "잠금화면 위젯을 쓸 수 없는 기기용 방식입니다. 사진 위에 디자인을 그려 잠금화면 배경으로 설정하고, " +
                "날짜가 바뀌면 자동으로 다시 그립니다. 배경 이미지라서 초 단위 타이머는 표시되지 않습니다.",
            fontSize = 12.sp,
        )

        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            Image(
                preview, "잠금화면 미리보기",
                Modifier.width(200.dp).clip(RoundedCornerShape(18.dp)),
                contentScale = ContentScale.FillWidth,
            )
        }

        SectionTitle("바탕 사진")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }, modifier = Modifier.weight(1f)) { Text(if (cfg.photo == null) "사진 선택" else "사진 바꾸기") }
            if (cfg.photo != null) OutlinedButton(onClick = { cfg = cfg.copy(photo = null) }) { Text("기본 그라데이션") }
        }

        SectionTitle("디자인 · 기념일")
        ChoiceRow(
            "디자인",
            listOf<Pair<Long?, String>>(null to "기본") + designs.map { it.id to it.name },
            cfg.designId,
        ) { cfg = cfg.copy(designId = it) }
        ChoiceRow(
            "기념일",
            listOf<Pair<Long?, String>>(null to "대표 기념일") + anniversaries.map { it.id to "${it.emoji} ${it.title}" },
            cfg.anniversaryId,
        ) { cfg = cfg.copy(anniversaryId = it) }

        SectionTitle("배치")
        SliderRow("세로 위치", cfg.centerY, 0.15f..0.9f, { cfg = cfg.copy(centerY = it) }, format = { "${(it * 100).toInt()}%" })
        SliderRow("크기", cfg.widthFraction, 0.4f..0.96f, { cfg = cfg.copy(widthFraction = it) }, format = { "${(it * 100).toInt()}%" })
        Text("※ 시계·알림이 겹치지 않도록 위치를 조절하세요. 시계 위치는 기기마다 다릅니다.", fontSize = 11.sp)

        SectionTitle("적용")
        LabeledSwitch("날짜가 바뀌면 자동으로 다시 그리기", cfg.enabled) { cfg = cfg.copy(enabled = it) }
        Button(
            enabled = !busy,
            onClick = {
                busy = true
                LockWallpaper.save(context, cfg)
                val app = context.applicationContext
                val c = cfg
                Thread {
                    val ok = LockWallpaper.apply(app, c)
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        busy = false
                        Toast.makeText(
                            context,
                            if (ok) "잠금화면 배경을 적용했습니다" else "이 기기에서 잠금화면 배경을 바꾸지 못했습니다 (진단 로그 확인)",
                            Toast.LENGTH_LONG,
                        ).show()
                        WidgetUpdater.scheduleNext(app)
                    }
                }.start()
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (busy) "적용 중…" else "잠금화면에 적용") }
        Text(
            "※ 원래 잠금화면 배경은 앱이 읽을 수 없어 자동으로 되돌릴 수 없습니다. 그만 쓰려면 자동 갱신을 끄고 " +
                "기기 설정에서 배경화면을 다시 지정하세요.\n" +
                "※ 일부 기기(제조사 테마가 잠금화면을 관리하는 경우)는 잠금화면만 따로 바꾸지 못하거나 홈 화면 배경도 함께 바뀔 수 있습니다.\n" +
                "※ Android 12 이상은 배경화면 색에 맞춰 시스템 테마 색이 바뀔 수 있습니다.",
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
