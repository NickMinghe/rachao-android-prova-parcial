package com.nick.rachao

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.nick.rachao.navegacao.RachaoNavDisplay
import com.nick.rachao.ui.theme.RachaoTheme

/**
 * REQUISITO: uma ÚNICA Activity. Todas as telas são funções @Composable,
 * trocadas pelo NavDisplay do Navigation 3 (ver navegacao/RachaoNavDisplay.kt).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        val repositorio = (application as RachaoApplication).repositorio
        setContent {
            RachaoTheme {
                RachaoNavDisplay(repositorio = repositorio)
            }
        }
    }
}
