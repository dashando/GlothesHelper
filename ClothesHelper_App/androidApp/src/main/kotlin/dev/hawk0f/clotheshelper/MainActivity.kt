package dev.hawk0f.clotheshelper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dev.hawk0f.clotheshelper.platform.AndroidServices
import dev.hawk0f.clotheshelper.ui.App

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val services = AndroidServices(applicationContext)
        setContent {
            App(services)
        }
    }
}
