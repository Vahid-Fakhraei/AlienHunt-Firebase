plugins {
    id("com.android.library")
}

android {
    namespace = "io.github.alienhunt.auth"
    compileSdk {
        version = release(37)
    }
    defaultConfig {
        minSdk = 24
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    api(platform("com.google.firebase:firebase-bom:34.7.0"))
    api("com.google.firebase:firebase-common")
    implementation("com.google.firebase:firebase-auth")
    api("com.google.android.gms:play-services-tasks:18.4.0")
}
