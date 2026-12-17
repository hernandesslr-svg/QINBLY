package app.qinbly.teste

import android.graphics.Color as AColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT)
        )
        setContent { SonoraApp() }
    }
}

@Composable
fun SonoraApp() {
    var tab by remember { mutableStateOf(Tab.Home) }
    var searching by remember { mutableStateOf(false) }
    val player = remember { PlayerState() }

    // Voltar: fecha a busca; se estiver em outra aba, volta para o Início.
    BackHandler(enabled = searching || tab != Tab.Home) {
        if (searching) searching = false else tab = Tab.Home
    }

    Column(modifier = Modifier.fillMaxSize().background(S.BG)) {
        Box(modifier = Modifier.weight(1f)) {
            if (searching) {
                SearchScreen(player, onBack = { searching = false })
            } else when (tab) {
                Tab.Home -> HomeScreen(player, onSearch = { searching = true })
                Tab.Mix -> MixScreen()
                Tab.Explore -> ExploreScreen(player, onSearch = { searching = true })
                Tab.Library -> LibraryScreen(player, onSearch = { searching = true })
                Tab.Premium -> PremiumScreen()
            }
        }
        MiniPlayer(player)
        BottomBar(active = if (searching) Tab.Explore else tab, onTab = { searching = false; tab = it })
    }
}
