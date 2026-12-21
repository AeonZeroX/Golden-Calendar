plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
}

base {
  archivesName.set("Golden-Calendar-wear")
}

android {
  namespace = "com.droid.sunrisecalendar.wear"
  compileSdk = 36

  defaultConfig {
    // Matches phone app applicationId so Google Play Services Wearable Data Layer syncs seamlessly.
    applicationId = "com.droid.sunrisecalendar"
    minSdk = 30
    targetSdk = 36
    // Distinct Play Store versionCode for the Wear OS companion track (v2.22.0 -> 3401 vs phone 34).
    versionCode = 3401
    versionName = "2.22.0"
  }

  signingConfigs {
    create("release") {
      storeFile = file(System.getenv("ANDROID_UPLOAD_KEYSTORE_PATH") ?: "../app/keystore/release.jks")
      storePassword = System.getenv("ANDROID_UPLOAD_KEYSTORE_PASSWORD")
        ?: System.getenv("KEYSTORE_PASSWORD")
        ?: "sunrise2026"
      keyAlias = System.getenv("ANDROID_UPLOAD_KEY_ALIAS")
        ?: System.getenv("KEY_ALIAS")
        ?: "releaseKey"
      keyPassword = System.getenv("ANDROID_UPLOAD_KEY_PASSWORD")
        ?: System.getenv("KEY_PASSWORD")
        ?: "sunrise2026"
      enableV1Signing = true
      enableV2Signing = true
      enableV3Signing = true
    }
  }

  buildTypes {
    debug {
      signingConfig = signingConfigs.getByName("release")
    }
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      signingConfig = signingConfigs.getByName("release")
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
  }

  buildFeatures {
    compose = true
    aidl = false
    buildConfig = false
    shaders = false
  }

  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      isReturnDefaultValues = true
    }
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(21)
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  testImplementation(composeBom)

  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material.icons.extended)

  implementation(libs.wear.compose.foundation)
  implementation(libs.wear.compose.material)
  implementation(libs.wear.tiles)
  implementation(libs.wear.protolayout)
  implementation(libs.wear.protolayout.material)
  implementation(libs.wear.protolayout.expression)
  implementation(libs.wear.complications.data.source.ktx)
  implementation(libs.play.services.wearable)
  implementation(libs.guava.android)

  testImplementation(libs.junit)
  testImplementation(libs.androidx.test.core)
  testImplementation(libs.androidx.test.ext.junit)
  testImplementation(libs.robolectric)
}
