plugins {
    id("com.android.application") version "8.13.2"
    id("org.jetbrains.kotlin.android") version "2.3.0"
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.0"
}
android {
    namespace = "com.motionlab.tuning"
    compileSdk = 36
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "com.motionlab.tuning"
        minSdk = 31
        targetSdk = 35
        versionCode = 16
        versionName = "1.0.0"
    }
    buildFeatures { compose = true }
    sourceSets["main"].apply {
        manifest.srcFile("AndroidManifest.xml")
        java.setSrcDirs(listOf("src"))
        res.setSrcDirs(listOf("res"))
        assets.setSrcDirs(listOf("assets"))
    }
    signingConfigs {
        create("beta") {
            val key = providers.gradleProperty("curvexoSigningStore").orNull
            if (key != null) {
                storeFile = file(key)
                storePassword = providers.gradleProperty("curvexoSigningPassword").get()
                keyAlias = providers.gradleProperty("curvexoSigningAlias").get()
                keyPassword = storePassword
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            if (providers.gradleProperty("curvexoSigningStore").isPresent) {
                signingConfig = signingConfigs.getByName("beta")
            }
        }
        debug {
            if (providers.gradleProperty("curvexoSigningStore").isPresent) {
                signingConfig = signingConfigs.getByName("beta")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    compileOnly(files(providers.gradleProperty("xposedApiJar").orElse("libs/xposed-api-82.jar").get()))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material3:material3:1.5.0-alpha08")
    implementation("androidx.compose.material:material-icons-core:1.7.8")
}
