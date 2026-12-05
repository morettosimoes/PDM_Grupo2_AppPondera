package br.ufu.facom.pondera

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import br.ufu.facom.pondera.navigation.PonderaNavHost
import br.ufu.facom.pondera.ui.theme.PonderaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as PonderaApplication).container
        setContent {
            PonderaTheme {
                Surface(Modifier.fillMaxSize()) { PonderaNavHost(container) }
            }
        }
    }
}
