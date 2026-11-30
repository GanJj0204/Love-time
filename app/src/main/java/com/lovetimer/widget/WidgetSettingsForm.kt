package com.lovetimer.widget

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import com.lovetimer.data.AnniversaryEntity
import com.lovetimer.data.WidgetDesignEntity
import com.lovetimer.ui.RadioRow
import com.lovetimer.ui.SectionTitle

/** 위젯 1개의 기념일·디자인 선택 폼. 위젯 설정 화면과 "내 위젯" 화면에서 공용. */
@Composable
fun WidgetSettingsForm(
    anniversaries: List<AnniversaryEntity>,
    designs: List<WidgetDesignEntity>,
    anniversaryId: Long?,
    designId: Long?,
    onAnniversary: (Long?) -> Unit,
    onDesign: (Long) -> Unit,
    onAddAnniversary: () -> Unit,
) {
    Column {
        SectionTitle("기념일")
        RadioRow<Long?>(null, anniversaryId == null, "대표 기념일 따라가기", onAnniversary)
        anniversaries.forEach { a ->
            RadioRow<Long?>(a.id, anniversaryId == a.id, "${a.emoji} ${a.title} (${a.date})", onAnniversary)
        }
        TextButton(onClick = onAddAnniversary) { Text("+ 새 기념일 추가") }

        SectionTitle("디자인")
        designs.forEach { d ->
            val engine = if (d.spec.secondsEngine == com.lovetimer.design.Engine.CHRONOMETER) "Chronometer" else "TextClock"
            val kind = if (d.isPreset) "테마" else "내 디자인"
            RadioRow(d.id, designId == d.id, "${if (d.isFavorite) "♥ " else ""}${d.name}  ·  $kind · 초: $engine", onDesign)
        }
        Text("※ 테마 둘러보기·편집은 앱의 '갤러리' 탭에서 할 수 있습니다.", fontSize = 11.sp)
    }
}
