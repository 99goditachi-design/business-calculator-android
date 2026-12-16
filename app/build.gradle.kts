plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.mohammad.businesscalculator"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mohammad.businesscalculator"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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

// The launcher photo is stored as base64 text (logo.b64) and decoded
// into a drawable when the build script runs, before resources compile.
val logoB64 = file("logo.b64").readText().filter { !it.isWhitespace() }
val logoOut = file("src/main/res/drawable/ic_launcher_photo.jpg")
logoOut.parentFile.mkdirs()
logoOut.writeBytes(java.util.Base64.getDecoder().decode(logoB64))
