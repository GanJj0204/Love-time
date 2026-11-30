package com.lovetimer.lockscreen

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.lovetimer.MainActivity
import com.lovetimer.R
import com.lovetimer.widget.WidgetEventLog

/**
 * 화면 꺼짐을 감지해 잠금화면용 화면을 미리 띄워 두는 상시 서비스.
 * 화면이 꺼질 때 한 번 반응할 뿐 주기적으로 깨어나지 않으므로 배터리 소모가 거의 없다.
 */
class LockOverlayService : Service() {

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> showOverlay()
                Intent.ACTION_USER_PRESENT -> sendBroadcast(
                    Intent(LockOverlayActivity.ACTION_CLOSE).setPackage(packageName)
                )
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        startInForeground()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        // 시스템 브로드캐스트는 동적 등록만 받을 수 있다(SCREEN_OFF는 매니페스트 등록 불가)
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        running = true
        WidgetEventLog.add(this, "잠금화면 위젯 모드 시작")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!LockOverlay.load(this).enabled) { stopSelf(); return START_NOT_STICKY }
        return START_STICKY
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(receiver) }
        running = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun showOverlay() {
        // 통화 중에는 띄우지 않는다(근접 센서로 화면이 꺼질 때 통화 화면을 가리지 않도록)
        val audio = getSystemService(AUDIO_SERVICE) as AudioManager
        if (audio.mode == AudioManager.MODE_IN_CALL || audio.mode == AudioManager.MODE_IN_COMMUNICATION) return
        if (!LockOverlay.canDrawOverlays(this)) {
            WidgetEventLog.add(this, "잠금화면 위젯 모드: '다른 앱 위에 표시' 권한 없음")
            return
        }
        runCatching {
            startActivity(
                Intent(this, LockOverlayActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            )
        }.onFailure { WidgetEventLog.add(this, "잠금화면 화면 표시 실패: ${it.javaClass.simpleName} ${it.message}") }
    }

    private fun startInForeground() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "잠금화면 위젯 모드", NotificationManager.IMPORTANCE_MIN).apply {
                    description = "잠금화면에 LOVE TIMER를 표시하기 위해 실행 중임을 알립니다"
                    setShowBadge(false)
                }
            )
        }
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_heart)
            .setContentTitle("잠금화면 위젯 모드 사용 중")
            .setContentText("화면을 켜면 잠금화면에 LOVE TIMER가 표시됩니다")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setContentIntent(open)
            .build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, n, type)
    }

    companion object {
        private const val CHANNEL = "lock_overlay"
        private const val NOTIFICATION_ID = 77
        @Volatile var running: Boolean = false
            private set
    }
}
