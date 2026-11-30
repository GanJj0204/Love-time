package com.lovetimer.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lovetimer.anniversary.AnniversaryManager
import com.lovetimer.data.AnniversaryDao
import com.lovetimer.data.WidgetInstanceEntity
import com.lovetimer.ui.AnniversaryEditorDialog
import com.lovetimer.design.DesignPreview
import com.lovetimer.design.DesignRepository
import com.lovetimer.design.PreviewSize
import com.lovetimer.ui.Gap
import com.lovetimer.ui.LoveTimerTheme

/**
 * 위젯 추가 시 호스트가 띄우는 설정 화면.
 * configuration_optional이므로 호스트가 이 화면을 건너뛰어도 위젯은 대표 기념일로 표시된다.
 * 결과는 이 appWidgetId에만 저장된다(인스턴스별 독립 설정).
 */
class WidgetConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(Activity.RESULT_CANCELED, resultIntent())
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }

        val dao = AnniversaryDao(this)
        DesignRepository.seed(this)
        val repo = DesignRepository(this)
        val manager = AnniversaryManager(this)
        val providerName = AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId)
            ?.provider?.className?.substringAfterLast('.') ?: "unknown"
        WidgetEventLog.add(this, "config 화면 열림 id=$appWidgetId ($providerName)")

        enableEdgeToEdge()
        setContent {
            LoveTimerTheme {
                var reload by remember { mutableIntStateOf(0) }
                val anniversaries = remember(reload) { manager.all() }
                val designs = remember(reload) { dao.designs() }
                val existing = remember { dao.instance(appWidgetId) }
                var annivId by remember { mutableStateOf(existing?.anniversaryId) }
                var designId by remember {
                    mutableStateOf(existing?.designId ?: repo.default().id)
                }
                var showEditor by remember { mutableStateOf(false) }

                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp)
                    ) {
                        Text("위젯 설정 (#$appWidgetId)", style = MaterialTheme.typography.headlineSmall)
                        Gap(12)
                        val previewAnniv = annivId?.let { id -> anniversaries.firstOrNull { it.id == id } }
                            ?: anniversaries.firstOrNull()
                        val previewDesign = designs.firstOrNull { it.id == designId } ?: repo.default()
                        val mini = providerName.contains("Compact")
                        DesignPreview(
                            previewDesign.spec, previewAnniv,
                            Modifier.fillMaxWidth(if (mini) 0.6f else 1f),
                            widgetW = if (mini) PreviewSize.MINI_W else PreviewSize.FULL_W,
                            widgetH = if (mini) PreviewSize.MINI_H else PreviewSize.FULL_H,
                        )
                        WidgetSettingsForm(
                            anniversaries, designs, annivId, designId,
                            onAnniversary = { annivId = it },
                            onDesign = { designId = it },
                            onAddAnniversary = { showEditor = true },
                        )
                        Gap(16)
                        Button(onClick = {
                            val base = existing ?: WidgetInstanceEntity(
                                appWidgetId = appWidgetId, anniversaryId = null, designId = null,
                                provider = providerName,
                            )
                            dao.upsertInstance(base.copy(anniversaryId = annivId, designId = designId))
                            WidgetEventLog.add(this@WidgetConfigActivity, "config 저장 id=$appWidgetId")
                            WidgetUpdater.update(this@WidgetConfigActivity, appWidgetId)
                            setResult(Activity.RESULT_OK, resultIntent())
                            finish()
                        }, modifier = Modifier.fillMaxWidth()) { Text("위젯에 적용") }
                    }
                }

                if (showEditor) {
                    AnniversaryEditorDialog(null, onDismiss = { showEditor = false }) { a ->
                        annivId = manager.save(a)
                        showEditor = false
                        reload++
                    }
                }
            }
        }
    }

    private fun resultIntent() = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
}
