package id.siagasatwa

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import id.siagasatwa.core.ui.theme.SiagaSatwaTheme
import id.siagasatwa.ui.nav.SiagaNavHost

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SiagaSatwaTheme {
                SiagaNavHost(mapsEnabled = BuildConfig.MAPS_ENABLED)
            }
        }
    }
}
