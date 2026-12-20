plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.reader"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.reader"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // PdfBox reads the text out of a PDF so it can be selected like normal text.
    // (Android's own PdfRenderer can only draw pages as pictures, never as words.)
    // Licence: Apache 2.0. It needs Android 4.0 or newer, we already ask for 7.0.
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
}
