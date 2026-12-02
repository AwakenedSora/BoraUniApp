package br.com.borauni

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import br.com.borauni.ui.componentes.Avisos
import br.com.borauni.ui.componentes.HospedeiroAvisos
import br.com.borauni.ui.componentes.LocalAvisos
import br.com.borauni.ui.navegacao.Navegacao
import br.com.borauni.ui.tema.BoraUniTema

/** A única Activity do app: todas as telas são desenhadas pelo Jetpack Compose dentro dela. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BoraUniTema {
                val avisos = remember { Avisos() }
                CompositionLocalProvider(LocalAvisos provides avisos) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                        Navegacao()
                    }
                    HospedeiroAvisos(avisos)
                }
            }
        }
    }
}
