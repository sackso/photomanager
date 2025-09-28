plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.photomanager"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.photomanager"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
    }
}

dependencies {

    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.constraintlayout)
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)



    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)


        // 5.1 Google Maps SDK for Android
        implementation("com.google.android.gms:play-services-maps:18.2.0")
        // 마커 클러스터링을 위한 유틸리티 라이브러리
        implementation("com.google.maps.android:android-maps-utils:3.0.0")


        // 5.2 이미지 로드 라이브러리 (Glide 사용)
        implementation("com.github.bumptech.glide:glide:4.16.0")
        // Kotlin DSL에서는 KSP(Kotlin Symbol Processing) 또는 Kapt 설정을 통해 annotationProcessor를 대체합니다.
        // Java 기반 개발이므로, annotationProcessor를 사용하려면 build.gradle.kts 상단에
        // 'kotlin-kapt' 플러그인을 적용하고 kapt("...")를 사용하거나,
        // Java Annotation Processor를 직접 설정해야 합니다.
        // 여기서는 Glide의 컴파일러 의존성을 annotationProcessor로 직접 추가합니다.
        // 주의: project 수준 build.gradle.kts에 'kotlin-kapt' 플러그인이 선언되어 있어야 할 수 있습니다.
        annotationProcessor("com.github.bumptech.glide:compiler:4.16.0")


        // 5.4 Room Persistence Library (이미지 설명을 위한 DB)
        val roomVersion = "2.6.1"
        implementation("androidx.room:room-runtime:$roomVersion")
        annotationProcessor("androidx.room:room-compiler:$roomVersion")
        // 주의: Room 역시 annotationProcessor를 사용하므로,
        // project 수준 build.gradle.kts에 'kotlin-kapt' 플러그인이 선언되어 있어야 할 수 있습

}