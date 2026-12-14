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
            statusBarStyle = SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT)
        )
        setContent { QinblyTesteApp() }
    }
}

private enum class Overlay { Activity, EditProfile, NewPost }

@Composable
fun QinblyTesteApp() {
    var tab by remember { mutableStateOf(Tab.Home) }
    val history = remember { mutableStateListOf<Tab>() }
    var overlay by remember { mutableStateOf<Overlay?>(null) }
    var profile by remember {
        mutableStateOf(
            ProfileData(
                name = "Seu nome",
                user = "voce",
                bio = "Sua bio em até duas linhas, do jeito que você quiser.",
                link = "seusite.com",
                priv = false,
                showLikes = true
            )
        )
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
        if (overlay == Overlay.EditProfile && history.isEmpty()) {
            overlay = null
        } else if (overlay != null) {
            overlay = null
        } else {
            tab = history.removeAt(history.lastIndex)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Q.BG).statusBarsPadding()) {
        val o = overlay
        when (o) {
            Overlay.EditProfile -> EditProfileScreen(
                start = profile,
                onCancel = { overlay = null },
                onSave = { profile = it; overlay = null }
            )
            Overlay.NewPost -> NewPostScreen(onCancel = { overlay = null })
            else -> Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    if (o == Overlay.Activity) {
                        ActivityScreen(onBack = { overlay = null })
                    } else {
                        when (tab) {
                            Tab.Home -> HomeScreen(onBell = { overlay = Overlay.Activity })
                            Tab.Explore -> ExploreScreen()
                            Tab.Messages -> MessagesScreen()
                            Tab.Profile -> ProfileScreen(profile, onEdit = { overlay = Overlay.EditProfile })
                        }
                    }
                }
                // Atividade é aberta pelo Início, então Início fica marcado.
                BottomNav(
                    active = if (o == Overlay.Activity) Tab.Home else tab,
                    onTab = { go(it) },
                    onPlus = { overlay = Overlay.NewPost }
                )
            }
        }
    }
}
