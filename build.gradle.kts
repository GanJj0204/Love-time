// 루트 빌드 파일 — 플러그인 버전만 선언한다.
// Android Studio가 더 새 버전을 제안하면 AGP Upgrade Assistant로 올려도 된다.
plugins {
    id("com.android.application") version "8.12.0" apply false
    id("org.jetbrains.kotlin.android") version "2.2.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.0" apply false
}
