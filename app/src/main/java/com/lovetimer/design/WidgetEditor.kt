package com.lovetimer.design

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovetimer.anniversary.AnniversaryManager
import com.lovetimer.data.WidgetDesignEntity
import com.lovetimer.ui.LabeledSwitch

private enum class EditorTab(val label: String) {
    BACKGROUND("배경"), NUMBER("숫자"), TEXT("제목·정보"), LAYOUT("배치"), DECO("장식")
}

private val quickDecorations = listOf("♥", "♡", "❤", "💕", "✦", "✧", "✨", "⭐", "🌙", "🌸", "🌷", "🌿", "🍀", "🎀", "💍", "☕", "🐻", "🐰")

/**
 * PHASE 6 — 자유 편집기.
 * 상단 미리보기는 위젯과 같은 렌더러로 그려지며 값이 바뀔 때마다 즉시 갱신된다.
 * 갤러리 테마는 읽기 전용이므로 편집 결과는 항상 '내 디자인'으로 저장된다.
 */
@Composable
fun WidgetEditorScreen(designId: Long, onDone: (Long?) -> Unit) {
    val context = LocalContext.current
    val repo = remember { DesignRepository(context) }
    val primary = remember { AnniversaryManager(context).primary() }
    val original = remember { repo.get(designId) ?: repo.default() }

    var spec by remember { mutableStateOf(original.spec) }
    var name by remember { mutableStateOf(if (original.isPreset) "${original.name} 커스텀" else original.name) }
    var tab by remember { mutableStateOf(EditorTab.BACKGROUND) }
    var wallpaper by remember { mutableStateOf(PreviewWallpaper.DUSK) }
    var showMini by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }
    val dirty = spec != original.spec || (!original.isPreset && name != original.name)

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val file = DesignRepository.importBackground(context, uri)
            if (file == null) Toast.makeText(context, "사진을 불러오지 못했습니다", Toast.LENGTH_SHORT).show()
            else spec = spec.copy(bgImage = file, bgAlpha = if (spec.bgAlpha < 120) 255 else spec.bgAlpha)
        }
    }

    fun save(asCopy: Boolean) {
        val target = if (asCopy || original.isPreset || original.id == 0L) {
            WidgetDesignEntity(name = name.ifBlank { "내 디자인" }, presetKey = null, spec = spec)
        } else {
            original.copy(name = name.ifBlank { original.name }, spec = spec)
        }
        val id = repo.save(target)
        Toast.makeText(context, if (asCopy) "복제본을 저장했습니다" else "저장했습니다 · 이 디자인을 쓰는 위젯도 갱신됩니다", Toast.LENGTH_SHORT).show()
        onDone(id)
    }

    Column(Modifier.fillMaxSize()) {
        // ── 고정 영역: 상단 바 + 실시간 미리보기 ──
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { if (dirty) confirmExit = true else onDone(null) }) { Text("‹ 닫기") }
                    Text("자유 편집기", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { spec = original.spec }, enabled = dirty) { Text("되돌리기") }
                }
                DesignPreview(
                    spec, primary, Modifier.fillMaxWidth(if (showMini) 0.6f else 1f).align(Alignment.CenterHorizontally),
                    widgetW = if (showMini) PreviewSize.MINI_W else PreviewSize.FULL_W,
                    widgetH = if (showMini) PreviewSize.MINI_H else PreviewSize.FULL_H,
                    wallpaper = wallpaper, wallpaperPadding = 10f,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
                    item { Chip(if (showMini) "미니 보기" else "기본 보기", true) { showMini = !showMini } }
                    items(PreviewWallpaper.entries) { w -> Chip(w.label, w == wallpaper) { wallpaper = w } }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
                    items(EditorTab.entries) { t -> Chip(t.label, t == tab) { tab = t } }
                }
            }
        }
        HorizontalDivider()

        // ── 편집 영역 ──
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            when (tab) {
                EditorTab.BACKGROUND -> {
                    ColorField("배경색", spec.bgColor, { spec = spec.copy(bgColor = it) })
                    LabeledSwitch("그라데이션", spec.bgColor2 != null) {
                        spec = spec.copy(bgColor2 = if (it) 0xFF8E24AA.toInt() else null)
                    }
                    spec.bgColor2?.let { c2 -> ColorField("그라데이션 아래 색", c2, { spec = spec.copy(bgColor2 = it) }) }
                    SliderRow("배경 불투명도", spec.bgAlpha.toFloat(), 0f..255f, { spec = spec.copy(bgAlpha = it.toInt()) },
                        format = { "${(it / 2.55f).toInt()}%" })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }, modifier = Modifier.weight(1f)) { Text(if (spec.bgImage == null) "배경 사진 선택" else "사진 바꾸기") }
                        if (spec.bgImage != null) {
                            OutlinedButton(onClick = { spec = spec.copy(bgImage = null) }) { Text("사진 제거") }
                        }
                    }
                    if (spec.bgImage != null) {
                        SliderRow("사진 어둡게", spec.bgImageDim.toFloat(), 0f..220f, { spec = spec.copy(bgImageDim = it.toInt()) },
                            format = { "${(it / 2.55f).toInt()}%" })
                    }
                    SliderRow("모서리 둥글기", spec.cornerDp.toFloat(), 0f..40f, { spec = spec.copy(cornerDp = it.toInt()) },
                        format = { "${it.toInt()}dp" })
                    LabeledSwitch("테두리", spec.borderColor != null) {
                        spec = spec.copy(borderColor = if (it) 0xFFFFFFFF.toInt() else null, borderWidthDp = if (it) 1.5f else 0f)
                    }
                    spec.borderColor?.let { bc ->
                        ColorField("테두리 색", bc, { spec = spec.copy(borderColor = it) }, withAlpha = true)
                        SliderRow("테두리 두께", spec.borderWidthDp, 0.5f..6f, { spec = spec.copy(borderWidthDp = it) },
                            format = { "%.1fdp".format(it) })
                    }
                }

                EditorTab.NUMBER -> {
                    FontField("숫자 글꼴", spec.numberFont, "D+1,234") { spec = spec.copy(numberFont = it) }
                    SliderRow("숫자 크기", spec.numberSizeSp, 18f..90f, { spec = spec.copy(numberSizeSp = it) },
                        format = { "${it.toInt()}" })
                    ColorField("숫자 색", spec.numberColor, { spec = spec.copy(numberColor = it) }, withAlpha = true)
                    ChoiceRow("표기 방식", NumberFormat.all, spec.numberFormat) { spec = spec.copy(numberFormat = it) }
                    SliderRow("자간", spec.numberLetterSpacing, -0.1f..0.4f, { spec = spec.copy(numberLetterSpacing = it) },
                        format = { "%.2f".format(it) })
                    LabeledSwitch("그림자 (밝은 배경화면에서 잘 보이게)", spec.numberShadow) { spec = spec.copy(numberShadow = it) }
                }

                EditorTab.TEXT -> {
                    LabeledSwitch("제목 표시", spec.showTitle) { spec = spec.copy(showTitle = it) }
                    if (spec.showTitle) {
                        FontField("제목 글꼴", spec.titleFont, "우리의 기념일") { spec = spec.copy(titleFont = it) }
                        SliderRow("제목 크기", spec.titleSizeSp, 8f..28f, { spec = spec.copy(titleSizeSp = it) }, format = { "${it.toInt()}" })
                        ColorField("제목 색", spec.titleColor, { spec = spec.copy(titleColor = it) }, withAlpha = true)
                        SliderRow("제목 자간", spec.titleLetterSpacing, 0f..0.5f, { spec = spec.copy(titleLetterSpacing = it) },
                            format = { "%.2f".format(it) })
                        LabeledSwitch("영문 대문자로", spec.titleUppercase) { spec = spec.copy(titleUppercase = it) }
                        LabeledSwitch("제목을 숫자 아래에", spec.titleBelowNumber) { spec = spec.copy(titleBelowNumber = it) }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    LabeledSwitch("시작일 표시", spec.showStartDate) { spec = spec.copy(showStartDate = it) }
                    LabeledSwitch("초 단위 타이머", spec.showSeconds) { spec = spec.copy(showSeconds = it) }
                    if (spec.showSeconds) {
                        SliderRow("타이머 크기", spec.secondsSizeSp, 9f..28f, { spec = spec.copy(secondsSizeSp = it) }, format = { "${it.toInt()}" })
                        ChoiceRow(
                            "타이머 방식 (실기기 비교용)",
                            listOf(Engine.TEXTCLOCK to "TextClock (권장)", Engine.CHRONOMETER to "Chronometer"),
                            spec.secondsEngine,
                        ) { spec = spec.copy(secondsEngine = it) }
                    }
                    if (spec.showStartDate || spec.showSeconds) {
                        ColorField("시작일·타이머 색", spec.subColor, { spec = spec.copy(subColor = it) }, withAlpha = true)
                        SliderRow("시작일 크기", spec.subSizeSp, 8f..20f, { spec = spec.copy(subSizeSp = it) }, format = { "${it.toInt()}" })
                    }
                    Text("※ 초 단위 숫자는 시스템이 직접 그리므로 기기 기본 글꼴로 표시됩니다.", fontSize = 11.sp)
                }

                EditorTab.LAYOUT -> {
                    ChoiceRow("정렬", Align.all, spec.align) { spec = spec.copy(align = it) }
                    SliderRow("안쪽 여백", spec.paddingDp.toFloat(), 4f..36f, { spec = spec.copy(paddingDp = it.toInt()) },
                        format = { "${it.toInt()}dp" })
                    SliderRow("줄 간격", spec.spacingDp.toFloat(), 0f..20f, { spec = spec.copy(spacingDp = it.toInt()) },
                        format = { "${it.toInt()}dp" })
                    Text("글자가 위젯보다 크면 전체가 자동으로 같은 비율로 줄어듭니다.", fontSize = 11.sp)
                }

                EditorTab.DECO -> {
                    OutlinedTextField(
                        spec.decoration, { spec = spec.copy(decoration = it.take(12)) },
                        label = { Text("장식 (이모지·기호, 비우면 없음)") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                        item { Chip("없음", spec.decoration.isEmpty()) { spec = spec.copy(decoration = "") } }
                        items(quickDecorations) { d -> Chip(d, spec.decoration == d) { spec = spec.copy(decoration = d) } }
                    }
                    if (spec.decoration.isNotBlank()) {
                        ChoiceRow("위치", DecorationPosition.all, spec.decorationPosition) { spec = spec.copy(decorationPosition = it) }
                        SliderRow("장식 크기", spec.decorationSizeSp, 8f..36f, { spec = spec.copy(decorationSizeSp = it) }, format = { "${it.toInt()}" })
                        ColorField("기호 색 (이모지는 원래 색)", spec.decorationColor, { spec = spec.copy(decorationColor = it) }, withAlpha = true)
                    }
                }
            }
        }

        // ── 저장 영역 ──
        HorizontalDivider()
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            OutlinedTextField(name, { name = it.take(30) }, label = { Text("디자인 이름") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                if (!original.isPreset && original.id != 0L) {
                    OutlinedButton(onClick = { save(asCopy = true) }, modifier = Modifier.weight(1f)) { Text("복제 저장") }
                }
                Button(onClick = { save(asCopy = false) }, modifier = Modifier.weight(1f)) {
                    Text(if (original.isPreset || original.id == 0L) "내 디자인으로 저장" else "저장")
                }
            }
        }
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("저장하지 않고 나갈까요?") },
            text = { Text("변경한 내용이 사라집니다.") },
            confirmButton = { TextButton(onClick = { confirmExit = false; onDone(null) }) { Text("나가기") } },
            dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("계속 편집") } },
        )
    }
}
