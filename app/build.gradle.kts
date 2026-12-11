import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.cocoapods) // 需要macos电脑
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.androidLint)
}

kotlin {

    // Target declarations - add or remove as needed below. These define
    // which platforms this KMP module supports.
    // See: https://kotlinlang.org/docs/multiplatform-discover-project.html#targets
    android {
        namespace = "com.example.template.app"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }

        // 关键修复：androidLibrary 目标默认不会把 Compose 资源打包进 AAR，
        // 导致 androidApp 合并到空的 composeResources，运行时 Res.drawable.* 找不到资源。
        // 启用 Android 资源处理（AGP >= 8.8.0）后，composeResources 会被打进 AAR/APK。
        androidResources {
            enable = true
        }

        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    // For iOS targets, this is also where you should
    // configure native binary output. For more information, see:
    // https://kotlinlang.org/docs/multiplatform-build-native-binaries.html#build-xcframeworks

    // A step-by-step guide on how to include this library in an XCode
    // project can be found here:
    // https://developer.android.com/kotlin/multiplatform/migrate
    val xcfName = "appKit"

    /*iosX64 {
        binaries.framework {
            baseName = xcfName
        }
    }*/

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

    // 需要苹果电脑环境支持
    cocoapods {
        summary = "App assembly module"
        homepage = "https://example.com"
        version = "1.17.0"
        ios.deploymentTarget = "15.0"
        podfile = project.file("../iosApp/Podfile")
        // 静态 framework 的链接参数需经 podspec 传给宿主 App，
        // 否则 SQLDelight native-driver 的 sqlite3 符号在宿主链接期报 undefined symbols
        extraSpecAttributes["libraries"] = "'c++', 'sqlite3'"
        framework {
            baseName = "Shared"                    // ★ 与 Swift 侧 import Shared 一致（框架名即模块名）
            isStatic = true
            // SQLDelight native-driver 的 cinterop 需要系统 libsqlite3；
            // 静态 framework 场景下该链接参数需经 podspec 传给宿主 App
            linkerOpts("-lsqlite3")
        }
    }
    // Source set declarations.
    // Declaring a target automatically creates a source set with the same name. By default, the
    // Kotlin Gradle Plugin creates additional source sets that depend on each other, since it is
    // common to share sources between related targets.
    // See: https://kotlinlang.org/docs/multiplatform-hierarchy.html
    sourceSets {
        commonMain {
            dependencies {
                implementation(libs.kotlin.stdlib)
                // Add KMP dependencies here
                implementation(projects.core)
                implementation(projects.feature.home)
                implementation(projects.feature.player)
                implementation(projects.feature.user)
                implementation(projects.domain)

                implementation(libs.compose.foundation)
                implementation(libs.navigation.compose.kmp)
                implementation(libs.compose.material3)
                //implementation(libs.compose.uiTooling)
                implementation(libs.compose.uiToolingPreview)
                implementation(libs.compose.ui)
                implementation(libs.compose.runtime)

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
                // Add Android-specific dependencies here. Note that this source set depends on
                // commonMain by default and will correctly pull the Android artifacts of any KMP
                // dependencies declared in commonMain.
                implementation(libs.kotlinx.coroutines.android)
                // setupAndroidApp 需要 androidContext 注册
                implementation(libs.koin.android)
            }
        }

        getByName("androidDeviceTest") {
            dependencies {
                implementation(libs.androidx.core)
                implementation(libs.androidx.runner)
                implementation(libs.androidx.testExt.junit)
            }
        }

        iosMain {
            dependencies {
                // Add iOS-specific dependencies here. This a source set created by Kotlin Gradle
                // Plugin (KGP) that each specific iOS target (e.g., iosX64) depends on as
                // part of KMP’s default source set hierarchy. Note that this source set depends
                // on common by default and will correctly pull the iOS artifacts of any
                // KMP dependencies declared in commonMain.
            }
        }
    }

}