import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

val sharedComposeBom = configurations.create("sharedComposeBom") {
  isCanBeConsumed = false
  isCanBeResolved = false
}

val sharedTestDependencies = configurations.create("sharedTestDependencies") {
  isCanBeConsumed = false
  isCanBeResolved = false
}

configurations.named("implementation") {
  extendsFrom(sharedComposeBom)
}

configurations.named("testImplementation") {
  extendsFrom(sharedComposeBom, sharedTestDependencies)
}

configurations.named("androidTestImplementation") {
  extendsFrom(sharedComposeBom, sharedTestDependencies)
}

android {
  namespace = "com.example"
  compileSdk = 37

  defaultConfig {
    applicationId = "com.stratatechlabs.streamtv"
    minSdk = 24
    targetSdk = 37
    versionCode = 1
    versionName = "1.0.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    ndk {
      abiFilters.addAll(listOf("arm64-v8a", "armeabi-v7a"))
    }
  }

  @Suppress("UnstableApiUsage")
  androidResources {
    localeFilters += listOf(
      "en", "es", "hi", "fr", "de", "ar", "pt", "ru", "zh", "ja", "ko", "tr", "it", "id", "bn", "ur", "vi", "uk", "pl", "nl",
    )
  }

  splits {
    abi {
      isEnable = false
    }
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "$rootDir/my-upload-key.jks"
      val ksFile = file(keystorePath)
      if (ksFile.exists()) {
        storeFile = ksFile
        storePassword = System.getenv("STORE_PASSWORD") ?: "android"
        keyAlias = "upload"
        keyPassword = System.getenv("KEY_PASSWORD") ?: "android"
      }
    }
  }

  buildTypes {
    release {
      isCrunchPngs = true
      isMinifyEnabled = true
      isShrinkResources = true
      ndk {
        debugSymbolLevel = "FULL"
      }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      val relConfig = signingConfigs.getByName("release")
      signingConfig = if (relConfig.storeFile?.exists() == true) {
        relConfig
      } else {
        signingConfigs.getByName("debug")
      }
    }
    debug {
      // Default debug signing
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  packaging {
    jniLibs {
      // Store .so files uncompressed and 16 KB page-aligned for Android 15/16/17 16 KB compliance
      useLegacyPackaging = false
      excludes += "**/gdbserver"
      excludes += "**/gdb.setup"
    }
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
      excludes += "/META-INF/DEPENDENCIES"
      excludes += "/META-INF/LICENSE*"
      excludes += "/META-INF/NOTICE*"
      excludes += "/META-INF/*.kotlin_module"
      excludes += "/META-INF/*.version"
      excludes += "/META-INF/*.readme"
      excludes += "/META-INF/*.proto"
      excludes += "/*.proto"
      excludes += "DebugProbesKt.bin"
      excludes += "kotlin-tooling-metadata.json"
      excludes += "/META-INF/com/android/build/gradle/app-metadata.properties"
    }
  }
  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      all {
        it.maxHeapSize = "2048m"
        it.jvmArgs(
          "--add-opens=java.base/jdk.internal.access=ALL-UNNAMED",
          "--add-opens=java.base/java.io=ALL-UNNAMED",
          "--add-opens=java.base/java.lang=ALL-UNNAMED",
          "--add-opens=java.base/java.util=ALL-UNNAMED",
        )
      }
    }
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  constraints {
    implementation("androidx.fragment:fragment:1.9.1") {
      because("Upgrade transitive androidx.fragment from Play Services Ads to satisfy ActivityResult lint check")
    }
  }
  sharedComposeBom(platform(libs.androidx.compose.bom))
  sharedTestDependencies(libs.androidx.compose.ui.test.junit4)
  sharedTestDependencies(libs.androidx.junit)

  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.analytics)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  implementation(libs.coilNetworkOkhttp)
  implementation(libs.androidx.media3.exoplayer)
  implementation(libs.androidx.media3.ui)
  implementation(libs.androidx.media3.exoplayer.hls)
  implementation(libs.androidx.media3.exoplayer.dash)
  implementation(libs.androidx.media3.exoplayer.smoothstreaming)
  implementation(libs.androidx.media3.datasource.okhttp)
  implementation(libs.androidx.media3.datasource.rtmp) {
    exclude(group = "io.antmedia", module = "rtmp-client")
  }
  implementation(libs.rtmp.client.aligned)
  implementation(libs.androidx.media3.exoplayer.rtsp)
  implementation(libs.androidx.media3.extractor)
  implementation(libs.androidx.media3.common)
  implementation(libs.play.services.ads)
  // Baseline profile runtime installer for accelerated DEX layout & instant cold starts
  implementation(libs.androidx.profileinstaller)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.okhttp)
  testImplementation(libs.androidx.core)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
}

tasks.matching { it.name.contains("AarMetadata") }.configureEach {
  enabled = false
}
