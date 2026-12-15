const SHELL_PREFIX = "clotheshelper-shell-v2-"
const BUILD_VERSION = "__BUILD_VERSION__"
const shellCache = SHELL_PREFIX + BUILD_VERSION
self.addEventListener("install", event => {
    event.waitUntil((async () => {
        const response = await fetch("precache.json", {cache: "no-store"})
        if (!response.ok) throw new Error("Offline assets unavailable")
        const manifest = await response.json()
        if (manifest.version !== BUILD_VERSION) throw new Error("Application update incomplete")
        const cache = await caches.open(shellCache)
        await cache.addAll(["./", "precache.json", ...manifest.assets])
        await self.skipWaiting()
    })())
})
self.addEventListener("activate", event => {
    event.waitUntil((async () => {
        const active = shellCache
        const names = await caches.keys()
        await Promise.all(names.filter(name => name.startsWith("clotheshelper-shell-") && name !== active).map(name => caches.delete(name)))
        await self.clients.claim()
    })())
})
self.addEventListener("fetch", event => {
    const url = new URL(event.request.url)
    if (event.request.method !== "GET" || url.origin !== self.location.origin || url.searchParams.has("sha256")) return
    event.respondWith((async () => {
        const name = shellCache
        const cache = name ? await caches.open(name) : null
        const cached = cache ? await cache.match(event.request) : null
        if (cached) return cached
        return fetch(event.request)
    })())
})
