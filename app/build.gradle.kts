plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val logoResDir = layout.buildDirectory.dir("generated/res/logo").get().asFile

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

    sourceSets {
        getByName("main") {
            res.srcDirs("src/main/res", logoResDir)
            res.exclude("drawable/Calculator logo photo.png")
        }
    }
}

// The launcher photo is stored as base64 text (logo.b64) and decoded
// into a generated drawable before resources are merged.
val decodeLogo by tasks.registering {
    outputs.dir(logoResDir)
    doLast {
        val b64 = file("logo.b64").readText().filter { !it.isWhitespace() }
        val out = java.io.File(logoResDir, "drawable-xxxhdpi/ic_launcher_photo.png")
        out.parentFile.mkdirs()
        out.writeBytes(java.util.Base64.getDecoder().decode(b64))
    }
}
tasks.matching { it.name.contains("Resources") }.configureEach {
    dependsOn(decodeLogo)
}

