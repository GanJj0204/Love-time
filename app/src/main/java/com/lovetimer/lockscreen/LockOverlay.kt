package com.lovetimer.lockscreen

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * 잠금화면 위젯 모드 — 잠금화면 위젯을 허용하지 않는 기기에서도 LOVE TIMER를 잠금화면에 띄운다.
 *
 * 원리 (잠금화면 앱들이 쓰는 표준 방식)
 *  1. 가벼운 상시 서비스가 화면이 꺼지는 순간을 감지한다.
 *  2. 그때 LockOverlayActivity를 "잠금화면 위에 표시" 속성으로 미리 띄워 둔다.
 *  3. 화면을 켜면 시스템 잠금화면 위에 LOVE TIMER 화면(실시간 초 단위)이 보인다.
 *  4. 위로 밀면 시스템 잠금 해제(지문·PIN 등)로 넘어간다. 보안은 시스템 잠금화면이 그대로 담당한다.
 *
 * 필요한 권한: "다른 앱 위에 표시"(백그라운드에서 화면을 띄우기 위해), 알림(상시 서비스 표시용, Android 13+)
 */
object LockOverlay {

    private const val PREFS = "lock_overlay"

    data class Config(
        val enabled: Boolean = false,
        val designId: Long? = null,
        val anniversaryId: Long? = null,
        val showClock: Boolean = true,
    )

    fun load(context: Context): Config {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return Config(
            enabled = p.getBoolean("enabled", false),
            designId = p.getLong("designId", -1L).takeIf { it > 0 },
            anniversaryId = p.getLong("anniversaryId", -1L).takeIf { it > 0 },
            showClock = p.getBoolean("showClock", true),
        )
    }

    fun save(context: Context, c: Config) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("enabled", c.enabled)
            .putLong("designId", c.designId ?: -1L)
            .putLong("anniversaryId", c.anniversaryId ?: -1L)
            .putBoolean("showClock", c.showClock)
            .apply()
    }

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun overlaySettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun needsNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED

    /** 설정이 켜져 있고 권한이 있으면 서비스를 시작, 아니면 중지 */
    fun sync(context: Context) {
        val c = load(context)
        val intent = Intent(context, LockOverlayService::class.java)
        if (c.enabled && canDrawOverlays(context)) {
            runCatching { ContextCompat.startForegroundService(context, intent) }
                .onFailure { com.lovetimer.widget.WidgetEventLog.add(context, "잠금화면 모드 서비스 시작 실패: ${it.message}") }
        } else {
            context.stopService(intent)
        }
    }

    /** 미리보기: 지금 바로 잠금화면 화면을 띄운다 */
    fun showNow(context: Context) {
        context.startActivity(
            Intent(context, LockOverlayActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(LockOverlayActivity.EXTRA_PREVIEW, true)
        )
    }
}
