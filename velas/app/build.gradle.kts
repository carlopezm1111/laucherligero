plugins {
    id("com.android.application")
}

// La compilación en la nube pone el número de versión (-PappVersionCode=N).
val appVersionCode = (project.findProperty("appVersionCode") as String?)?.toIntOrNull() ?: 1
// Llave de firma fija (secreto del repositorio). Sin ella se usa la llave de pruebas.
val keystorePath: String? = System.getenv("KEYSTORE_PATH")

android {
    namespace = "com.velaslamour.launcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.velaslamour.launcher"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = "1.$appVersionCode"
    }

    signingConfigs {
        if (keystorePath != null) {
            create("fija") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfigs.findByName("fija")?.let { signingConfig = it }
        }
        getByName("release") {
            isMinifyEnabled = false
            signingConfigs.findByName("fija")?.let { signingConfig = it }
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
