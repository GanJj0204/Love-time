package com.lovetimer.data

import com.lovetimer.design.DesignSpec

/**
 * 저장된 디자인 1개. 모든 시각 속성은 [spec]에 들어 있고 DB에는 JSON으로 저장된다.
 * presetKey가 있으면 갤러리 테마(읽기 전용), null이면 사용자가 만든 디자인.
 */
data class WidgetDesignEntity(
    val id: Long = 0,
    val name: String,
    val presetKey: String? = null,
    val spec: DesignSpec,
    val isFavorite: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val isPreset: Boolean get() = presetKey != null
}

/** 위젯 인스턴스(appWidgetId)별 설정. 홈 화면·LockStar 위젯이 각각 독립적으로 저장된다. */
data class WidgetInstanceEntity(
    val appWidgetId: Int,
    val anniversaryId: Long?,   // null이면 대표 기념일을 따른다
    val designId: Long?,        // null이면 기본 디자인
    val provider: String,
    val label: String? = null,  // 사용자가 붙이는 메모 (예: "잠금화면")
    val hostCategory: Int = -1,
    val createdAt: Long = System.currentTimeMillis(),
)
