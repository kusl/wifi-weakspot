plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// CI passes VERSION_CODE (whole minutes since the Unix epoch) and VERSION_NAME.
// Local builds fall back to 1 / "dev" and the debug key.
val ciVersionCode = providers.environmentVariable("VERSION_CODE").map(String::toInt)
val ciVersionName = providers.environmentVariable("VERSION_NAME")
val releaseKeystore = providers.environmentVariable("KEYSTORE_FILE").orNull

android {
    namespace = "com.github.kusl.wifiweakspot"
    compileSdk {
        // Compose 1.13 needs a 37.x minor SDK at compile time; targetSdk stays 37.
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.github.kusl.wifiweakspot"
        minSdk {
            version = release(26)
        }
        targetSdk {
            version = release(37)
        }
        versionCode = 1
        versionName = "dev"
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = providers.environmentVariable("KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
        getByName("debug") {
            applicationIdSuffix = ".debug"
            resValue("string", "app_name", "WiFi Weakspot Debug")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            // AndroidX ships these prebuilt. Stripping needs the NDK, which CI doesn't install, so CI
            // packaged them unstripped anyway and printed "Unable to strip". Keeping them as they are
            // everywhere makes local and CI APKs match. Listed by name so a new native library still
            // gets flagged instead of silently skipped.
            keepDebugSymbols += setOf("**/libandroidx.graphics.path.so", "**/libdatastore_shared_counter.so")
        }
    }

    // The dependency metadata block is encrypted for Google Play; nothing else can read it.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            output.versionCode.set(ciVersionCode.orElse(1))
            output.versionName.set(ciVersionName.orElse("dev"))
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.exifinterface)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.materialkolor.material3)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// Robolectric downloads its Android jars itself while the tests run, from Maven Central unless
// told otherwise. Point it at the same mirror so a rate-limited Central can't fail the tests.
tasks.withType<Test>().configureEach {
    systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2")

    // These flags only affect the JVM that runs unit tests; the app itself runs on ART.
    // From JDK 24 the JVM warns when Robolectric loads its native runtime (System.load) and when
    // DataStore's bundled protobuf uses sun.misc.Unsafe. Both are expected here, so allow them
    // explicitly. Older JDKs don't know --sun-misc-unsafe-memory-access, hence the version check.
    if (javaLauncher.get().metadata.languageVersion.canCompileOrRun(24)) {
        jvmArgs("--enable-native-access=ALL-UNNAMED", "--sun-misc-unsafe-memory-access=allow")
    }
    // MockK's inline mocking appends to the boot class path, after which class data sharing only
    // covers JDK classes and the JVM prints a warning about it. Turn sharing off for tests instead.
    jvmArgs("-Xshare:off")
}
