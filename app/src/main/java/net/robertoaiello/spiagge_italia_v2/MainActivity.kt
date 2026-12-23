package net.robertoaiello.spiagge_italia_v2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import net.robertoaiello.spiagge_italia_v2.ui.navigation.SpiaggeNavHost
import net.robertoaiello.spiagge_italia_v2.ui.theme.SpiaggeItaliaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as SpiaggeItaliaApp).container

        setContent {
            SpiaggeItaliaTheme {
                SpiaggeNavHost(container = container)
            }
        }
    }
}
