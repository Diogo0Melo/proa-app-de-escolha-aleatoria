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
        versionCode = 5
        versionName = "0.12.12-alpha.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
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
    //noinspection WrongGradleMethod
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }
    buildFeatures {
        compose = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// Orçamento de teste: tripwire de dano silencioso, não cobertura.
// Se estourar, remove o caso de menor risco — não suba o limite.
tasks.register("verifyTestBudget") {
    val testRoot = layout.projectDirectory.dir("src/test/java").asFile
    val budget = 60                                    // <-- orçamento fechado (doc/prática)
    doLast {
        val count = testRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .sumOf { file ->
                Regex("""(?m)^\s*@Test\b""").findAll(file.readText()).count()
            }
        check(count <= budget) {
            "Suíte com $count casos; o orçamento é $budget. Remova cobertura, não aumente o limite."
        }
        println("Orçamento de teste ok: $count/$budget")
    }
}

tasks.named("check") {
    dependsOn("verifyTestBudget")
}

dependencies {
    implementation(libs.androidx.activity.compose)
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
    testImplementation(libs.mockwebserver)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

tasks.withType<Test>().configureEach {
    val srcDir = layout.projectDirectory.dir("src/main")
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
        val validLines = srcDir.asFile.walkTopDown()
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

        val total = executedTests.get()
        val maxBudget = ((validLines + 199) / 200 + 1).coerceAtLeast(10)

        println("📊 Test Budget: $total / $maxBudget testes ($validLines linhas úteis)")

        if (total > maxBudget) {
            throw GradleException(
                """
                LIMITE DE TESTES EXCEDIDO: $total executados, mas o teto atual é $maxBudget ($validLines linhas / 200).
                Ação obrigatória: Remova testes antigos de menor risco para abrir vaga ou peça aprovação humana antes de alterar o divisor.
                """.trimIndent()
            )
        }
    }
}
