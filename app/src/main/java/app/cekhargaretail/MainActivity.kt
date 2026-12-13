package app.cekhargaretail

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.cekhargaretail.di.LocalAppContainer
import app.cekhargaretail.ui.AppViewModel
import app.cekhargaretail.ui.CekHargaApp
import app.cekhargaretail.ui.theme.CekHargaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as CekHargaApplication).container
        setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                val appViewModel: AppViewModel = viewModel { AppViewModel(container) }
                val settings by appViewModel.settings.collectAsStateWithLifecycle()
                CekHargaTheme(themeMode = settings.themeMode) {
                    CekHargaApp(appViewModel = appViewModel)
                }
            }
        }
    }
}
