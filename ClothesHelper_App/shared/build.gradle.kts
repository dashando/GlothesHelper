import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.cocoapods)
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
}

kotlin {
    android {
        namespace = "dev.hawk0f.clotheshelper.shared"
        compileSdk = 37
        minSdk = 26
        androidResources.enable = true
        withHostTest {}
        compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
    }
    jvm()
    wasmJs {
        browser()
    }
    iosArm64()
    iosSimulatorArm64()
    cocoapods {
        version = "1.0"
        summary = "ClothesHelper shared UI and offline recognition"
        homepage = "https://example.com/clotheshelper"
        ios.deploymentTarget = "16.0"
        podfile = project.file("../iosApp/Podfile")
        framework {
            baseName = "ClothesHelper"
            isStatic = true
        }
        pod("onnxruntime-objc") {
            version = "1.30.0"
        }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.resources)
            implementation(libs.coroutines)
            implementation(libs.serialization)
            implementation(libs.datetime)
            implementation(libs.lifecycle.viewmodel)
            implementation(libs.lifecycle.runtime)
            implementation(libs.navigation)
            implementation(libs.ktor.core)
            implementation(libs.ktor.json)
            implementation(libs.ktor.negotiation)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
            implementation("io.ktor:ktor-client-mock:3.6.0")
        }
        val persistedMain by creating {
            dependsOn(commonMain.get())
            dependencies {
                implementation(libs.room.runtime)
                implementation(libs.sqlite)
            }
        }
        val javaMain by creating {
            dependsOn(persistedMain)
        }
        androidMain {
            dependsOn(javaMain)
            dependencies {
                implementation(libs.activity)
                implementation(libs.ktor.okhttp)
                implementation(libs.onnx.android)
            }
        }
        jvmMain {
            dependsOn(javaMain)
            dependencies {
                implementation(libs.ktor.okhttp)
                implementation(libs.onnx.jvm)
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.11.0")
            }
        }
        val iosMain by creating {
            dependsOn(persistedMain)
            dependencies {
                implementation(libs.ktor.darwin)
            }
        }
        iosArm64Main.get().dependsOn(iosMain)
        iosSimulatorArm64Main.get().dependsOn(iosMain)
        val iosTest by creating {
            dependsOn(commonTest.get())
        }
        iosSimulatorArm64Test.get().dependsOn(iosTest)
        iosArm64Test.get().dependsOn(iosTest)
        wasmJsMain.dependencies {
            implementation(libs.ktor.js)
        }
    }
    compilerOptions.freeCompilerArgs.add("-Xexpect-actual-classes")
}
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
dependencies {
    add("kspAndroid", libs.room.compiler)
    add("kspJvm", libs.room.compiler)
    add("kspIosArm64", libs.room.compiler)
    add("kspIosSimulatorArm64", libs.room.compiler)
}
compose.resources {
    publicResClass = true
    packageOfResClass = "dev.hawk0f.clotheshelper.resources"
    customDirectory(sourceSetName = "commonMain", directoryProvider = layout.buildDirectory.dir("generated/modelResources"))
}
val syncModels by tasks.registering(Copy::class) {
    from(rootProject.layout.projectDirectory.dir("models")) {
        into("files/models")
        exclude("*.part*")
    }
    from(rootProject.layout.projectDirectory.dir("licenses")) { into("files/licenses") }
    from(project.layout.projectDirectory.dir("src/commonMain/composeResources/files/demo")) { into("files/demo") }
    from(project.layout.projectDirectory.dir("src/commonMain/composeResources/files/trends")) { into("files/trends") }
    into(layout.buildDirectory.dir("generated/modelResources"))
    doLast {
        val target = layout.buildDirectory.file("generated/modelResources/files/models/mobileclip2_s0.onnx").get().asFile
        if (!target.exists()) {
            val parts = rootProject.layout.projectDirectory.dir("models").asFile
                .listFiles { _, name -> name.startsWith("mobileclip2_s0.onnx.part") }
                ?.sortedBy { it.name }
                .orEmpty()
            if (parts.isNotEmpty()) {
                target.parentFile.mkdirs()
                target.outputStream().use { out -> parts.forEach { part -> part.inputStream().use { it.copyTo(out) } } }
            }
        }
    }
}
tasks.matching { it.name.contains("Resources") || it.name.startsWith("generateComposeRes") }.configureEach {
    dependsOn(syncModels)
}

providers.gradleProperty("localLlvmHome").orNull?.let { llvmHome ->
    kotlin.targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget>().configureEach {
        compilerOptions.freeCompilerArgs.add("-Xoverride-konan-properties=llvmHome.macos_arm64=$llvmHome")
        compilations.configureEach {
            cinterops.configureEach {
                extraOpts("-Xoverride-konan-properties", "llvmHome.macos_arm64=$llvmHome")
            }
        }
    }
}

kotlin.targets.withType<org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget>().configureEach {
    binaries.configureEach {
        linkerOpts("-framework", "Network")
    }
}
