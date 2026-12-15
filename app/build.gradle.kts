plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "ir.ebrm.chatlink"
    compileSdk = 35
    defaultConfig {
        applicationId = "ir.ebrm.chatlink"
        minSdk = 23
        targetSdk = 35
        versionCode = 3
        versionName = "2.0-alpha02"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildTypes {
        debug {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
}
