import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeHotReload)
    alias(libs.plugins.google.services)
    // Add osdetector plugin for platform-specific JavaFX dependencies
    id("com.google.osdetector") version "1.7.3"
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    jvm()

    sourceSets {
        androidMain.dependencies {
            implementation(compose.preview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.firebase.firestore)
            implementation(libs.firebase.storage)
        }
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.kotlinx.coroutinesCore)
            implementation(compose.materialIconsExtended)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        val jvmMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.kotlinx.coroutinesSwing)
//                implementation(libs.google.cloud.firestore)
//                implementation(libs.google.cloud.storage)
//                implementation(libs.google.auth.library)
//                implementation(libs.firebase.admin)
                implementation("com.google.firebase:firebase-admin:9.2.0")

                implementation(libs.protobuf.java)
                implementation(libs.javax.annotation.api)

                // JavaFX WebView for browser-like HTML rendering
                // JavaFX has native components, so we need platform-specific JARs
                val javafxVersion = "17.0.2"
                val fxSuffix = when (osdetector.classifier) {
                    "linux-x86_64" -> "linux"
                    "linux-aarch_64" -> "linux-aarch64"
                    "windows-x86_64" -> "win"
                    "osx-x86_64" -> "mac"
                    "osx-aarch_64" -> "mac-aarch64"
                    else -> throw IllegalStateException("Unknown OS: ${osdetector.classifier}")
                }

                // Use implementation (not compileOnly) for application projects
                implementation("org.openjfx:javafx-base:$javafxVersion:$fxSuffix")
                implementation("org.openjfx:javafx-graphics:$javafxVersion:$fxSuffix")
                implementation("org.openjfx:javafx-controls:$javafxVersion:$fxSuffix")
                implementation("org.openjfx:javafx-media:$javafxVersion:$fxSuffix")
                implementation("org.openjfx:javafx-web:$javafxVersion:$fxSuffix")
                implementation("org.openjfx:javafx-swing:$javafxVersion:$fxSuffix")
                
                // PDF generation libraries - using Playwright for perfect CSS support
                implementation("com.microsoft.playwright:playwright:1.40.0")
            }
        }
    }
}

android {
    namespace = "com.humblecoders.aromex_android_windows"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.humblecoders.aromex_android_windows"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(platform(libs.firebase.bom))
}



compose.desktop {
    application {
        mainClass = "com.humblecoders.aromex_android_windows.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "com.humblecoders.aromex_android_windows"
            packageVersion = "1.0.0"

            // Include JavaFX modules for WebView support
            modules("javafx.web", "javafx.controls", "javafx.graphics", "javafx.base", "javafx.swing", "javafx.media")

            // Add JVM arguments to suppress media-related warnings
            jvmArgs("--add-opens=javafx.web/javafx.scene.web=ALL-UNNAMED")
            jvmArgs("--add-opens=javafx.base/javafx.beans=ALL-UNNAMED")
        }
    }
}
