plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "id.my.pottahfinance.dompetku"
    compileSdk = 34

    defaultConfig {
        applicationId = "id.my.pottahfinance.dompetku"
        minSdk = 24
        targetSdk = 34
        versionCode = 4
        versionName = "1.3"
    }

    signingConfigs {
        create("release") {
            val ks = rootProject.file("dompetku-release.jks")
            if (ks.exists()) {
                storeFile = ks
                storePassword = System.getenv("DK_KS_PASS").takeUnless { it.isNullOrBlank() } ?: "dompetku2026"
                keyAlias = "dompetku"
                keyPassword = System.getenv("DK_KS_PASS").takeUnless { it.isNullOrBlank() } ?: "dompetku2026"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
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

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
}
