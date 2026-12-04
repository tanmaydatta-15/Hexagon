import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.tanmaydatta.onecraft"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.tanmaydatta.onecraft"
    minSdk = 24
    targetSdk = 36
    versionCode = 23
    versionName = "3.0.0"
    buildConfigField("long", "BUILD_TIMESTAMP_MS", "${System.currentTimeMillis()}L")

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  androidResources {
    localeFilters += listOf("en")
  }

  splits {
    abi {
      isEnable = true
      reset()
      include("arm64-v8a", "armeabi-v7a")
      isUniversalApk = false
    }
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    isCoreLibraryDesugaringEnabled = true
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  packaging {
    jniLibs {
      useLegacyPackaging = true
      pickFirsts += listOf(
        "**/libc++_shared.so",
        "**/libffmpeg.so",
        "**/libpython.so",
        "**/libaria2c.so",
        "**/libavcodec.so",
        "**/libavformat.so",
        "**/libavutil.so",
        "**/libswresample.so",
        "**/libswscale.so",
        "**/libavfilter.so",
        "**/libavdevice.so"
      )
    }
    resources {
      excludes += listOf(
        "META-INF/AL2.0",
        "META-INF/LGPL2.1",
        "META-INF/DEPENDENCIES",
        "META-INF/NOTICE*",
        "META-INF/LICENSE*",
        "DebugProbesKt.bin"
      )
    }
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

tasks.register<Delete>("cleanStaleRootApk") {
  delete(rootProject.layout.projectDirectory.file("app-debug.apk"))
}

// Conditional Rust native core build (gracefully skipped when cargo-ndk is unavailable locally)
val buildRustCore = tasks.register<Exec>("buildRustCore") {
  workingDir = rootProject.file("crates/onecraft-core")
  val hasCargo = System.getenv("PATH")
    ?.split(File.pathSeparator)
    ?.any { File(it, "cargo").canExecute() || File(it, "cargo.exe").canExecute() } == true
  onlyIf {
    hasCargo && workingDir.resolve("Cargo.toml").exists() &&
      System.getenv("ONECRAFT_BUILD_RUST") == "1"
  }
  commandLine(
    "cargo", "ndk",
    "-t", "arm64-v8a",
    "-t", "armeabi-v7a",
    "-o", project.file("src/main/jniLibs").absolutePath,
    "build", "--release"
  )
}

afterEvaluate {
  tasks.findByName("preBuild")?.dependsOn(buildRustCore)
  tasks.findByName("assembleDebug")?.finalizedBy("cleanStaleRootApk")
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.biometric)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // Unused — OneCraft uses state-driven navigation with BackHandler
  // implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.palette.ktx)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  implementation(libs.coil.video)
  implementation(libs.androidx.media3.exoplayer)
  implementation(libs.androidx.media3.session)
  implementation(libs.androidx.media3.ui)
  implementation(libs.androidx.media3.transformer)
  implementation(libs.androidx.media3.effect)
  implementation(libs.androidx.media3.common)
  // Removed conflicting ffmpeg-kit-full-gpl (av_log_default_callback crash); routed via Media3 Transformer & youtubedl-ffmpeg
  // implementation(libs.ffmpeg.kit.full.gpl)
  implementation(libs.avif.coder)
  implementation(libs.jxl.coder)
  implementation(libs.nextlib.media3ext)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.youtubedl.library)
  implementation(libs.youtubedl.ffmpeg)
  implementation(libs.youtubedl.aria2c)
  implementation(libs.newpipe.extractor)
  implementation(libs.okhttp)
  implementation(libs.pdfbox.android)
  implementation(libs.androidx.exifinterface)
  coreLibraryDesugaring(libs.desugar.jdk.libs.nio)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
}
