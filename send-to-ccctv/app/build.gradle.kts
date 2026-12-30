plugins {
    id("com.android.application")
}

android {
    namespace = "de.mrwonko.send_to_ccctv"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "de.mrwonko.send_to_ccctv"
        minSdk = 34
        // Targeting 37 requires asking for ACCESS_LOCAL_NETWORK
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    // Android's own version only throws in unit tests
    testImplementation("org.json:json:20250517")
}
