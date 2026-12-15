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
        exclude("*.part*")
    }
    from(rootProject.layout.projectDirectory.dir("licenses")) {
        into("licenses")
    }
    from(rootProject.layout.projectDirectory.dir("shared/src/wasmJsMain/resources"))
    into(layout.buildDirectory.dir("generated/webAssets"))
    doLast {
        val target = layout.buildDirectory.file("generated/webAssets/models/mobileclip2_s0.onnx").get().asFile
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
