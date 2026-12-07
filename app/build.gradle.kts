plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "dev.shiftingtribute.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.shiftingtribute.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
}

dependencies {
    implementation("com.github.topjohnwu.libsu:core:5.2.2")
}
