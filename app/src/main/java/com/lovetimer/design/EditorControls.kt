package com.lovetimer.design

import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovetimer.ui.Rose

/** 슬라이더 한 줄: 라벨 + 현재 값 */
@Composable
fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    steps: Int = 0,
    format: (Float) -> String = { "%.0f".format(it) },
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row {
            Text(label, Modifier.weight(1f), fontSize = 13.sp)
            Text(format(value), fontSize = 13.sp, color = Rose)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range, steps = steps)
    }
}

/** 여러 선택지 중 하나 (가로 스크롤) */
@Composable
fun <T> ChoiceRow(label: String?, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Column(Modifier.padding(vertical = 4.dp)) {
        if (label != null) Text(label, fontSize = 13.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
            items(options) { (value, text) ->
                Chip(text, value == selected) { onSelect(value) }
            }
        }
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) Rose else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) Color(0xFF3A1020) else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(text, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 13.sp)
    }
}

private val palette: List<Long> = listOf(
    0xFFFFFFFF, 0xFFF5F5F0, 0xFFE0E0E0, 0xFF9E9E9E, 0xFF424242, 0xFF111111, 0xFF000000,
    0xFFFFEBEE, 0xFFF8BBD0, 0xFFF48FB1, 0xFFFF6F91, 0xFFE91E63, 0xFFC2185B, 0xFF7A2E3E,
    0xFFFFE0D0, 0xFFFFAB91, 0xFFFF8A65, 0xFFFF5722, 0xFFFFC107, 0xFFFFEB3B, 0xFFFFF4E6,
    0xFFE8F5E9, 0xFFA5D6A7, 0xFF4DB6AC, 0xFF00897B, 0xFF1B3B2F, 0xFFE0F7FA, 0xFF4FC3F7,
    0xFF1E88E5, 0xFF1A237E, 0xFF0B1026, 0xFFEDE7F6, 0xFFB39DDB, 0xFF7E57C2, 0xFF4A148C,
    0xFFD7C4A3, 0xFFC8A27A, 0xFF795548, 0xFF4E342E,
)

/**
 * 색상 선택: 팔레트 + HEX 입력 + (선택) 투명도.
 * 탭하면 펼쳐진다.
 */
@Composable
fun ColorField(label: String, color: Int, onChange: (Int) -> Unit, withAlpha: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, Modifier.weight(1f), fontSize = 13.sp)
            Text(hex(color), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            Box(
                Modifier.padding(start = 8.dp).size(26.dp).clip(CircleShape)
                    .background(Color(color)).border(1.dp, Color(0x55FFFFFF), CircleShape)
            )
        }
        if (open) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(palette) { c ->
                    val argb = (c.toInt() and 0x00FFFFFF) or (color and 0xFF000000.toInt())
                    Box(
                        Modifier.size(30.dp).clip(CircleShape).background(Color(c.toInt()))
                            .border(if ((argb and 0xFFFFFF) == (color and 0xFFFFFF)) 2.dp else 1.dp,
                                if ((argb and 0xFFFFFF) == (color and 0xFFFFFF)) Rose else Color(0x44FFFFFF), CircleShape)
                            .clickable { onChange(if (withAlpha) argb else c.toInt()) }
                    )
                }
            }
            var text by remember(color) { mutableStateOf(hex(color).removePrefix("#")) }
            OutlinedTextField(
                value = text,
                onValueChange = { v ->
                    text = v.uppercase().filter { it in "0123456789ABCDEF" }.take(8)
                    parseHex(text, color)?.let(onChange)
                },
                label = { Text("HEX (RRGGBB 또는 AARRGGBB)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
            if (withAlpha) {
                SliderRow("불투명도", ((color ushr 24) and 0xFF).toFloat(), 0f..255f, { a ->
                    onChange((a.toInt() shl 24) or (color and 0x00FFFFFF))
                }, format = { "${(it / 2.55f).toInt()}%" })
            }
        }
    }
}

fun hex(c: Int) = "#%08X".format(c)

private fun parseHex(t: String, current: Int): Int? = when (t.length) {
    6 -> (current and 0xFF000000.toInt()).let { a -> if (a == 0) 0xFF000000.toInt() else a } or
        (t.toLong(16).toInt() and 0xFFFFFF)
    8 -> t.toLong(16).toInt()
    else -> null
}

/** 글꼴 선택: 각 글꼴로 예시 문구를 그려 보여주고, 내 글꼴(.ttf/.otf) 가져오기를 지원 */
@Composable
fun FontField(label: String, key: String, sample: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            val newKey = FontCatalog.import(context, uri, name)
            if (newKey == null) Toast.makeText(context, "글꼴 파일을 읽을 수 없습니다", Toast.LENGTH_SHORT).show()
            else { onChange(newKey); reload++ }
        }
    }
    Row(
        Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), fontSize = 13.sp)
        Text(
            FontCatalog.label(context, key), fontSize = 15.sp,
            fontFamily = FontFamily(androidx.compose.ui.text.font.Typeface(FontCatalog.typeface(context, key))),
        )
    }
    if (open) {
        val options = remember(reload) { FontCatalog.options(context) }
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(label) },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(options) { opt ->
                        Column(
                            Modifier.fillMaxWidth()
                                .clickable { onChange(opt.key); open = false }
                                .background(if (opt.key == key) Rose.copy(alpha = 0.18f) else Color.Transparent)
                                .padding(10.dp)
                        ) {
                            Text(opt.label, fontSize = 11.sp)
                            Text(
                                sample, fontSize = 22.sp, maxLines = 1,
                                fontFamily = FontFamily(androidx.compose.ui.text.font.Typeface(FontCatalog.typeface(context, opt.key))),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { importer.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/octet-stream", "*/*")) }) {
                    Text("내 글꼴 가져오기")
                }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("닫기") } },
        )
    }
}
