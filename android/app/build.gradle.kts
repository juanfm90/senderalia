plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// La app lleva dentro la misma web que se publica en GitHub Pages
val web by tasks.registering(Copy::class) {
    from(rootDir.parentFile) { include("index.html", "lib/**") }
    into(layout.buildDirectory.dir("web"))
}

android {
    namespace = "io.github.juanfm90.senderalia"
    compileSdk = 35
    defaultConfig {
        applicationId = "io.github.juanfm90.senderalia"
        minSdk = 26
        targetSdk = 35
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "1.$versionCode"
    }
    signingConfigs {
        // Llave de pruebas, pública a propósito: solo sirve para que las actualizaciones se instalen encima.
        // Antes de repartir la app, cámbiala por una llave privada guardada en los secretos de GitHub.
        create("pruebas") {
            storeFile = file("pruebas.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }
    buildTypes {
        release { signingConfig = signingConfigs.getByName("pruebas") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("web").get().asFile)
}

tasks.named("preBuild") { dependsOn(web) }

dependencies {
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.webkit:webkit:1.12.1")
}
