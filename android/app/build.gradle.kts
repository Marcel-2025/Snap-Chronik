import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dev.flondy.snapchronik"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "dev.flondy.snap"
        minSdk = 26
        targetSdk = 36
        versionCode = 17
        versionName = "1.6.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Upload-Schlüssel: keystore.properties (nicht im Projekt; Pfad über -PkeystoreProps=… oder ../keystore.properties)
    val ksFile = rootProject.file((project.findProperty("keystoreProps") as String?) ?: "keystore.properties")
    val ks = Properties().apply { if (ksFile.exists()) ksFile.inputStream().use { load(it) } }
    signingConfigs {
        if (ks.getProperty("storeFile") != null) create("upload") {
            storeFile = file(ks.getProperty("storeFile")); storePassword = ks.getProperty("storePassword")
            keyAlias = ks.getProperty("keyAlias"); keyPassword = ks.getProperty("keyPassword")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            signingConfigs.findByName("upload")?.let { signingConfig = it }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.documentfile)
    implementation(libs.androidx.fragment.ktx)   // Activity-Result-API braucht Fragment >= 1.3 (Media3/Billing ziehen sonst eine alte Version)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.play.billing)
    // 1.4.0: offizielles In-App-Bewertungsfenster
    implementation("com.google.android.play:review-ktx:2.0.2")
    implementation("com.android.installreferrer:installreferrer:2.2")

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.org.json)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// robolectric.* Einstellungen vom Gradle-Aufruf an die Tests weitergeben (z. B. eigener Maven-Spiegel)
tasks.withType<Test>().configureEach {
    System.getProperties().filter { it.key.toString().startsWith("robolectric.") }.forEach { systemProperty(it.key.toString(), it.value) }
    maxHeapSize = "3g"
}

// ---------- Layout-Check (Systemleisten) – läuft automatisch vor jedem Release-Build ----------
// ./gradlew layoutCheck        alle 7 Geräte;  -PlayoutOnly=5TabletQuer,3HandyQuer  nur diese
val layoutRun = gradle.startParameter.taskNames.any { it.endsWith("layoutCheck") || it.contains("Release") }
tasks.withType<Test>().configureEach {
    maxHeapSize = "3g"; forkEvery = 1
    if (layoutRun) {
        filter.includeTestsMatching("*CoreTest")
        filter.includeTestsMatching("*DateFormatsTest")
        filter.includeTestsMatching("*SwipeTest")
        filter.includeTestsMatching("*ViewerLayout*")
        filter.includeTestsMatching("*SelectionTest")
        filter.includeTestsMatching("*VideoGesturesTest")
        filter.includeTestsMatching("*ReelsTest")
        filter.includeTestsMatching("*I18nTest")
        filter.includeTestsMatching("*DrawerTest")
        filter.includeTestsMatching("*PrivateTest")
        filter.includeTestsMatching("*QuestTest")
        filter.includeTestsMatching("*TrashTest")
        filter.includeTestsMatching("*GuideTest")
        val only = (project.findProperty("layoutOnly") as String?)?.split(',')?.filter { it.isNotBlank() }
        if (only.isNullOrEmpty()) filter.includeTestsMatching("*LayoutCheck*") else only.forEach { filter.includeTestsMatching("*LayoutCheck*$it*") }
        outputs.upToDateWhen { false }
    }
}
val layoutReport = tasks.register("layoutCheckReport") {
    doLast {
        val dir = file("build/layoutcheck").apply { mkdirs() }; val parts = dir.listFiles { f -> f.name.endsWith(".md") && f.name != "bericht.md" }?.sortedBy { it.name } ?: emptyList()
        dir.resolve("bericht.md").writeText("# Layout-Check Snap Chronik ${android.defaultConfig.versionName}\n\nSimulierte Systemleisten auf 7 Geräten. ✅ = nichts verdeckt, ❌ = Text oder Knopf unter einer Leiste.\n\n" + parts.joinToString("\n") { it.readText() })
    }
}
tasks.matching { it.name == "testDebugUnitTest" }.configureEach { finalizedBy(layoutReport) }
tasks.register("layoutCheck") { group = "verification"; description = "Systemleisten-Layout-Check auf 7 Handy-/Tablet-Profilen"; dependsOn("testDebugUnitTest") }
tasks.matching { it.name == "bundleRelease" || it.name == "assembleRelease" }.configureEach { dependsOn("layoutCheck") }
