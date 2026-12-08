import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.ksp)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.aboutLibraries)
}

val keystorePropsFile = rootProject.file("keystore.properties")
val signingProps: Properties? = if (keystorePropsFile.exists()) {
    Properties().apply { load(keystorePropsFile.inputStream()) }
} else null

android {
    namespace = "com.mukund.bookcompanion"
    compileSdk = 37

    defaultConfig {
        applicationId="page.mukundyedunuthala.bookcompanion"
        minSdk=31
        targetSdk=36
        versionCode= 37
        versionName= "1.0.5"

    }

    signingConfigs {
        create("release") {
            storeFile     = signingProps?.getProperty("storeFile")?.takeIf { it.isNotBlank() }?.let { rootProject.file(it) }
            storePassword = signingProps?.getProperty("storePassword")?.takeIf { it.isNotBlank() }
            keyAlias      = signingProps?.getProperty("keyAlias")?.takeIf { it.isNotBlank() }
            keyPassword   = signingProps?.getProperty("keyPassword")?.takeIf { it.isNotBlank() }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = if (signingProps != null) signingConfigs.getByName("release") else null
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
        buildConfig = true
    }

    packaging {
        resources {
            excludes.add("/META-INF/{AL2.0,LGPL2.1}")
        }
    }
        androidResources {
        generateLocaleConfig = true
    }
    buildToolsVersion = "36.0.0"

    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
        // Robolectric reflects into JDK internals, blocked by default on Java 17+.
        unitTests.all {
            it.jvmArgs(
                "--add-opens=java.base/java.lang=ALL-UNNAMED",
                "--add-opens=java.base/java.util=ALL-UNNAMED",
                "--add-opens=java.base/java.io=ALL-UNNAMED",
                "--add-opens=java.base/java.net=ALL-UNNAMED",
                "--add-opens=java.base/java.security=ALL-UNNAMED",
                "--add-opens=java.base/java.text=ALL-UNNAMED",
                "--add-opens=java.base/jdk.internal.access=ALL-UNNAMED",
                "--add-opens=java.desktop/java.awt.font=ALL-UNNAMED",
                "--add-opens=jdk.compiler/com.sun.tools.javac.api=ALL-UNNAMED",
            )
        }
    }
}
kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}
configurations.configureEach {
    // Hilt 2.59.2 bundles kotlin-metadata-jvm:2.2.20 (max metadata 2.3.0).
    // Kotlin 2.3.x generates metadata 2.4.0, so force the matching version.
    resolutionStrategy.force("org.jetbrains.kotlin:kotlin-metadata-jvm:${libs.versions.kotlin.get()}")
}
dependencies {
    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    // ViewModel
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)

    // Room
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.ksp)

    // Material 3
    implementation(libs.androidx.material3)

    // Compose
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.compose.ui.tooling.preview)

    // AboutLibraries
    implementation(libs.aboutlibraries.compose.m3)
    aboutLibraries {
        export {
            outputFile = file("src/main/res/raw/aboutlibraries.json")
        }
    }

    // backup
    implementation(libs.gson)

    // DataStore
    implementation(libs.androidx.datastore.preferences)

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    // MockK pins ByteBuddy 1.18.2, which predates the Java 26+ Unsafe removal.
    testImplementation(libs.byte.buddy)
    testImplementation(libs.byte.buddy.agent)
    testImplementation(libs.robolectric)
}
