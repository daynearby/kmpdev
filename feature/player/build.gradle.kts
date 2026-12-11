import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.androidLint)
}

kotlin {

    // Android 目标：AGP 9 的 KMP library 插件要求配置写在 kotlin { android { } } 内
    android {
        namespace = "com.example.template.player"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }

        androidResources {
            enable = true
        }
    }

    // iOS 目标：与其余 feature 模块保持一致，仅保留 arm64 / simulatorArm64
    val xcfName = "playerKit"

    iosArm64 {
        binaries.framework {
            baseName = xcfName
        }
    }

    iosSimulatorArm64 {
        binaries.framework {
            baseName = xcfName
        }
    }

    sourceSets {
        commonMain {
            dependencies {
                implementation(libs.kotlin.stdlib)
                implementation(libs.kotlinx.coroutines.core)
                implementation(projects.core)
                implementation(projects.coreUi)
                implementation(libs.compose.runtime)
                implementation(libs.compose.foundation)
                implementation(libs.compose.material3)
                implementation(libs.compose.ui)
                implementation(libs.compose.uiToolingPreview)
                implementation(libs.koin.core)
                implementation(libs.koin.compose)
            }
        }

        commonTest {
            dependencies {
                implementation(libs.kotlin.test)
            }
        }

        androidMain {
            dependencies {
                // 播放内核仅存在于平台源集，避免污染 commonMain 的公共 ABI
                implementation(libs.media3.exoplayer)
                implementation(libs.media3.ui)
                implementation(libs.media3.ui.compose)
                // 全屏需要 WindowCompat / WindowInsetsControllerCompat
                implementation(libs.androidx.core.ktx)
            }
        }

        iosMain {
            dependencies {
                // AVFoundation / AVKit 由 Kotlin/Native platform libs 直接提供，无需额外依赖
            }
        }
    }
}
