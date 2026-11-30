package com.lovetimer.settings

import android.app.AlarmManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager

/** 삼성 기기·Good Lock 환경 진단 */
object DeviceInfo {

    const val PKG_GOOD_LOCK = "com.samsung.android.goodlock"
    const val PKG_LOCKSTAR = "com.samsung.systemui.lockstar"

    val isSamsung: Boolean get() = Build.MANUFACTURER.equals("samsung", ignoreCase = true)

    /**
     * One UI 버전 추정. 삼성 펌웨어의 Build.VERSION.SEM_PLATFORM_INT 값을 읽는다.
     * 공식 공개 API가 아니므로 표시용으로만 쓰고, 원시 값을 함께 보여준다.
     */
    fun oneUi(): String {
        val raw = runCatching { Build.VERSION::class.java.getField("SEM_PLATFORM_INT").getInt(null) }.getOrNull()
            ?: return "확인 불가 (삼성 기기가 아니거나 필드 없음)"
        val major = (raw - 90000) / 10000
        val minor = (raw % 10000) / 100
        return "약 One UI $major.$minor (SEM_PLATFORM_INT=$raw)"
    }

    fun versionOf(context: Context, pkg: String): String? = runCatching {
        val info = if (Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION") context.packageManager.getPackageInfo(pkg, 0)
        }
        info.versionName ?: "설치됨"
    }.getOrNull()

    fun canExactAlarm(context: Context): Boolean =
        Build.VERSION.SDK_INT < 31 || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun ignoringBatteryOpt(context: Context): Boolean =
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

    fun summary(context: Context): List<Pair<String, String>> = listOf(
        "기기" to "${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})",
        "Android" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        "One UI" to oneUi(),
        "빌드" to Build.DISPLAY,
        "Good Lock" to (versionOf(context, PKG_GOOD_LOCK) ?: "미설치"),
        "LockStar" to (versionOf(context, PKG_LOCKSTAR) ?: "미설치 (또는 패키지명 상이)"),
        "정확한 알람" to if (canExactAlarm(context)) "허용" else "거부 → 자정 갱신이 수 분 늦을 수 있음",
        "배터리 최적화" to if (ignoringBatteryOpt(context)) "제외됨" else "적용 중",
    )
}
