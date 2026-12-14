plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "io.github.thenorthsolo.insetkit.sample"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.thenorthsolo.insetkit.sample"
        minSdk = 23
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
    implementation(project(":insetkit"))
    implementation(libs.androidx.activity)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.recyclerview)
    implementation(libs.material)
}
