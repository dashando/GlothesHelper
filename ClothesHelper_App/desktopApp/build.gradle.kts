plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.compiler)
}
dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)
}
kotlin.compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
compose.desktop {
    application {
        mainClass = "dev.hawk0f.clotheshelper.MainKt"
        nativeDistributions {
            targetFormats(org.jetbrains.compose.desktop.application.dsl.TargetFormat.Dmg, org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi, org.jetbrains.compose.desktop.application.dsl.TargetFormat.Deb)
            packageName = "WARDROBE-AI"
            packageVersion = "1.0.0"
            description = "WARDROBE-AI — Система интеллектуального подбора одежды (Умный гардероб)"
            vendor = "ГУАП Кафедра 41"
            modules("java.sql")
            windows {
                menuGroup = "WARDROBE-AI"
                shortcut = true
                dirChooser = true
                perUserInstall = true
                upgradeUuid = "b8c4e3e0-5c17-4e7a-9b2e-94a1f6d02101"
            }
            macOS {
                bundleID = "dev.hawk0f.wardrobeai"
            }
            linux {
                packageName = "wardrobe-ai"
            }
        }
    }
}

dependencies {
    implementation(libs.serialization)
    implementation(libs.coroutines)
}
tasks.register<JavaExec>("evaluateRecognition") {
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("dev.hawk0f.clotheshelper.RecognitionEvaluation")
    args(providers.gradleProperty("evaluationDir").getOrElse(rootProject.layout.buildDirectory.dir("evaluation").get().asFile.absolutePath))
}
