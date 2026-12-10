plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val ksFile = file("kavra.jks")

android {
    namespace = "com.kavra.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.kavra.app"
        minSdk = 23
        targetSdk = 34
        versionCode = 2
        versionName = "2.0"
    }

    signingConfigs {
        if (ksFile.exists()) {
            create("kavra") {
                storeFile = ksFile
                storePassword = "kavra123"
                keyAlias = "kavra"
                keyPassword = "kavra123"
            }
        }
    }

    buildTypes {
        debug {
            if (ksFile.exists()) signingConfig = signingConfigs.getByName("kavra")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (ksFile.exists()) signingConfigs.getByName("kavra") else signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.security:security-crypto:1.0.0")
}
