package br.com.borauni.ui.telas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import br.com.borauni.ui.componentes.Botao
import br.com.borauni.ui.componentes.Texto
import br.com.borauni.ui.componentes.TipoTexto
import br.com.borauni.ui.componentes.VarianteBotao
import br.com.borauni.ui.tema.Espaco

/** Tela 1 — Boas-vindas */
@Composable
fun BoasVindas(aoCriarConta: () -> Unit, aoEntrar: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(Espaco.quatro),
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Espaco.dois, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Texto("Bora Uni", tipo = TipoTexto.Titulo, cor = MaterialTheme.colorScheme.primary)
            Texto(
                "Sua universidade. Sua galera. Seus rolês.",
                cor = MaterialTheme.colorScheme.onSurfaceVariant,
                alinhamento = TextAlign.Center,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(Espaco.dois)) {
            Botao("Criar conta", onClick = aoCriarConta)
            Botao("Já tenho conta", onClick = aoEntrar, variante = VarianteBotao.Secundario)
        }
    }
}
