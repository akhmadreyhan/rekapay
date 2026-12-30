import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("io.github.takahirom.roborazzi")
}

// Kunci tetap (T8) ada di luar folder kode: ../kunci dari sisi project di Windows.
val berkasKunci = rootProject.file("../kunci/kunci.properties")
val kunci = Properties().apply { if (berkasKunci.exists()) berkasKunci.inputStream().use { load(it) } }

android {
    namespace = "id.pribadi.catatuang"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        // Tidak boleh diganti: nama paket lain berarti app lain, dan datanya tidak ikut.
        applicationId = "id.pribadi.catatuang"
        minSdk = 33 // RuntimeShader untuk air dan kaca
        targetSdk = 37
        versionCode = 3
        versionName = "1.2"
        ndk { abiFilters += "arm64-v8a" }
    }

    signingConfigs {
        if (berkasKunci.exists()) create("tetap") {
            storeFile = berkasKunci.resolveSibling(kunci.getProperty("berkas"))
            storePassword = kunci.getProperty("sandi")
            keyAlias = kunci.getProperty("alias")
            keyPassword = kunci.getProperty("sandi")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Tanpa kunci tetap, APK release sengaja tidak ditandatangani, supaya tidak pernah terpasang dengan kunci lain.
            signingConfig = signingConfigs.findByName("tetap")
        }
        // Untuk mencoba di HP tanpa menyentuh data app asli: nama paketnya beda, jadi terpasang berdampingan.
        create("coba") {
            initWith(getByName("release"))
            applicationIdSuffix = ".coba"
            matchingFallbacks += "release"
            // Kunci tetap ikut dari release (T8): semua APK sejak tahap 1 memakai satu kunci.
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true }

    // Layar uji gerak cuma ada di APK coba, tetapi ikut dipotret oleh tes.
    sourceSets.getByName("test").kotlin.directories.add("src/coba/java")
    // Keadaan contoh yang sama dengan foto desain, dibuat inti/src/test/buat-tampil.mjs.
    sourceSets.getByName("test").resources.directories.add("../inti/src/test/resources")
    lint { checkReleaseBuilds = false }

    testOptions.unitTests {
        isIncludeAndroidResources = true
        all {
            it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
            it.maxHeapSize = "2g"
            // Tes potret berat di prosesor. Tiga proses sekaligus masih muat di RAM PC Windows.
            it.maxParallelForks = 3
            // Potretnya ikut disimpan di cache Gradle. Tanpa ini tes yang diambil dari cache tidak meninggalkan foto apa pun.
            it.outputs.dir(layout.buildDirectory.dir("potret")).withPropertyName("potret")
        }
    }
}

dependencies {
    implementation(project(":inti"))
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.84.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.84.0")
    testImplementation(platform("androidx.compose:compose-bom:2026.12.00"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
