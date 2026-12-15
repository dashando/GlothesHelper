window.clothesHelper = (() => {
    let database
    let worker
    let sequence = 0
    const pending = new Map()
    const opening = new Promise((resolve, reject) => {
        const request = indexedDB.open("clotheshelper", 2)
        request.onupgradeneeded = () => {
            if (!request.result.objectStoreNames.contains("items")) request.result.createObjectStore("items", {keyPath: "id"})
            if (!request.result.objectStoreNames.contains("photos")) request.result.createObjectStore("photos", {keyPath: "id"})
            if (!request.result.objectStoreNames.contains("settings")) request.result.createObjectStore("settings")
        }
        request.onsuccess = () => {
            database = request.result
            database.onversionchange = () => database.close()
            resolve(database)
        }
        request.onerror = () => reject(request.error)
        request.onblocked = () => reject(new Error("Закройте другие вкладки WARDROBE-AI и повторите действие"))
    })
    opening.catch(() => {})

    async function transaction(store, mode, operation) {
        await opening
        return new Promise((resolve, reject) => {
            const tx = database.transaction(store, mode)
            let result
            const request = operation(tx.objectStore(store))
            request.onsuccess = () => { result = request.result }
            tx.oncomplete = () => resolve(result)
            tx.onerror = () => reject(tx.error || request.error || new Error("Ошибка браузерного хранилища"))
            tx.onabort = () => reject(tx.error || new Error("Запись в хранилище не завершена"))
        })
    }

    function encodeBase64(values) {
        let text = ""
        for (let index = 0; index < values.length; index += 8192) {
            text += String.fromCharCode(...values.slice(index, index + 8192))
        }
        return btoa(text)
    }

    function decodeBase64(value) {
        return Array.from(atob(value), character => character.charCodeAt(0))
    }

    async function pickPhoto() {
        const file = await new Promise((resolve) => {
            const input = document.createElement("input")
            input.type = "file"
            input.accept = "image/jpeg,image/png,image/webp"
            input.style.display = "none"
            const finish = file => {
                input.remove()
                resolve(file)
            }
            input.onchange = () => finish(input.files[0] || null)
            input.oncancel = () => finish(null)
            document.body.appendChild(input)
            input.click()
        })
        if (!file) return ""
        if (file.size > 25 * 1024 * 1024) throw new Error("Фотография должна быть меньше 25 МБ")
        const bitmap = await createImageBitmap(file)
        try {
            if (bitmap.width * bitmap.height > 40000000) throw new Error("Слишком большое изображение")
            const canvas = document.createElement("canvas")
            const scale = Math.min(1, 2048 / Math.max(bitmap.width, bitmap.height))
            canvas.width = Math.round(bitmap.width * scale)
            canvas.height = Math.round(bitmap.height * scale)
            const context = canvas.getContext("2d")
            context.fillStyle = "white"
            context.fillRect(0, 0, canvas.width, canvas.height)
            context.drawImage(bitmap, 0, 0, canvas.width, canvas.height)
            const blob = await new Promise(resolve => canvas.toBlob(resolve, "image/jpeg", 0.9))
            if (!blob) throw new Error("Не удалось прочитать фотографию")
            return encodeBase64(new Uint8Array(await blob.arrayBuffer()))
        } finally {
            bitmap.close()
        }
    }

    function showProgress(message) {
        let node = document.getElementById("model-progress")
        if (!message) {
            if (node) node.remove()
            return
        }
        if (!node) {
            node = document.createElement("div")
            node.id = "model-progress"
            node.style.cssText = "position:fixed;bottom:90px;left:16px;right:16px;z-index:1000;padding:14px;background:#2B2622;color:#FCFBF8;border-radius:12px;font:14px system-ui;pointer-events:none"
            document.body.appendChild(node)
        }
        node.textContent = message
    }

    function runModel(payload) {
        if (!worker) {
            worker = new Worker("recognition-worker.js")
            worker.onmessage = ({data}) => {
                if (data.progress) {
                    showProgress(data.progress)
                    return
                }
                const request = pending.get(data.id)
                if (!request) return
                pending.delete(data.id)
                showProgress("")
                if (data.error) request.reject(new Error(data.error))
                else request.resolve(JSON.stringify(Array.from(new Float32Array(data.output))))
            }
            worker.onerror = () => {
                for (const request of pending.values()) request.reject(new Error("Не удалось запустить локальную модель"))
                pending.clear()
                showProgress("")
                worker.terminate()
                worker = null
            }
        }
        const data = JSON.parse(payload)
        const input = new Float32Array(data.input)
        const id = ++sequence
        return new Promise((resolve, reject) => {
            pending.set(id, {resolve, reject})
            worker.postMessage({id, model: data.model, input: input.buffer, shape: data.shape}, [input.buffer])
        })
    }

    async function invoke(operation, payload) {
        try {
            switch (operation) {
                case "loadCity": return await transaction("settings", "readonly", store => store.get("city")) || ""
                case "saveCity":
                    await transaction("settings", "readwrite", store => store.put(payload, "city"))
                    return ""
                case "listItems": return JSON.stringify(await transaction("items", "readonly", store => store.getAll()))
                case "saveItem":
                    await transaction("items", "readwrite", store => store.put(JSON.parse(payload)))
                    return ""
                case "deleteItem":
                    await transaction("items", "readwrite", store => store.delete(payload))
                    return ""
                case "savePhoto": {
                    const id = crypto.randomUUID()
                    const blob = new Blob([new Uint8Array(decodeBase64(payload))], {type: "image/jpeg"})
                    await transaction("photos", "readwrite", store => store.put({id, blob}))
                    return id
                }
                case "readPhoto": {
                    const photo = await transaction("photos", "readonly", store => store.get(payload))
                    if (!photo) throw new Error("Фотография отсутствует в хранилище")
                    return encodeBase64(new Uint8Array(await photo.blob.arrayBuffer()))
                }
                case "deletePhoto":
                    await transaction("photos", "readwrite", store => store.delete(payload))
                    return ""
                case "pickPhoto": return await pickPhoto()
                case "cancelModels":
                    worker?.terminate()
                    worker = null
                    for (const request of pending.values()) request.reject(new Error("Анализ отменён"))
                    pending.clear()
                    showProgress("")
                    return ""
                case "runModel": return await runModel(payload)
                default: throw new Error("Неизвестная операция")
            }
        } catch (error) {
            if (error.name === "QuotaExceededError") throw new Error("Недостаточно места в браузерном хранилище. Вещь не сохранена")
            throw error
        }
    }
    window.addEventListener("load", () => {
        document.getElementById("boot")?.remove()
        if ("serviceWorker" in navigator) navigator.serviceWorker.register("service-worker.js").catch(() => {})
    })
    return {invoke, encodeBase64, decodeBase64}
})()
