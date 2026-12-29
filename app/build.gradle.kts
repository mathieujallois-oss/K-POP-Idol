plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.kpopidol.game"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.kpopidol.game"
        minSdk = 26
        targetSdk = 35
        versionCode = 18
        versionName = "3.2.1"
    }

    signingConfigs {
        create("stable") {
            storeFile = file("kpop-release.p12")
            storePassword = "kpopidolgame"
            keyAlias = "kpopidol"
            keyPassword = "kpopidolgame"
        }
    }
    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("stable")
        }
        release {
            signingConfig = signingConfigs.getByName("stable")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}
