import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    // Mide que porcentaje del codigo ejecutan las pruebas
    jacoco
}

jacoco {
    toolVersion = "0.8.12"
}

/**
 * Hace visible cada prueba en la terminal.
 *
 * Por defecto Gradle solo imprime "BUILD SUCCESSFUL" y hay que ir a
 * buscar el informe HTML para saber que se ejecuto. Para la defensa
 * hace falta lo contrario: que se vea el nombre de cada prueba y su
 * resultado mientras corren.
 *
 * No se activa showStandardStreams: MockK escribe trazas internas en
 * la salida de error aunque la prueba pase, y llenan la pantalla de
 * ruido que parece un fallo sin serlo.
 */
tasks.withType<Test>().configureEach {
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }

    // Resumen al final: cuantas pasaron, cuantas fallaron
    addTestListener(object : TestListener {
        override fun beforeSuite(suite: TestDescriptor) {}
        override fun beforeTest(test: TestDescriptor) {}
        override fun afterTest(test: TestDescriptor, result: TestResult) {}
        override fun afterSuite(suite: TestDescriptor, result: TestResult) {
            // suite.parent == null solo en el nodo raiz: asi el resumen
            // se imprime una vez y no por cada clase de prueba
            if (suite.parent == null) {
                println(
                    "\nRESUMEN: ${result.testCount} pruebas - " +
                        "${result.successfulTestCount} pasaron, " +
                        "${result.failedTestCount} fallaron, " +
                        "${result.skippedTestCount} omitidas"
                )
            }
        }
    })
}

/**
 * Informe de cobertura de las pruebas unitarias.
 *
 * Se corre con:  ./gradlew jacocoTestReport
 * El resultado queda en: app/build/reports/jacoco/jacocoTestReport/html/index.html
 *
 * Mide la LOGICA, no la interfaz. Quedan fuera a proposito:
 *
 *  - ui/views: son Composables. Una prueba unitaria no los puede
 *    ejecutar; eso se hace con pruebas instrumentadas, que corren en un
 *    emulador. Incluirlos aqui solo diluiria el numero sin decir nada
 *    sobre la calidad de las pruebas.
 *
 *  - Lo generado: Room escribe los *_Impl, Compose los
 *    ComposableSingletons y las lambdas. Nadie escribio ese codigo, asi
 *    que medir si esta probado no tiene sentido.
 */
tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn("testDebugUnitTest")
    group = "verification"
    description = "Cobertura de las pruebas unitarias sobre la logica de la app"

    reports {
        html.required.set(true)
        xml.required.set(true)
    }

    val generadoOInterfaz = listOf(
        "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*",
        "**/*_Impl*.*",                 // Room
        "**/*_Factory*.*",
        "**/ComposableSingletons*.*",   // Compose
        "**/*ComposableLambda*.*",
        "**/*\$\$inlined*.*",
        "**/ui/views/**",               // Composables
        // Mismo caso: el login y el registro de proveedor declaran el
        // paquete ui.ui.view aunque viven en ui/views. Tambien son
        // Composables, asi que tampoco cuentan.
        "**/ui/ui/view/**",
        "**/ui/theme/**",
        "**/MainActivity*.*",           // punto de entrada, no logica
        "**/navigation/**",             // declaracion de rutas, no logica
    )

    classDirectories.setFrom(
        files(
            fileTree(layout.buildDirectory) {
                include(
                    "intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes/**/*.class",
                    "tmp/kotlin-classes/debug/**/*.class"
                )
                exclude(generadoOInterfaz)
            }
        )
    )

    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(
        fileTree(layout.buildDirectory) { include("**/testDebugUnitTest.exec") }
    )
}

/*
 * Datos de la firma del APK de release.
 *
 * Las claves del .jks NO se escriben en este archivo: viven en
 * keystore.properties, que esta en .gitignore y por eso no llega a
 * GitHub. Hay una plantilla en keystore.properties.example.
 *
 * Si el archivo no existe (por ejemplo en el equipo de un companero que
 * solo quiere correr la app), el proyecto sigue compilando: el release
 * sale sin firmar y el debug no se ve afectado.
 */
val propiedadesDeFirma = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

android {
    namespace = "cl.duoc.costostock"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "cl.duoc.costostock"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        /*
         * Direccion del microservicio de proveedores (EC2 en AWS).
         *
         * Se lee de BuildConfig.URL_PROVEEDORES en ClienteProveedores, asi
         * cambiar de servidor no obliga a tocar codigo Kotlin. Por defecto
         * usa la IP elastica del EC2. Para apuntar a otro servidor sin editar
         * este archivo:  ./gradlew assembleDebug -PurlProveedores=http://IP:8082/
         *
         * Debe terminar en "/": lo exige Retrofit.
         */
        val urlProveedores = (project.findProperty("urlProveedores") as String?)
            ?: "http://100.50.35.181:8082/"
        buildConfigField("String", "URL_PROVEEDORES", "\"$urlProveedores\"")
    }

    signingConfigs {
        create("release") {
            if (propiedadesDeFirma.isNotEmpty()) {
                storeFile = rootProject.file(propiedadesDeFirma.getProperty("storeFile"))
                storePassword = propiedadesDeFirma.getProperty("storePassword")
                keyAlias = propiedadesDeFirma.getProperty("keyAlias")
                keyPassword = propiedadesDeFirma.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
            // Solo se firma si existe keystore.properties (ver arriba)
            if (propiedadesDeFirma.isNotEmpty()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        // Genera BuildConfig.DEBUG, que usa ClienteRetrofit para no
        // imprimir las respuestas de red en una compilacion de release.
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // Navegación entre pantallas
    implementation(libs.androidx.navigation.compose)
    // Persistencia local de la sesión y las preferencias
    implementation(libs.androidx.datastore.preferences)
    // Serializa objetos a JSON para poder guardarlos en DataStore
    implementation(libs.gson)
    // Permite usar viewModel() dentro de un Composable (MVVM)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    // Recurso nativo: ubicacion del dispositivo (GPS, antenas y wifi)
    implementation(libs.play.services.location)

    // Persistencia local en SQLite
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Carga de imagenes desde URL
    implementation(libs.coil.compose)

    // Genera el QR del código de retiro (Java puro, sin cámara ni permisos)
    implementation(libs.zxing.core)

    // Cliente HTTP para consumir la API externa (Open Food Facts) y,
    // mas adelante, los microservicios propios en Spring Boot.
    implementation(libs.retrofit)
    // Convierte el JSON de la respuesta a objetos Kotlin. Usa Gson, que
    // ya estaba en el proyecto para DataStore y para leer los assets.
    implementation(libs.retrofit.converter.gson)
    // Imprime en Logcat lo que se envia y se recibe.
    //
    // Va en implementation y no en debugImplementation porque
    // ClienteRetrofit vive en src/main y se compila en las dos
    // variantes: con debugImplementation la libreria no existe en el
    // classpath de release y :app:compileReleaseKotlin no encuentra
    // HttpLoggingInterceptor.
    //
    // No expone datos en release: ClienteRetrofit deja el nivel en
    // NONE cuando BuildConfig.DEBUG es false, asi que el interceptor
    // viaja en el APK pero no escribe nada en el log del telefono.
    implementation(libs.okhttp.logging.interceptor)

    testImplementation(libs.junit)
    // Dobles de prueba: permiten probar ViewModel y Repository sin Room
    // ni Android, que es lo que exige la pauta de la evaluacion.
    testImplementation(libs.mockk)
    // runTest y TestDispatcher: ejecutan corrutinas de forma determinista
    testImplementation(libs.kotlinx.coroutines.test)
    // Para verificar lo que emite un Flow paso a paso
    testImplementation(libs.turbine)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
}