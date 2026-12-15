package dev.hawk0f.clotheshelper

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import dev.hawk0f.clotheshelper.platform.DesktopServices
import dev.hawk0f.clotheshelper.ui.App

fun main() = application {
    val services = androidx.compose.runtime.remember { DesktopServices() }
    Window(
        onCloseRequest = ::exitApplication,
        title = "WARDROBE-AI — Умный гардероб",
        state = rememberWindowState(width = 1220.dp, height = 840.dp)
    ) {
        App(services)
    }
}
