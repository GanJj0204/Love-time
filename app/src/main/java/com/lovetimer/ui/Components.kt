package com.lovetimer.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovetimer.data.AnniversaryEntity
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

val Rose = Color(0xFFF4A7B9)

@Composable
fun LoveTimerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Rose,
            onPrimary = Color(0xFF3A1020),
            background = Color(0xFF0E0E14),
            surface = Color(0xFF17171F),
            surfaceVariant = Color(0xFF22222C),
        ),
        content = content,
    )
}

/** 1초마다 갱신되는 현재 시각 (초 경계에 맞춤) */
@Composable
fun rememberNow(): State<Instant> {
    val state = remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            state.value = Instant.now()
            delay(1000L - System.currentTimeMillis() % 1000L)
        }
    }
    return state
}

private val dateFmt = DateTimeFormatter.ofPattern("yyyy.MM.dd")

/** 기념일 추가·수정 대화상자 */
@Composable
fun AnniversaryEditorDialog(
    initial: AnniversaryEntity?,
    onDismiss: () -> Unit,
    onSave: (AnniversaryEntity) -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initial?.title ?: "우리") }
    var emoji by remember { mutableStateOf(initial?.emoji ?: "♥") }
    var date by remember { mutableStateOf(initial?.date ?: LocalDate.now()) }
    var time by remember { mutableStateOf(initial?.time) }
    var startDayIsOne by remember { mutableStateOf(initial?.startDayIsOne ?: true) }
    var primary by remember { mutableStateOf(initial?.isPrimary ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "기념일 추가" else "기념일 수정") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("이름") }, singleLine = true)
                OutlinedTextField(emoji, { emoji = it.take(4) }, label = { Text("아이콘(이모지)") }, singleLine = true)
                OutlinedButton(onClick = {
                    DatePickerDialog(context, { _, y, m, d -> date = LocalDate.of(y, m + 1, d) },
                        date.year, date.monthValue - 1, date.dayOfMonth).show()
                }, modifier = Modifier.fillMaxWidth()) { Text("날짜: ${date.format(dateFmt)}") }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = {
                        val t = time ?: LocalTime.of(0, 0)
                        TimePickerDialog(context, { _, h, min -> time = LocalTime.of(h, min) },
                            t.hour, t.minute, true).show()
                    }, modifier = Modifier.weight(1f)) {
                        Text(time?.let { "시각: %02d:%02d".format(it.hour, it.minute) } ?: "시각: 지정 안 함")
                    }
                    if (time != null) TextButton(onClick = { time = null }) { Text("지우기") }
                }
                LabeledSwitch("시작일을 1일로 계산 (한국식)", startDayIsOne) { startDayIsOne = it }
                LabeledSwitch("대표 기념일", primary) { primary = it }
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank(), onClick = {
                val base = initial ?: AnniversaryEntity(title = title, epochDay = 0)
                onSave(
                    base.copy(
                        title = title.trim(), emoji = emoji.trim().ifEmpty { "♥" },
                        epochDay = date.toEpochDay(),
                        minuteOfDay = time?.let { it.hour * 60 + it.minute },
                        startDayIsOne = startDayIsOne, isPrimary = primary,
                    )
                )
            }) { Text("저장") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

@Composable
fun LabeledSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), fontSize = 14.sp)
        Switch(checked, onChange)
    }
}

@Composable
fun <T> RadioRow(item: T, selected: Boolean, label: String, onSelect: (T) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onSelect(item) }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected, onClick = { onSelect(item) })
        Text(label, fontSize = 14.sp)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text, style = MaterialTheme.typography.titleSmall, color = Rose,
        modifier = Modifier.padding(top = 16.dp, bottom = 6.dp),
    )
}

@Composable
fun Gap(h: Int = 8) = Spacer(Modifier.height(h.dp))
