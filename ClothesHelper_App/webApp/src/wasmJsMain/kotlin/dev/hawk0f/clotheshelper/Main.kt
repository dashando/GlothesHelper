@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package dev.hawk0f.clotheshelper

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import dev.hawk0f.clotheshelper.platform.WebServices
import dev.hawk0f.clotheshelper.ui.App
import kotlin.js.JsModule

@JsModule("@js-joda/timezone")
external object JsJodaTimeZoneModule

private val jsJodaTimezone = JsJodaTimeZoneModule

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    jsJodaTimezone
    ComposeViewport {
        App(androidx.compose.runtime.remember { WebServices() })
    }
}
