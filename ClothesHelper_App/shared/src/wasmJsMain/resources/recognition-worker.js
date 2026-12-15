importScripts("runtime/ort.wasm.min.js")
ort.env.wasm.numThreads = 1
ort.env.wasm.wasmPaths = new URL("runtime/", self.location).href
const sessions = new Map()
let manifestPromise
function modelManifest() {
    if (!manifestPromise) {
        manifestPromise = fetch("models/manifest.json").then(response => {
            if (!response.ok) throw new Error("Модели распознавания недоступны")
            return response.json()
        }).catch(error => {
            manifestPromise = undefined
            throw error
        })
    }
    return manifestPromise
}
let queue = Promise.resolve()

async function modelBytes(name, id) {
    const manifest = await modelManifest()
    const entry = manifest.files[name]
    if (!entry) throw new Error("Неизвестная модель")
    const url = new URL(`models/${name}?sha256=${entry.sha256}`, self.location).href
    const cache = await caches.open("clotheshelper-models-v1")
    let response = await cache.match(url)
    if (!response) {
        response = await fetch(url)
        if (!response.ok) throw new Error("Не удалось загрузить модель. Проверьте интернет")
        const reader = response.body.getReader()
        const chunks = []
        let downloaded = 0
        while (true) {
            const result = await reader.read()
            if (result.done) break
            chunks.push(result.value)
            downloaded += result.value.length
            self.postMessage({id, progress: `Загрузка модели ${name}: ${Math.min(100, Math.round(downloaded / entry.bytes * 100))}%`})
        }
        const bytes = new Uint8Array(downloaded)
        let offset = 0
        for (const chunk of chunks) {
            bytes.set(chunk, offset)
            offset += chunk.length
        }
        const hash = Array.from(new Uint8Array(await crypto.subtle.digest("SHA-256", bytes)), value => value.toString(16).padStart(2, "0")).join("")
        if (hash !== entry.sha256) throw new Error("Файл модели повреждён. Повторите загрузку")
        try {
            await cache.put(url, new Response(bytes))
        } catch (error) {
            self.postMessage({id, progress: "Модель загружена, но браузер не смог сохранить её для работы без сети"})
        }
        return bytes
    }
    return new Uint8Array(await response.arrayBuffer())
}

self.onmessage = ({data}) => {
    queue = queue.then(async () => {
        try {
            let session = sessions.get(data.model)
            if (!session) {
                const bytes = await modelBytes(data.model, data.id)
                self.postMessage({id: data.id, progress: "Запускаем локальную модель…"})
                session = await ort.InferenceSession.create(bytes, {executionProviders: ["wasm"]})
                sessions.set(data.model, session)
            }
            const tensor = new ort.Tensor("float32", new Float32Array(data.input), data.shape)
            const result = await session.run({[session.inputNames[0]]: tensor})
            const output = result[session.outputNames[0]]
            const copied = new Float32Array(output.data)
            tensor.dispose()
            for (const value of Object.values(result)) value.dispose()
            self.postMessage({id: data.id, output: copied.buffer}, [copied.buffer])
        } catch (error) {
            self.postMessage({id: data.id, error: String(error.message || error)})
        }
    })
}
