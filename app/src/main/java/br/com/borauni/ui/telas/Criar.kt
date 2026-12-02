package br.com.borauni.ui.telas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import br.com.borauni.cliente.ErroDoApp
import br.com.borauni.modelo.Categoria
import br.com.borauni.modelo.NovoRole
import br.com.borauni.servicos.RolesServico
import br.com.borauni.ui.componentes.Botao
import br.com.borauni.ui.componentes.Campo
import br.com.borauni.ui.componentes.FiltroCategoria
import br.com.borauni.ui.componentes.LocalAvisos
import br.com.borauni.ui.componentes.Tela
import br.com.borauni.ui.componentes.Texto
import br.com.borauni.ui.componentes.TipoTexto
import br.com.borauni.util.lerDataHora
import kotlinx.coroutines.launch
import java.time.Instant

/** Tela 4 — Criar rolê */
@Composable
fun Criar(aoPublicar: (Long) -> Unit) {
    val avisos = LocalAvisos.current
    val escopo = rememberCoroutineScope()

    var titulo by rememberSaveable { mutableStateOf("") }
    var descricao by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf<Categoria?>(null) }
    var dataHora by rememberSaveable { mutableStateOf("") }
    var local by rememberSaveable { mutableStateOf("") }
    var cidade by rememberSaveable { mutableStateOf("") }
    var limite by rememberSaveable { mutableStateOf("") }
    var enviando by remember { mutableStateOf(false) }

    fun limpar() {
        titulo = ""; descricao = ""; categoria = null; dataHora = ""; local = ""; cidade = ""; limite = ""
    }

    fun publicar() {
        // Validações rápidas no app, para dar retorno imediato; o webservice valida de novo
        val data = lerDataHora(dataHora)
        if (data == null) {
            avisos.avisar("Data inválida", "Use o formato DD/MM/AAAA HH:MM, por exemplo 25/10/2026 19:30.")
            return
        }
        if (data.isBefore(Instant.now())) {
            avisos.avisar("Data inválida", "O rolê precisa ser numa data futura.")
            return
        }
        val limiteNumero = limite.trim().ifEmpty { null }?.toIntOrNull()
        if (limite.isNotBlank() && (limiteNumero == null || limiteNumero < 1)) {
            avisos.avisar("Limite inválido", "Informe um número inteiro maior que zero, ou deixe em branco.")
            return
        }

        escopo.launch {
            enviando = true
            try {
                val id = RolesServico.criarRole(
                    NovoRole(
                        titulo = titulo.trim(),
                        descricao = descricao.trim(),
                        categoria = categoria!!,
                        data = data.toString(),
                        local = local.trim(),
                        cidade = cidade.trim(),
                        limiteParticipantes = limiteNumero,
                    )
                )
                limpar()
                aoPublicar(id)
            } catch (e: ErroDoApp) {
                avisos.avisar("Não foi possível publicar", e.message)
            } finally {
                enviando = false
            }
        }
    }

    val completo = titulo.isNotBlank() && categoria != null && dataHora.isNotBlank() &&
        local.isNotBlank() && cidade.isNotBlank()

    Tela {
        Texto("Criar rolê", tipo = TipoTexto.Subtitulo)

        Campo("Título", titulo, { titulo = it }, dica = "Futebol no fim da tarde")

        Texto("Categoria", tipo = TipoTexto.PequenoNegrito)
        FiltroCategoria(Categoria.entries.map { it to it.rotulo }, categoria, { categoria = it })

        Campo("Data e hora", dataHora, { dataHora = it }, dica = "25/10/2026 19:30")
        Campo("Local", local, { local = it }, dica = "Quadra da UFG, Campus Samambaia")
        Campo("Cidade", cidade, { cidade = it }, dica = "Goiânia")
        Campo("Limite de participantes (opcional)", limite, { limite = it }, teclado = KeyboardType.Number)
        Campo("Descrição", descricao, { descricao = it }, dica = "Conte o que vai rolar, o que levar...", multilinha = true)

        Botao("Publicar", onClick = ::publicar, carregando = enviando, habilitado = completo)
    }
}
