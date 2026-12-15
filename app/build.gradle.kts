plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.dailemoji"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.dailemoji"
        minSdk = 26
        targetSdk = 35
        versionCode = providers.gradleProperty("dailyMojiBuildNumber").orNull?.toInt() ?: 4
        versionName = "0.4.0"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.15" }
}
dependencies {
    testImplementation("junit:junit:4.13.2")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
}
