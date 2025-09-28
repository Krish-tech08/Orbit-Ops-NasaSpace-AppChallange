import java.util.Properties
import java.io.FileInputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id("kotlin-kapt")
}

// Read API key from local.properties safely
val localPropertiesFile = rootProject.file("local.properties")
val localProperties = Properties()
if (localPropertiesFile.exists()) {
    localProperties.load(FileInputStream(localPropertiesFile))
}

android {
    namespace = "com.example.orbitops"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.orbitops"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            // Use getProperty to avoid null pointer if key is missing
            buildConfigField("String", "NASA_API_KEY", "\"${localProperties.getProperty("nasa.api.key", "")}\"")
            buildConfigField("String", "GROQ_API_KEY", "\"${localProperties.getProperty("groq.api.key", "")}\"")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("String", "NASA_API_KEY", "\"${localProperties.getProperty("nasa.api.key", "")}\"")
            buildConfigField("String", "GROQ_API_KEY", "\"${localProperties.getProperty("groq.api.key", "")}\"")

        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    // UI & Core
    implementation("com.facebook.shimmer:shimmer:0.5.0")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.animation)
    implementation("com.github.chrisbanes:PhotoView:2.3.0")
    implementation("de.hdodenhof:circleimageview:3.1.0")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3")

    // Networking (Retrofit)
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // Image Loading (Coil is used by DiscoveriesFragment)
    implementation("io.coil-kt:coil:2.6.0")
    // Your project also had Glide, which you can remove if you standardize on Coil
    implementation("com.github.bumptech.glide:glide:4.15.1")
    kapt("com.github.bumptech.glide:compiler:4.15.1")

    // Lifecycle & ViewModel (Required for DiscoveriesViewModel)
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.1")

    // Room Database (Required for DiscoveryEntity caching)
    val room_version = "2.6.1"

    implementation("androidx.room:room-runtime:$room_version")
    implementation("androidx.room:room-ktx:$room_version")
    kapt("androidx.room:room-compiler:$room_version")

    implementation("androidx.fragment:fragment-ktx:1.8.1")
    // Math utilities
    implementation("org.apache.commons:commons-math3:3.6.1")
    implementation("com.airbnb.android:lottie:6.6.6")
    // Test dependencies
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}

// This configuration resolves Guava conflicts and is good practice.
configurations.all {
    resolutionStrategy {
        force("com.google.guava:guava:32.1.3-android")
    }
}

