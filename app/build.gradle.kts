// Configuración del módulo "app": la aplicación en sí.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization) // Para las copias de seguridad en JSON
    alias(libs.plugins.ksp) // Necesario para que Room genere su código
}

android {
    namespace = "com.personal.finanzas"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.personal.finanzas"
        minSdk = 26 // Android 8.0 o superior (permite usar java.time para fechas)
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        // Necesario para las pruebas que se ejecutan en el teléfono o el emulador
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    /*
     * Firma para uso personal.
     *
     * Android exige que todo APK esté firmado para poder instalarse. Aquí se usa
     * la clave de depuración que crea Android Studio, cuya contraseña es pública
     * y conocida ("android"): no es un secreto, sirve para instalar la app en tu
     * propio teléfono. Si algún día quisieras publicarla en Play Store,
     * tendrías que crear tu propia clave desde
     * Build → Generate Signed App Bundle / APK.
     */
    signingConfigs {
        create("personal") {
            storeFile = File(System.getProperty("user.home"), ".android/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            // Sin minificar: el código se instala tal como lo escribimos,
            // así no hay sorpresas con Room ni con las copias de seguridad.
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("personal")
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
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
}

// Room guarda aquí el esquema de la base de datos (útil para futuras migraciones)
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // Básicas de Android
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    // Jetpack Compose + Material 3
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    // MVVM: ViewModel para Compose y lectura de Flows
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    // Navegación entre pantallas
    implementation(libs.androidx.navigation.compose)

    // Room: base de datos local
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // JSON para las copias de seguridad
    implementation(libs.kotlinx.serialization.json)

    // Pruebas automáticas que corren en el PC (carpeta app/src/test)
    testImplementation(libs.junit)

    // Pruebas que corren en el teléfono o emulador (carpeta app/src/androidTest).
    // Se usan para comprobar las migraciones de la base de datos.
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.testing)
}
