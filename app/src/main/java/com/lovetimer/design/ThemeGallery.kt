package com.lovetimer.design

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import com.lovetimer.data.AnniversaryDao
import com.lovetimer.home.pinWidget
import com.lovetimer.ui.Gap
import com.lovetimer.ui.RadioRow
import com.lovetimer.ui.Rose
import com.lovetimer.ui.SectionTitle
import com.lovetimer.widget.LoveTimerWidget
import com.lovetimer.widget.WidgetUpdater

private const val FILTER_ALL = "전체"
private const val FILTER_FAV = "♥ 즐겨찾기"
private const val FILTER_MINE = "내 디자인"

/** PHASE 5 — 디자인 갤러리 */
@Composable
fun ThemeGalleryScreen(onOpen: (Long) -> Unit, onNew: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { DesignRepository(context) }
    val primary = remember { AnniversaryManager(context).primary() }
    var reload by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { reload++; onPauseOrDispose { } }
    val designs = remember(reload) { repo.all() }
    var filter by remember { mutableStateOf(FILTER_ALL) }

    val filters = listOf(FILTER_ALL, FILTER_FAV, FILTER_MINE) + DesignPresets.categories
    val shown = designs.filter { d ->
        when (filter) {
            FILTER_ALL -> d.presetKey == null || DesignPresets.byKey[d.presetKey]?.category != DesignPresets.CAT_TEST
            FILTER_FAV -> d.isFavorite
            FILTER_MINE -> !d.isPreset
            else -> DesignPresets.byKey[d.presetKey]?.category == filter
        }
    }

    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("디자인 갤러리", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            Button(onClick = onNew) { Text("+ 새 디자인") }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 10.dp)) {
            items(filters) { f -> Chip(f, f == filter) { filter = f } }
        }
        if (shown.isEmpty()) {
            Text(
                when (filter) {
                    FILTER_FAV -> "즐겨찾기한 디자인이 없습니다. 상세 화면에서 ♡를 눌러 추가하세요."
                    FILTER_MINE -> "아직 만든 디자인이 없습니다. '+ 새 디자인' 또는 테마를 복제해서 시작하세요."
                    else -> "디자인이 없습니다."
                },
                fontSize = 13.sp,
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            items(shown, key = { it.id }) { d ->
                Card(Modifier.clickable { onOpen(d.id) }) {
                    DesignPreview(
                        d.spec, primary, Modifier.fillMaxWidth(),
                        wallpaper = PreviewWallpaper.DUSK, wallpaperPadding = 8f,
                    )
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(d.name, fontSize = 13.sp, maxLines = 1)
                            Text(
                                d.presetKey?.let { DesignPresets.byKey[it]?.category } ?: "내 디자인",
                                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            )
                        }
                        if (d.isFavorite) Text("♥", color = Rose)
                    }
                }
            }
        }
    }
}

/** PHASE 5 — 디자인 상세 미리보기 */
@Composable
fun DesignDetailScreen(id: Long, onEdit: (Long) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { DesignRepository(context) }
    val primary = remember { AnniversaryManager(context).primary() }
    var reload by remember { mutableIntStateOf(0) }
    val design = remember(reload) { repo.get(id) }
    var wallpaper by remember { mutableStateOf(PreviewWallpaper.DUSK) }
    var applying by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    if (design == null) {
        Text("디자인을 찾을 수 없습니다.", Modifier.padding(20.dp))
        return
    }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ 갤러리") }
            Text(design.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = { repo.toggleFavorite(design); reload++ }) {
                Text(if (design.isFavorite) "♥" else "♡", color = Rose, fontSize = 22.sp)
            }
        }
        Text(
            (design.presetKey?.let { DesignPresets.byKey[it]?.category } ?: "내 디자인") +
                " · 숫자 ${FontCatalog.label(context, design.spec.numberFont)}",
            fontSize = 12.sp,
        )
        Gap(12)
        ChoiceRow("미리보기 배경", PreviewWallpaper.entries.map { it to it.label }, wallpaper) { wallpaper = it }
        Gap(8)
        SectionTitle("기본 위젯 (4×2)")
        DesignPreview(design.spec, primary, Modifier.fillMaxWidth(), wallpaper = wallpaper)
        SectionTitle("미니 위젯 (2×1 · 잠금화면용)")
        DesignPreview(
            design.spec, primary, Modifier.fillMaxWidth(0.6f),
            widgetW = PreviewSize.MINI_W, widgetH = PreviewSize.MINI_H, wallpaper = wallpaper,
        )
        Text("※ 실제 크기는 기기·런처·LockStar 칸 크기에 따라 달라지며, 위젯은 그 크기에 맞춰 다시 그려집니다.", fontSize = 11.sp)

        Gap(16)
        Button(onClick = { applying = true }, modifier = Modifier.fillMaxWidth()) { Text("위젯에 적용") }
        OutlinedButton(onClick = {
            if (design.isPreset) {
                val newId = repo.duplicate(design, "${design.name} 커스텀")
                onEdit(newId)
            } else onEdit(design.id)
        }, modifier = Modifier.fillMaxWidth()) { Text(if (design.isPreset) "복제해서 편집" else "편집") }
        OutlinedButton(onClick = {
            repo.duplicate(design)
            Toast.makeText(context, "'내 디자인'에 복제했습니다", Toast.LENGTH_SHORT).show()
        }, modifier = Modifier.fillMaxWidth()) { Text("복제") }
        if (!design.isPreset) {
            TextButton(onClick = { deleting = true }, modifier = Modifier.fillMaxWidth()) { Text("삭제") }
        }
    }

    if (applying) ApplyDialog(design.id, onDismiss = { applying = false })
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("디자인 삭제") },
            text = { Text("이 디자인을 쓰던 위젯은 기본 디자인으로 바뀝니다.") },
            confirmButton = { TextButton(onClick = { repo.delete(design.id); deleting = false; onBack() }) { Text("삭제") } },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text("취소") } },
        )
    }
}

/** 디자인을 어느 위젯에 적용할지 선택 */
@Composable
private fun ApplyDialog(designId: Long, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val dao = remember { AnniversaryDao(context) }
    val repo = remember { DesignRepository(context) }
    val ids = remember { WidgetUpdater.allIds(context) }
    var target by remember { mutableStateOf<Int?>(ids.firstOrNull()?.first) }
    var all by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("위젯에 적용") },
        text = {
            Column {
                if (ids.isEmpty()) {
                    Text("배치된 위젯이 없습니다. 먼저 위젯을 추가하세요.", fontSize = 13.sp)
                    OutlinedButton(onClick = { pinWidget(context, false) }, Modifier.fillMaxWidth()) { Text("홈 화면에 기본 위젯 추가") }
                    OutlinedButton(onClick = { pinWidget(context, true) }, Modifier.fillMaxWidth()) { Text("홈 화면에 미니 위젯 추가") }
                } else {
                    RadioRow(true, all, "모든 위젯 (${ids.size}개)") { all = true }
                    ids.forEach { (id, compact) ->
                        val inst = dao.instance(id)
                        val label = "#$id ${if (compact) "미니" else "기본"} · ${LoveTimerWidget.hostName(inst?.hostCategory ?: -1)}" +
                            (inst?.label?.let { " · $it" } ?: "")
                        RadioRow(id, !all && target == id, label) { target = it; all = false }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = ids.isNotEmpty(), onClick = {
                val targets = if (all) ids.map { it.first } else listOfNotNull(target)
                targets.forEach { repo.applyToWidget(designId, it) }
                Toast.makeText(context, "${targets.size}개 위젯에 적용했습니다", Toast.LENGTH_SHORT).show()
                onDismiss()
            }) { Text("적용") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}
