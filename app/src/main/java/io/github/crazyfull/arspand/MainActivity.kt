package io.github.crazyfull.arspand

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.crazyfull.arspand.data.Repository
import io.github.crazyfull.arspand.ui.ALWAYS_DARK
import io.github.crazyfull.arspand.ui.AppRoot
import io.github.crazyfull.arspand.ui.ArsPandTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (ALWAYS_DARK) {
            // light icons in the status and navigation bars on the dark background
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            )
        } else {
            enableEdgeToEdge()
        }
        setContent {
            ArsPandTheme {
                AppRoot()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // every time the app comes to the foreground: refresh the account and the servers
        Repository.refresh()
    }
}
