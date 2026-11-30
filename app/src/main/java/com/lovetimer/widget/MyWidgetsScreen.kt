package com.lovetimer.widget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.lovetimer.anniversary.AnniversaryManager
import com.lovetimer.data.AnniversaryDao
import com.lovetimer.data.WidgetInstanceEntity
import com.lovetimer.ui.AnniversaryEditorDialog

/** 홈 화면·LockStar 등 어디에 놓였든 이 앱의 모든 위젯 인스턴스를 보여주고 개별 설정을 바꾼다. */
@Composable
fun MyWidgetsScreen() {
    val context = LocalContext.current
    val dao = remember { AnniversaryDao(context) }
    val manager = remember { AnniversaryManager(context) }
    var reload by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { reload++; onPauseOrDispose { } }

    val live = remember(reload) { WidgetUpdater.allIds(context) }
    val anniversaries = remember(reload) { dao.anniversaries() }
    val designs = remember(reload) { com.lovetimer.design.DesignRepository(context).all() }
    var editing by remember { mutableStateOf<WidgetInstanceEntity?>(null) }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text("내 위젯", style = MaterialTheme.typography.headlineSmall)
        Text("위젯마다 기념일과 디자인을 따로 지정할 수 있습니다.", fontSize = 12.sp)
        if (live.isEmpty()) {
            Text("\n아직 배치된 위젯이 없습니다. 홈 화면 또는 LockStar에서 LOVE TIMER 위젯을 추가하세요.")
        }
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            live.forEach { (id, compact) ->
                val inst = dao.instance(id) ?: WidgetInstanceEntity(id, null, null, if (compact) "LoveTimerCompactProvider" else "LoveTimerWidgetProvider")
                val a = inst.anniversaryId?.let { aid -> anniversaries.firstOrNull { it.id == aid } }
                val d = inst.designId?.let { did -> designs.firstOrNull { it.id == did } }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("#$id  ${if (compact) "미니" else "기본"}  ${inst.label?.let { "· $it" } ?: ""}", fontSize = 16.sp)
                        Text("호스트 카테고리: ${LoveTimerWidget.hostName(inst.hostCategory)}", fontSize = 12.sp)
                        Text("기념일: ${a?.title ?: "대표 기념일"}  ·  디자인: ${d?.name ?: "기본"}", fontSize = 12.sp)
                        Row {
                            TextButton(onClick = { editing = inst }) { Text("설정 변경") }
                            TextButton(onClick = { WidgetUpdater.update(context, id) }) { Text("새로고침") }
                        }
                    }
                }
            }
        }
    }

    editing?.let { inst ->
        var annivId by remember(inst) { mutableStateOf(inst.anniversaryId) }
        var designId by remember(inst) { mutableStateOf(inst.designId) }
        var label by remember(inst) { mutableStateOf(inst.label.orEmpty()) }
        var addAnniv by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("위젯 #${inst.appWidgetId}") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(label, { label = it }, label = { Text("메모 (예: 잠금화면, 홈 1페이지)") }, singleLine = true)
                    WidgetSettingsForm(anniversaries, designs, annivId, designId,
                        onAnniversary = { annivId = it }, onDesign = { designId = it },
                        onAddAnniversary = { addAnniv = true })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    dao.upsertInstance(inst.copy(anniversaryId = annivId, designId = designId, label = label.ifBlank { null }))
                    WidgetUpdater.update(context, inst.appWidgetId)
                    editing = null; reload++
                }) { Text("적용") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("취소") } },
        )
        if (addAnniv) {
            AnniversaryEditorDialog(null, onDismiss = { addAnniv = false }) {
                annivId = manager.save(it); addAnniv = false; reload++
            }
        }
    }
}
