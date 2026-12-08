plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.jon2g.silentnotificationunlock"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.jon2g.silentnotificationunlock"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0"
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    compileOnly(libs.xposed)
}
