plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.compiler)
}
kotlin {
    wasmJs {
        browser {
            commonWebpackConfig {
                outputFileName = "wardrobe-ai.js"
            }
        }
        binaries.executable()
    }
    sourceSets {
        wasmJsMain.get().resources.srcDir(layout.buildDirectory.dir("generated/webAssets"))
        wasmJsMain.dependencies {
            implementation(project(":shared"))
            implementation(libs.compose.ui)
            implementation(npm("onnxruntime-web", "1.30.0"))
            implementation(npm("@js-joda/timezone", "2.26.0"))
            implementation(devNpm("copy-webpack-plugin", "13.0.1"))
        }
    }
}
val webAssets by tasks.registering(Copy::class) {
    from(rootProject.layout.projectDirectory.dir("models")) {
        into("models")
    }
    from(rootProject.layout.projectDirectory.dir("licenses")) {
        into("licenses")
    }
    from(rootProject.layout.projectDirectory.dir("shared/src/wasmJsMain/resources"))
    into(layout.buildDirectory.dir("generated/webAssets"))
}
tasks.matching { it.name.contains("ProcessResources") }.configureEach {
    dependsOn(webAssets)
}

tasks.named<Sync>("wasmJsBrowserDistribution") {
    exclude("composeResources/**/*.onnx", "**/*.map")
    doLast {
        val destination = layout.buildDirectory.dir("dist/wasmJs/productionExecutable").get().asFile
        val manifest = destination.resolve("precache.json").readText()
        val version = Regex("\"version\":\"([^\"]+)\"").find(manifest)?.groupValues?.get(1) ?: error("Missing offline build version")
        val worker = destination.resolve("service-worker.js")
        worker.writeText(worker.readText().replace("__BUILD_VERSION__", version))
    }
}
