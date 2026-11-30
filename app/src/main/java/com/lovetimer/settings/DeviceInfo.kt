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

    private val maker: String get() = Build.MANUFACTURER.lowercase()

    val isXiaomiFamily: Boolean get() = maker in setOf("xiaomi", "redmi", "poco")

    fun isTablet(context: Context): Boolean = context.resources.configuration.smallestScreenWidthDp >= 600

    enum class LockRoute { LOCKSTAR, ANDROID_HUB, OVERLAY }

    /** 이 기기에서 LOVE TIMER를 잠금화면에 띄우는 가장 좋은 방법 */
    fun bestLockRoute(context: Context): LockRoute = when {
        isSamsung -> LockRoute.LOCKSTAR
        // 순정 Android 16 QPR2+ (픽셀 등) 및 Android 15+ 태블릿은 잠금화면 '허브'에 서드파티 위젯 추가 가능
        Build.VERSION.SDK_INT >= 37 || (Build.VERSION.SDK_INT >= 36 && maker == "google") -> LockRoute.ANDROID_HUB
        isTablet(context) && Build.VERSION.SDK_INT >= 35 && maker == "google" -> LockRoute.ANDROID_HUB
        else -> LockRoute.OVERLAY
    }

    /** 제조사·버전에 맞춘 잠금화면 안내 */
    fun lockScreenGuide(context: Context): List<String> = when (bestLockRoute(context)) {
        LockRoute.LOCKSTAR -> listOf(
            "삼성: Galaxy Store에서 Good Lock 설치 → LockStar 설치",
            "Good Lock → LockStar → 잠금화면 편집 → 위젯 → 'LOVE TIMER' 추가",
            "목록에 없거나 비어 보이면: 설정 → 호환 모드를 켜고 다시 시도",
            "그래도 안 되면 설정 → '잠금화면 위젯 모드'를 사용 (모든 기기 지원)",
        )
        LockRoute.ANDROID_HUB -> listOf(
            "설정 → 디스플레이(또는 잠금 화면) → '잠금 화면의 위젯' 켜기",
            "잠금화면에서 오른쪽→왼쪽으로 밀어 위젯 허브 열기 → 길게 눌러 편집 → 'LOVE TIMER' 추가",
            "제조사 버전에 따라 메뉴 이름·위치가 다를 수 있음",
            "허브가 없으면 설정 → '잠금화면 위젯 모드'를 사용 (모든 기기 지원)",
        )
        LockRoute.OVERLAY -> listOf(
            "이 기기(${Build.MANUFACTURER}, Android ${Build.VERSION.RELEASE})는 시스템이 잠금화면 위젯을 허용하지 않습니다",
            "설정 → '잠금화면 위젯 모드'를 켜면 화면을 켤 때 잠금화면에 LOVE TIMER가 표시됩니다 (초 단위 포함)",
            "배경으로만 두고 싶으면 '잠금화면 배경 모드'도 있습니다 (초 단위 제외)",
            "홈 화면 위젯은 모든 기기에서 사용 가능합니다",
        )
    }

    /** 제조사별 백그라운드 제한 해제 안내 (자정 갱신이 늦거나 멈출 때) */
    fun batteryGuide(): String = when {
        isSamsung -> "설정 → 배터리 → 백그라운드 사용 한도 → '절전 예외 앱'에 LOVE TIMER 추가"
        maker == "xiaomi" || maker == "redmi" || maker == "poco" ->
            "설정 → 앱 → 앱 관리 → LOVE TIMER → 자동 시작 켜기, 배터리 절약 → '제한 없음'"
        maker == "huawei" || maker == "honor" ->
            "설정 → 배터리 → 앱 실행 → LOVE TIMER → '수동 관리'에서 자동 실행·백그라운드 실행 켜기"
        maker == "oppo" || maker == "realme" || maker == "oneplus" ->
            "설정 → 배터리 → 앱 배터리 관리 → LOVE TIMER → 백그라운드 활동 허용"
        maker == "vivo" || maker == "iqoo" ->
            "설정 → 배터리 → 백그라운드 전력 소비 관리 → LOVE TIMER 허용"
        maker == "google" -> "설정 → 앱 → LOVE TIMER → 배터리 → '제한 없음'"
        else -> "설정 → 앱 → LOVE TIMER → 배터리에서 제한을 해제하세요 (메뉴 이름은 제조사마다 다름)"
    }

    fun summary(context: Context): List<Pair<String, String>> = listOf(
        "기기" to "${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})",
        "Android" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        "One UI" to if (isSamsung) oneUi() else "해당 없음",
        "화면" to "${context.resources.configuration.smallestScreenWidthDp}dp${if (isTablet(context)) " (태블릿)" else ""}",
        "잠금화면 방식" to when (bestLockRoute(context)) {
            LockRoute.LOCKSTAR -> "Good Lock LockStar"
            LockRoute.ANDROID_HUB -> "Android 잠금화면 위젯 허브"
            LockRoute.OVERLAY -> "잠금화면 위젯 모드"
        },
        "빌드" to Build.DISPLAY,
    ) + (if (isSamsung) listOf(
        "Good Lock" to (versionOf(context, PKG_GOOD_LOCK) ?: "미설치"),
        "LockStar" to (versionOf(context, PKG_LOCKSTAR) ?: "미설치 (또는 패키지명 상이)"),
    ) else emptyList()) + listOf(
        "정확한 알람" to if (canExactAlarm(context)) "허용" else "거부 → 자정 갱신이 수 분 늦을 수 있음",
        "배터리 최적화" to if (ignoringBatteryOpt(context)) "제외됨" else "적용 중",
        "잠금화면 위젯 모드" to (if (com.lovetimer.lockscreen.LockOverlay.load(context).enabled) "켜짐" else "꺼짐") +
            " · 표시 권한 " + (if (com.lovetimer.lockscreen.LockOverlay.canDrawOverlays(context)) "있음" else "없음"),
    )
}
