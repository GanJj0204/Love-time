plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.lovetimer"
    // Android 17(API 37) SDK가 설치돼 있으면 compileSdk/targetSdk를 37로 올린다.
    // 36으로 빌드해도 One UI 9(Android 17) 기기에서 정상 설치·실행된다.
    compileSdk = 36

    defaultConfig {
        applicationId = "com.lovetimer.galaxy"
        // Android 7.0+ (전 세계 기기의 약 99%). java.time은 디슈가링으로 7.x에서도 동작.
        minSdk = 24
        targetSdk = 36
        versionCode = 4
        versionName = "0.4.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // 고정 서명 키: GitHub Secrets(LT_KEYSTORE_B64, LT_KEYSTORE_PASSWORD)가 있으면 그 키로 서명한다.
    // 키가 매번 같아야 새 버전이 기존 앱 위에 "업데이트"로 설치된다(삭제 후 재설치 불필요).
    val ksFile = System.getenv("LT_KEYSTORE_FILE")?.let { file(it) }?.takeIf { it.exists() }
    val ksPass = System.getenv("LT_KEYSTORE_PASSWORD")
    signingConfigs {
        if (ksFile != null && !ksPass.isNullOrEmpty()) {
            create("release") {
                storeFile = ksFile
                storePassword = ksPass
                keyAlias = "lovetimer"
                keyPassword = ksPass
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // 고정 키가 없으면(로컬 빌드 등) 디버그 키로 서명 — 이 경우 기존 설치본과 서명이 달라 업데이트 설치가 안 될 수 있다.
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")

    val composeBom = platform("androidx.compose:compose-bom:2025.06.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.1")
    implementation("androidx.navigation:navigation-compose:2.9.0")

    testImplementation("junit:junit:4.13.2")

    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:core-ktx:1.6.1")
    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
