plugins {
    id("com.android.application")
}

android {
    namespace = "com.ex.ex"
    compileSdk = 33

    defaultConfig {
        applicationId = "com.ex.ex"
        minSdk = 21
        targetSdk = 33
        versionCode = 2
        versionName = "2.0"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    // AndroidX Core
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.9.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    
    // CameraX - نفس الإصدار (لن نغيره)
    val cameraxVersion = "1.3.0-alpha04"
    implementation("androidx.camera:camera-core:${cameraxVersion}")
    implementation("androidx.camera:camera-camera2:${cameraxVersion}")
    implementation("androidx.camera:camera-lifecycle:${cameraxVersion}")
    implementation("androidx.camera:camera-view:${cameraxVersion}")
    
    // ExifInterface لمعالجة البيانات الوصفية للصور
    implementation("androidx.exifinterface:exifinterface:1.3.6")
    
    // Activity
    implementation("androidx.activity:activity:1.7.2")
    
    // Preferences
    implementation("androidx.preference:preference:1.2.0")

    // OpenStreetMap (osmdroid) & OSMBonusPack
    implementation("org.osmdroid:osmdroid-android:6.1.18")
    implementation("com.github.MKergall:osmbonuspack:6.9.0")

    // Google Play Services for Location
    implementation("com.google.android.gms:play-services-location:21.0.1")

    // Color Picker & UI Components
    implementation("com.github.skydoves:colorpickerview:2.2.4")
    implementation("androidx.recyclerview:recyclerview:1.3.0")
    implementation("androidx.recyclerview:recyclerview-selection:1.1.0")
    
    // Room Database
    implementation("androidx.room:room-runtime:2.5.2")
    annotationProcessor("androidx.room:room-compiler:2.5.2")
    
    // WorkManager
    implementation("androidx.work:work-runtime:2.8.1")
    
    // LiveData وViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.6.1")
    implementation("androidx.lifecycle:lifecycle-livedata:2.6.1")
    implementation("androidx.lifecycle:lifecycle-runtime:2.6.1")
    
    // Coroutines (للعمليات الخلفية)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.6.4")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.6.4")

    // JSON Parsing
    implementation("com.google.code.gson:gson:2.10.1")

    // Kotlin stdlib (للتوافق)
    constraints {
        implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk7:1.8.0") {
            because("kotlin-stdlib-jdk7 is now a part of kotlin-stdlib")
        }
        implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk8:1.8.0") {
            because("kotlin-stdlib-jdk8 is now a part of kotlin-stdlib")
        }
    }
}
