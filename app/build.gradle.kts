import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

fun configProp(name: String, default: String = ""): String =
    System.getenv(name)?.takeIf { it.isNotBlank() }
        ?: localProps.getProperty(name)?.takeIf { it.isNotBlank() }
        ?: default

android {
    namespace = "it.unina.informatica.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "it.unina.informatica.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 10209
        versionName = "1.2.9-beta"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        buildConfigField(
            "String",
            "API_BASE_URL",
            "\"https://carloj005.github.io/UNINA-INFORMATICA/\""
        )
        buildConfigField(
            "String",
            "REPO_BASE_URL",
            "\"https://github.com/Carloj005/UNINA-INFORMATICA\""
        )
        buildConfigField(
            "String",
            "APP_REPO_URL",
            "\"https://github.com/Carloj005/UNINA-INFORMATICA-Android\""
        )
        buildConfigField(
            "String",
            "GITHUB_OAUTH_CLIENT_ID",
            "\"${configProp("GITHUB_OAUTH_CLIENT_ID")}\""
        )
        buildConfigField(
            "String",
            "ISSUE_GATEWAY_URL",
            "\"${configProp("ISSUE_GATEWAY_URL", "https://unina-issues-gateway.carloj005.workers.dev")}\""
        )
        buildConfigField(
            "String",
            "ISSUE_GATEWAY_APP_KEY",
            "\"${configProp("ISSUE_GATEWAY_APP_KEY")}\""
        )
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("play") {
            dimension = "distribution"
            buildConfigField("Boolean", "ENABLE_SELF_UPDATE", "false")
            buildConfigField("Boolean", "IS_BETA", "false")
        }
        create("github") {
            dimension = "distribution"
            buildConfigField("Boolean", "ENABLE_SELF_UPDATE", "true")
            buildConfigField("Boolean", "IS_BETA", "true")
        }
    }

    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("RELEASE_KEYSTORE_PATH")
            if (!keystorePath.isNullOrBlank() && file(keystorePath).exists()) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            val relSigning = signingConfigs.getByName("release")
            signingConfig = if (relSigning.storeFile != null) relSigning else signingConfigs.getByName("debug")
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/DEPENDENCIES"
        }
    }
}

ksp {
    arg("room.generateKotlin", "true")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.browser)

    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.pdfbox.android)

    // Firebase Auth + Cloud Firestore (Spark Free Tier) & AndroidX Credential Manager
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)

    testImplementation(libs.junit)
}

// Applica il plugin Google Services solo quando google-services.json è presente,
// mantenendo build e CI verdi anche in ambienti locali / open-source senza segreti Firebase.
val hasGoogleServicesConfig = listOf(
    file("google-services.json"),
    file("src/play/google-services.json"),
    file("src/github/google-services.json"),
).any { it.exists() }
if (hasGoogleServicesConfig) {
    apply(plugin = "com.google.gms.google-services")
}
