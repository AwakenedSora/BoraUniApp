package br.com.borauni.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import br.com.borauni.R
import br.com.borauni.ui.tema.Espaco
import br.com.borauni.ui.tema.LarguraMaximaConteudo

/**
 * Fundo + rolagem + espaçamento padrão, usado por todas as telas (tela.tsx).
 * [respeitarBarraDeStatus]: true nas telas sem barra de título (as abas).
 */
@Composable
fun Tela(
    modifier: Modifier = Modifier,
    respeitarBarraDeStatus: Boolean = true,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxSize()
            .then(if (respeitarBarraDeStatus) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier)
            .imePadding(), // sobe o conteúdo quando o teclado abre
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier
                .widthIn(max = LarguraMaximaConteudo)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = Espaco.tres, end = Espaco.tres, top = Espaco.tres, bottom = Espaco.seis),
            verticalArrangement = Arrangement.spacedBy(Espaco.tres),
            content = conteudo,
        )
    }
}

/** Tela com barra de título e botão de voltar (as telas com headerShown: true no Expo Router). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaComBarra(
    titulo: String,
    aoVoltar: () -> Unit,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(titulo) },
                navigationIcon = {
                    IconButton(onClick = aoVoltar) {
                        Icon(painterResource(R.drawable.ic_voltar), contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { espacos: PaddingValues ->
        Tela(
            modifier = Modifier.padding(espacos).consumeWindowInsets(espacos),
            respeitarBarraDeStatus = false,
            conteudo = conteudo,
        )
    }
}

// ---------- Avisos (utils/avisar.ts) ----------

/**
 * Mostra um aviso em caixa de diálogo, de qualquer tela: `LocalAvisos.current.avisar("Título", "Mensagem")`.
 * Uma única caixa fica no topo do app ([HospedeiroAvisos]), então as telas não precisam controlar o diálogo.
 */
class Avisos {
    var atual by mutableStateOf<Pair<String, String?>?>(null)
        private set

    fun avisar(titulo: String, mensagem: String? = null) {
        atual = titulo to mensagem
    }

    fun fechar() {
        atual = null
    }
}

val LocalAvisos = staticCompositionLocalOf { Avisos() }

@Composable
fun HospedeiroAvisos(avisos: Avisos) {
    val (titulo, mensagem) = avisos.atual ?: return
    AlertDialog(
        onDismissRequest = avisos::fechar,
        confirmButton = { TextButton(onClick = avisos::fechar) { Text("OK") } },
        title = { Text(titulo) },
        text = mensagem?.let { { Text(it) } },
    )
}
