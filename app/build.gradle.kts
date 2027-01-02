plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val ksFile = rootProject.file("keystore/originmanager.jks")
val ksPassFile = rootProject.file("keystore/password.txt")

android {
    namespace = "com.huyzxr.originmanager"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.huyzxr.originmanager"
        minSdk = 31
        targetSdk = 36
        versionCode = 8
        versionName = "3.0"
    }

    signingConfigs {
        if (ksFile.isFile && ksPassFile.isFile) {
            val pass = ksPassFile.readText().trim()
            create("release") {
                storeFile = ksFile
                storePassword = pass
                keyAlias = "originmanager"
                keyPassword = pass
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = if (ksFile.isFile && ksPassFile.isFile) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/*.version",
                "/META-INF/androidx/**",
                "/META-INF/org/**",
                "/META-INF/kotlin-project-structure-metadata.json",
                "DebugProbesKt.bin",
                "kotlin-tooling-metadata.json",
            )
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)

    implementation(libs.glasmio.scaffold)
    implementation(libs.glasmio.preference)
}
