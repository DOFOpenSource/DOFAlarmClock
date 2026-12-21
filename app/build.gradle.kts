plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val holidayRemoteUrl = providers.gradleProperty("dofHolidayRemoteUrl")
    .orElse("")
    .get()
val escapedHolidayRemoteUrl = holidayRemoteUrl
    .replace("\\", "\\\\")
    .replace("\"", "\\\"")

val buildCounterFile = rootProject.file("build-counter.txt")
val currentBuildNumber = buildCounterFile.takeIf { it.exists() }
    ?.readText()?.trim()?.toIntOrNull() ?: 0
val nextBuildNumber = currentBuildNumber + 1

android {
    namespace = "org.dofopensource.dofalarmclock"
    compileSdk = 35

    defaultConfig {
        applicationId = "org.dofopensource.dofalarmclock"
        minSdk = 26
        targetSdk = 29
        versionCode = nextBuildNumber
        versionName = "0.0.1 Alpha (${nextBuildNumber.toString().padStart(6, '0')})"
        buildConfigField("String", "HOLIDAY_REMOTE_URL", "\"$escapedHolidayRemoteUrl\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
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

    tasks.configureEach {
        if (name == "assembleDebug" || name == "assembleRelease") {
            doFirst {
                buildCounterFile.writeText(nextBuildNumber.toString())
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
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
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.tooling.preview)
}
