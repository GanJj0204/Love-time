package com.lovetimer.lockscreen

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.lovetimer.data.AnniversaryDao
import com.lovetimer.design.DesignPreview
import com.lovetimer.design.DesignRepository
import com.lovetimer.design.PreviewSize
import com.lovetimer.ui.LoveTimerTheme
import com.lovetimer.ui.rememberNow
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * 잠금화면 위에 표시되는 LOVE TIMER 화면.
 * 시스템 잠금화면을 대체하지 않는다 — 위로 밀면 시스템 잠금 해제(지문·PIN)가 그대로 동작한다.
 */
class LockOverlayActivity : ComponentActivity() {

    private val closeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) { finish() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        ContextCompat.registerReceiver(
            this, closeReceiver, IntentFilter(ACTION_CLOSE), ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        val cfg = LockOverlay.load(this)
        val dao = AnniversaryDao(this)
        val anniversary = cfg.anniversaryId?.let { dao.anniversary(it) } ?: dao.primaryAnniversary()
        val design = cfg.designId?.let { dao.design(it) } ?: DesignRepository(this).default()

        setContent {
            LoveTimerTheme {
                val now by rememberNow()
                val local = now.atZone(java.time.ZoneId.systemDefault())
                val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
                val dragged = remember { floatArrayOf(0f) }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0x66000000), Color(0x22000000), Color(0x99000000))))
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { dragged[0] = 0f },
                                onDragEnd = { if (dragged[0] < -120f) unlock() },
                                onVerticalDrag = { _, dy -> dragged[0] += dy },
                            )
                        }
                        .safeDrawingPadding(),
                ) {
                    Column(
                        Modifier.fillMaxSize().padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Spacer(Modifier.height(36.dp))
                            if (cfg.showClock) {
                                Text(local.format(timeFmt), color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.Thin)
                                Text(
                                    "${local.monthValue}월 ${local.dayOfMonth}일 " +
                                        local.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.KOREAN),
                                    color = Color(0xDDFFFFFF), fontSize = 16.sp,
                                )
                            }
                        }
                        DesignPreview(
                            design.spec, anniversary,
                            Modifier.fillMaxWidth(),
                            widgetW = PreviewSize.FULL_W, widgetH = PreviewSize.FULL_H,
                            wallpaper = null,
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "︿\n위로 밀어서 열기",
                                color = Color(0xCCFFFFFF), fontSize = 13.sp,
                                modifier = Modifier.clickable { unlock() }.padding(16.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }

    /** 시스템 잠금 해제 화면으로 넘긴다. 잠겨 있지 않으면(미리보기 등) 그냥 닫는다. */
    private fun unlock() {
        val km = getSystemService(KEYGUARD_SERVICE) as KeyguardManager
        if (Build.VERSION.SDK_INT >= 26 && km.isKeyguardLocked) {
            km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() { finish() }
            })
        } else {
            finish()
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(closeReceiver) }
        super.onDestroy()
    }

    companion object {
        const val ACTION_CLOSE = "com.lovetimer.action.CLOSE_LOCK_OVERLAY"
        const val EXTRA_PREVIEW = "preview"
    }
}
