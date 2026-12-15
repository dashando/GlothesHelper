const path = require("path")
const crypto = require("crypto")
const CopyWebpackPlugin = require("copy-webpack-plugin")
const runtimeDirectory = path.dirname(require.resolve("onnxruntime-web"))
const runtimeFiles = ["ort.wasm.min.js", "ort-wasm-simd-threaded.mjs", "ort-wasm-simd-threaded.wasm"]
config.plugins.push(new CopyWebpackPlugin({patterns: runtimeFiles.map(name => ({from: path.join(runtimeDirectory, name), to: `runtime/${name}`}))}))
config.plugins.push({
    apply(compiler) {
        compiler.hooks.thisCompilation.tap("ClothesHelperOffline", compilation => {
            compilation.hooks.processAssets.tap({name: "ClothesHelperOffline", stage: compiler.webpack.Compilation.PROCESS_ASSETS_STAGE_REPORT}, () => {
                for (const name of Object.keys(compilation.assets)) {
                    if (name.startsWith("composeResources/") && name.endsWith(".onnx")) compilation.deleteAsset(name)
                }
                const generatedAssets = Object.keys(compilation.assets).filter(name => !name.endsWith(".map") && !name.endsWith(".onnx") && name !== "service-worker.js" && name !== "precache.json").sort()
                const assets = [...generatedAssets, "index.html", "clotheshelper-bridge.js", "recognition-worker.js", "models/manifest.json", "licenses/NOTICE.txt", "licenses/MobileCLIP-MODELS.txt", "licenses/U2Net.txt", "licenses/ONNXRuntime.txt", "composeResources/dev.hawk0f.clotheshelper.resources/files/models/categories.json"]
                const hash = crypto.createHash("sha256")
                for (const name of generatedAssets) hash.update(compilation.assets[name].source())
                for (const name of ["clotheshelper-bridge.js", "recognition-worker.js", "service-worker.js"]) hash.update(require("fs").readFileSync(path.resolve(__dirname, "../../../../shared/src/wasmJsMain/resources", name)))
                hash.update(require("fs").readFileSync(path.resolve(__dirname, "../../../../models/manifest.json")))
                hash.update(require("fs").readFileSync(path.resolve(__dirname, "../../../../webApp/src/wasmJsMain/resources/index.html")))
                for (const name of ["NOTICE.txt", "MobileCLIP-MODELS.txt", "U2Net.txt", "ONNXRuntime.txt"]) hash.update(require("fs").readFileSync(path.resolve(__dirname, "../../../../licenses", name)))
                compilation.emitAsset("precache.json", new compiler.webpack.sources.RawSource(JSON.stringify({version: hash.digest("hex").slice(0, 16), assets})))
            })
        })
    }
})
