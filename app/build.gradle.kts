plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room3)
}

// A chave de assinatura vem de variáveis de ambiente (GitHub Secrets).
// Ela nunca fica gravada no repositório.
fun env(name: String): String? = providers.environmentVariable(name).orNull?.takeIf { it.isNotBlank() }

val keystoreFile = env("KEYSTORE_FILE")
val hasFixedKey = keystoreFile != null

android {
    namespace = "io.github.kalikylee.gaminghub"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "io.github.kalikylee.gaminghub"
        minSdk = 26
        targetSdk = 37
        // Cresce a cada build no GitHub, para o Android aceitar a atualização.
        versionCode = env("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionName = "0.1.0"
        buildConfigField("boolean", "HAS_FIXED_KEY", "$hasFixedKey")
        // De onde o app baixa o catálogo de ports (catalog.json e catalog.json.sig).
        buildConfigField(
            "String",
            "CATALOG_BASE_URL",
            "\"https://raw.githubusercontent.com/KaliKylee/gaming-hub/main/app/src/main/assets/catalog\"",
        )
    }

    signingConfigs {
        if (hasFixedKey) {
            create("fixed") {
                storeFile = file(keystoreFile!!)
                storePassword = env("KEYSTORE_PASSWORD")
                keyAlias = env("KEY_ALIAS")
                keyPassword = env("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Sem chave fixa, usa a de depuração só para o APK poder ser instalado.
            signingConfig = signingConfigs.getByName(if (hasFixedKey) "fixed" else "debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// Guarda o desenho do banco de cada versão, usado para migrar sem perder dados.
room3 {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(project(":domain"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.navigation.suite)
    implementation(libs.androidx.activity.compose)

    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room3.runtime)
    implementation(libs.androidx.sqlite.framework)
    ksp(libs.androidx.room3.compiler)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    // Só para exibir as capas guardadas no aparelho (sem rede).
    implementation(libs.coil.compose)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.core)
}
