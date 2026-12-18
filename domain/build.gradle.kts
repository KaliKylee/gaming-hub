import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Módulo Kotlin puro: nada de Android aqui, para poder testar sem emulador.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    api(libs.kotlinx.coroutines.core)
    implementation(libs.javax.inject)
    // Só para ler o catalog.json (CatalogJson).
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}
