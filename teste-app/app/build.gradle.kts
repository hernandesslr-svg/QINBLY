plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "app.qinbly.teste"
    compileSdk = 35

    defaultConfig {
        // applicationId diferente do app de verdade: os dois ficam instalados lado a lado.
        applicationId = "app.qinbly.teste"
        minSdk = 26
        targetSdk = 35
        // O CI manda o número da execução: cada APK novo tem versionCode maior, então o Android sempre aceita como atualização.
        versionCode = (project.findProperty("versionCode") as String?)?.toIntOrNull() ?: 1
        versionName = (project.findProperty("versionName") as String?) ?: "teste-0.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    // Se o CI entregar a chave de assinatura (mesma do app original), o APK sai com ela:
    // assim o "Entrar com Google" reconhece o app. Sem a chave, assina com a de depuração.
    signingConfigs {
        create("shared") {
            val path = System.getenv("QINBLY_KEYSTORE_PATH")
            if (!path.isNullOrBlank()) {
                storeFile = file(path)
                storePassword = System.getenv("QINBLY_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("QINBLY_KEY_ALIAS")
                keyPassword = System.getenv("QINBLY_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        getByName("debug") {
            if (!System.getenv("QINBLY_KEYSTORE_PATH").isNullOrBlank()) signingConfig = signingConfigs.getByName("shared")
        }
    }

    buildFeatures { compose = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("com.google.android.gms:play-services-auth:21.3.0")
}
