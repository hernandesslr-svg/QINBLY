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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
        setContent { QinblyTesteApp() }
    }
}

private enum class Overlay { Notifications, Create, Settings, Chat, EditProfile }

@Composable
fun QinblyTesteApp() {
    var tab by remember { mutableStateOf(Tab.Home) }
    val history = remember { mutableStateListOf<Tab>() }
    var overlay by remember { mutableStateOf<Overlay?>(null) }
    var chatName by remember { mutableStateOf("Maria") }
    var chatIdx by remember { mutableStateOf(1) }
    var profile by remember {
        mutableStateOf(ProfileData("Seu nome", "voce", "Descrição do perfil escrita aqui, em duas linhas no máximo."))
    }

    fun go(t: Tab) {
        if (t != tab) {
            history.add(tab)
            tab = t
        }
        overlay = null
    }

    // Voltar (botão do celular e seta do app): fecha a tela aberta ou volta pra aba anterior.
    BackHandler(enabled = overlay != null || history.isNotEmpty()) {
        if (overlay != null) {
            overlay = null
        } else {
            tab = history.removeAt(history.lastIndex)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Q.BG)) {
        val o = overlay
        when (o) {
            Overlay.Create -> Box(Modifier.fillMaxSize().statusBarsPadding()) { CreateScreen(onCancel = { overlay = null }) }
            Overlay.EditProfile -> Box(Modifier.fillMaxSize().statusBarsPadding()) {
                EditProfileScreen(start = profile, onCancel = { overlay = null }, onSave = { profile = it; overlay = null })
            }
            Overlay.Chat -> Box(Modifier.fillMaxSize().statusBarsPadding()) {
                ChatScreen(chatName, chatIdx, onBack = { overlay = null })
            }
            else -> Column(modifier = Modifier.fillMaxSize()) {
                val home = o == null && tab == Tab.Home
                Box(modifier = Modifier.weight(1f).then(if (home) Modifier else Modifier.statusBarsPadding())) {
                    when {
                        o == Overlay.Notifications -> NotificationsScreen(onBack = { overlay = null })
                        o == Overlay.Settings -> SettingsScreen(onBack = { overlay = null })
                        tab == Tab.Home -> HomeScreen(onSearch = { go(Tab.Search) }, onBell = { overlay = Overlay.Notifications })
                        tab == Tab.Search -> SearchScreen()
                        tab == Tab.Messages -> MessagesScreen(onOpen = { n, i -> chatName = n; chatIdx = i; overlay = Overlay.Chat })
                        else -> ProfileScreen(
                            profile,
                            onEdit = { overlay = Overlay.EditProfile },
                            onMenu = { overlay = Overlay.Settings },
                            onBell = { overlay = Overlay.Notifications }
                        )
                    }
                }
                BottomNav(
                    active = if (o == Overlay.Notifications) Tab.Home else if (o == Overlay.Settings) Tab.Profile else tab,
                    onTab = { go(it) },
                    onPlus = { overlay = Overlay.Create }
                )
            }
        }
    }
}
