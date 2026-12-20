package io.github.crazyfull.arspand

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.crazyfull.arspand.data.Repository
import io.github.crazyfull.arspand.ui.AppRoot
import io.github.crazyfull.arspand.ui.ArsPandTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // edge to edge; the icons of the status and navigation bars follow the system theme (light or dark)
        enableEdgeToEdge()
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
