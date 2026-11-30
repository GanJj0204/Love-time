package com.lovetimer.anniversary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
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
import com.lovetimer.data.AnniversaryEntity
import com.lovetimer.ui.AnniversaryEditorDialog
import com.lovetimer.ui.Rose
import java.time.LocalDate

@Composable
fun AnniversaryScreen() {
    val context = LocalContext.current
    val manager = remember { AnniversaryManager(context) }
    var reload by remember { mutableIntStateOf(0) }
    val list = remember(reload) { manager.all() }
    var editing by remember { mutableStateOf<AnniversaryEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<AnniversaryEntity?>(null) }

    Column(Modifier.padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("기념일 관리", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            Button(onClick = { creating = true }) { Text("+ 추가") }
        }
        Text("기념일을 바꾸면 홈 화면·잠금화면 위젯이 모두 즉시 갱신됩니다.", fontSize = 12.sp)
        LazyColumn(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(list, key = { it.id }) { a ->
                val count = TimeCalculator.dayCount(a.date, LocalDate.now(a.zone), a.startDayIsOne)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${a.emoji} ${a.title}", fontSize = 17.sp, modifier = Modifier.weight(1f))
                            if (a.isPrimary) Text("대표", color = Rose, fontSize = 12.sp)
                        }
                        Text(TimeCalculator.dayLabel(count, a.startDayIsOne), fontSize = 28.sp)
                        Text(
                            "${a.date}" + (a.time?.let { " %02d:%02d".format(it.hour, it.minute) } ?: "") +
                                " · ${if (a.startDayIsOne) "시작일=1일" else "시작일=0일"} · ${a.zoneId}",
                            fontSize = 12.sp,
                        )
                        Row {
                            TextButton(onClick = { editing = a }) { Text("수정") }
                            if (!a.isPrimary) TextButton(onClick = { manager.setPrimary(a.id); reload++ }) { Text("대표로") }
                            TextButton(onClick = { deleting = a }) { Text("삭제") }
                        }
                    }
                }
            }
        }
    }

    if (creating || editing != null) {
        AnniversaryEditorDialog(
            initial = editing,
            onDismiss = { creating = false; editing = null },
        ) { manager.save(it); creating = false; editing = null; reload++ }
    }
    deleting?.let { a ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("삭제할까요?") },
            text = { Text("'${a.title}'을(를) 쓰던 위젯은 대표 기념일로 바뀝니다.") },
            confirmButton = { TextButton(onClick = { manager.delete(a.id); deleting = null; reload++ }) { Text("삭제") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("취소") } },
        )
    }
}
