/*
 * Copyright 2025 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

val isCI = rootProject.extra["isCI"] as? Boolean ?: false

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.secrets.gradle.plugin)
}

android {
    lint {
        sarifOutput = layout.buildDirectory.file("reports/lint-results.sarif").get().asFile
    }
    namespace = "com.example.maps3dkotlin"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "com.example.maps3dkotlin"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.18.0" // x-release-please-version

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        manifestPlaceholders["MAPS3D_API_KEY"] = "DEFAULT_API_KEY"
        manifestPlaceholders["PLACES_API_KEY"] = "DEFAULT_API_KEY"

        buildConfigField("Boolean", "IS_CI", "${isCI}")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

// Align kotlinx-serialization-json between debugRuntimeClasspath and maps-testing-visual.
configurations.configureEach {
    resolutionStrategy {
        force(libs.kotlinx.serialization.json)
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    testImplementation(libs.junit) // "junit:junit:4.13.2"
    testImplementation(libs.json) // "org.json:json:20251224"
    testImplementation(libs.robolectric) // "org.robolectric:robolectric:4.16.1"
    testImplementation(libs.maps3d.testing.robolectric)
    testImplementation(libs.androidx.core) // "androidx.test:core:1.7.0"
    testImplementation(libs.google.truth) // "com.google.truth:truth:1.4.5"
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.uiautomator)
    androidTestImplementation(libs.maps.testing.visual) {
        // Exclude maps-testing-golden to avoid pulling 2D play-services-maps and newer Compose UI.
        exclude(group = "com.google.maps.android", module = "maps-testing-golden")
    }
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    androidTestImplementation(libs.google.truth)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    implementation(libs.play.services.base) // "com.google.android.gms:play-services-base:18.10.0"
    implementation(project(":Maps3DSamples:ApiDemos:common"))
}

secrets {
    // Only set propertiesFileName if the file exists to avoid FileNotFoundException in CI
    val secretsFile = rootProject.file("secrets.properties")
    if (secretsFile.exists()) {
        propertiesFileName = "secrets.properties"
    }
    defaultPropertiesFileName = "local.defaults.properties"
}

tasks.register<Exec>("installAndLaunch") {
    description = "Installs and launches the demo app."
    group = "install"
    dependsOn("installDebug")
    // Retrieve the absolute path of adb from the Android extension to avoid reliance on system PATH.
    commandLine(android.adbExecutable.absolutePath, "shell", "am", "start", "-n", "com.example.maps3dkotlin/.mainactivity.MainActivity")
}
