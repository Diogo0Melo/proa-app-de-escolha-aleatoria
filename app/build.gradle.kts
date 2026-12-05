plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.ogos.apprandomizador"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.ogos.apprandomizador"
        minSdk = 27
        targetSdk = 34
        versionCode = 1
        versionName = "0.21.0-alpha.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    //noinspection WrongGradleMethod
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    buildFeatures {
        compose = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.biometric)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended.android)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.datastore)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.androidx.compose.ui.text)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// Orçamento de teste: tripwire de dano silencioso, não cobertura.
// Fórmula única: linhas úteis de src/main / 200 + 1 (piso 10).
// Se estourar, remove o caso de menor risco — não suba o limite.
val usefulSourceLines: Int by lazy {
    layout.projectDirectory.dir("src/main").asFile.walkTopDown()
        .filter { it.isFile && (it.extension == "kt" || it.extension == "java") }
        .sumOf { sourceFile ->
            sourceFile.readLines().count { line ->
                val trimmed = line.trim()
                trimmed.isNotEmpty() &&
                    !trimmed.startsWith("//") &&
                    !trimmed.startsWith("/*") &&
                    !trimmed.startsWith("*") &&
                    !trimmed.startsWith("import ") &&
                    !trimmed.startsWith("package ")
            }
        }
}

tasks.withType<Test>().configureEach {
    val executedTests = objects.property<Long>().convention(0L)

    addTestListener(object : TestListener {
        override fun beforeSuite(suite: TestDescriptor) {}
        override fun beforeTest(testDescriptor: TestDescriptor) {}
        override fun afterTest(testDescriptor: TestDescriptor, result: TestResult) {}
        override fun afterSuite(suite: TestDescriptor, result: TestResult) {
            if (suite.parent == null) {
                executedTests.set(result.testCount)
            }
        }
    })

    doLast {
        val validLines = usefulSourceLines
        val total = executedTests.get()
        val maxBudget = ((validLines + 199) / 200 + 1).coerceAtLeast(10)

        println("📊 Test Budget: $total / $maxBudget testes ($validLines linhas úteis)")

        if (total > maxBudget) {
            throw GradleException(
                """
                LIMITE DE TESTES EXCEDIDO: $total executados, mas o teto atual é $maxBudget.
                Fórmula: linhas úteis de src/main / 200 + 1 (piso 10), com $validLines linhas contadas.
                Ação obrigatória: remova testes antigos de menor risco para abrir vaga ou peça aprovação humana antes de alterar a fórmula.
                """.trimIndent()
            )
        }
    }
}
