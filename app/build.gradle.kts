import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.kapt")
}

val releaseSigningProperties = Properties().apply {
    val propertiesFile = rootProject.file("local.properties")
    if (propertiesFile.isFile) propertiesFile.inputStream().use { load(it) }
}
val releaseStoreFile = providers.environmentVariable("DAWI_RELEASE_STORE_FILE").orNull
    ?: releaseSigningProperties.getProperty("DAWI_RELEASE_STORE_FILE")
val releaseStorePassword = providers.environmentVariable("DAWI_RELEASE_STORE_PASSWORD").orNull
    ?: releaseSigningProperties.getProperty("DAWI_RELEASE_STORE_PASSWORD")
val releaseKeyAlias = providers.environmentVariable("DAWI_RELEASE_KEY_ALIAS").orNull
    ?: releaseSigningProperties.getProperty("DAWI_RELEASE_KEY_ALIAS")
val releaseKeyPassword = providers.environmentVariable("DAWI_RELEASE_KEY_PASSWORD").orNull
    ?: releaseSigningProperties.getProperty("DAWI_RELEASE_KEY_PASSWORD")
val hasReleaseSigningCredentials = listOf(
    releaseStoreFile,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
).all { !it.isNullOrBlank() }

android {
    namespace = "com.dawi.player"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dawi.player"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.2.0"
    }

    kapt {
        arguments {
            arg("room.schemaLocation", "$projectDir/schemas")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }

        signingConfigs {
            create("release") {
                if (hasReleaseSigningCredentials) {
                    storeFile = rootProject.file(checkNotNull(releaseStoreFile))
                    storePassword = releaseStorePassword
                    keyAlias = releaseKeyAlias
                    keyPassword = releaseKeyPassword
                }
            }
        }

        buildTypes {
            release {
                isMinifyEnabled = true
                isShrinkResources = true
                proguardFiles(
                    getDefaultProguardFile("proguard-android-optimize.txt"),
                    "proguard-rules.pro",
                )
                if (hasReleaseSigningCredentials) {
                    signingConfig = signingConfigs.getByName("release")
                } else {
                    logger.warn("DAWI release APK will be unsigned. Configure DAWI_RELEASE_* credentials in the environment or local.properties.")
                }
            }
        }

        splits {
            abi {
                isEnable = true
                reset()
                include("arm64-v8a")
                isUniversalApk = true
            }
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.animation:animation")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-session:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    implementation("com.google.zxing:core:3.5.4")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0") {
        exclude(group = "com.google.zxing", module = "core")
    }

    implementation("com.google.android.filament:filament-android:1.72.1")
    implementation("com.google.android.filament:gltfio-android:1.72.1")
    implementation("com.google.android.filament:filament-utils-android:1.72.1")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
