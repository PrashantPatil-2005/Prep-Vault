import java.util.Properties

// AGP 9 compiles Kotlin itself (built-in Kotlin), so no kotlin-android plugin is applied.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Personal signing key, kept outside the repo. keystore.properties (git-ignored) holds
// storeFile, storePassword, keyAlias, keyPassword. Without it, builds fall back to the
// default Android debug key.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val hasPersonalKey = keystoreProps.getProperty("storeFile")?.let { file(it).exists() } == true
if (!hasPersonalKey) logger.warn("keystore.properties or keystore missing: using the default debug key")

android {
    namespace = "com.prashant.prepvault"
    // Compose BOM 2026.11 requires compiling against API 37.1+.
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.prashant.prepvault"
        minSdk = 26
        targetSdk = 37
        // 2 / 1.1: applications with rounds (Room v2). 3 / 1.2: custom reminders (Room v3).
        // 4 / 1.3: DSA problem confidence (Room v4).
        // 5 / 1.4: profile, quick add, search, weak spots, streak (Room v5), readiness.
        // 6 / 1.5: own colour design.
        // 7 / 1.6: study content packs.
        versionCode = 7
        versionName = "1.6"
    }

    signingConfigs {
        if (hasPersonalKey) {
            create("personal") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            if (hasPersonalKey) signingConfig = signingConfigs.getByName("personal")
        }
        release {
            if (hasPersonalKey) signingConfig = signingConfigs.getByName("personal")
            isMinifyEnabled = false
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
    buildFeatures {
        compose = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.serialization.json)

    // JVM unit tests only (ReminderSchedule); not packaged into the app.
    testImplementation(libs.junit)
}
