package br.com.borauni.ui.telas

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import br.com.borauni.modelo.Categoria
import br.com.borauni.modelo.FiltrosRoles
import br.com.borauni.ui.componentes.Botao
import br.com.borauni.ui.componentes.Campo
import br.com.borauni.ui.componentes.CardRole
import br.com.borauni.ui.componentes.Carregando
import br.com.borauni.ui.componentes.FiltroCategoria
import br.com.borauni.ui.componentes.Tela
import br.com.borauni.ui.componentes.Texto
import br.com.borauni.ui.componentes.TipoTexto
import br.com.borauni.ui.componentes.VarianteBotao
import br.com.borauni.ui.estado.EstadoRoles
import br.com.borauni.ui.estado.rememberRoles
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private val CATEGORIAS = Categoria.entries.map { it to it.rotulo }

/** Tela 2 — Início: feed de atividades */
@Composable
fun Inicio(aoAbrirRole: (Long) -> Unit, aoCriar: () -> Unit) {
    var categoria by rememberSaveable { mutableStateOf<Categoria?>(null) }
    val estado = rememberRoles(FiltrosRoles(categoria = categoria))

    Tela {
        Texto("Bora Uni", tipo = TipoTexto.Subtitulo)
        Texto("O que vai rolar por aí", cor = MaterialTheme.colorScheme.onSurfaceVariant)

        FiltroCategoria(CATEGORIAS, categoria, { categoria = it })
        Botao("+ Criar rolê", onClick = aoCriar, variante = VarianteBotao.Secundario)

        ListaDeRoles(estado, "Nenhum rolê marcado ainda. Que tal criar o primeiro?", aoAbrirRole)
    }
}

private enum class Periodo(val rotulo: String, val dias: Long) {
    Hoje("Hoje", 0),
    Semana("Próximos 7 dias", 7),
    Mes("Próximos 30 dias", 30);

    /** Fim do último dia do período (sempre 23:59:59, para o filtro não mudar a cada segundo). */
    fun fim() = LocalDate.now().plusDays(dias).atTime(LocalTime.MAX).atZone(ZoneId.systemDefault()).toInstant()
}

/** Tela 5 — Explorar: busca e filtros */
@Composable
fun Explorar(aoAbrirRole: (Long) -> Unit) {
    var busca by rememberSaveable { mutableStateOf("") }
    var cidade by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf<Categoria?>(null) }
    var periodo by rememberSaveable { mutableStateOf<Periodo?>(null) }

    val estado = rememberRoles(
        FiltrosRoles(busca = busca.trim(), cidade = cidade.trim(), categoria = categoria, ate = periodo?.fim())
    )

    Tela {
        Texto("Explorar", tipo = TipoTexto.Subtitulo)

        Campo("Buscar", busca, { busca = it }, dica = "Futebol, grupo de estudo...")
        Campo("Cidade ou região", cidade, { cidade = it }, dica = "Goiânia")

        Texto("Categoria", tipo = TipoTexto.PequenoNegrito)
        FiltroCategoria(CATEGORIAS, categoria, { categoria = it })

        Texto("Quando", tipo = TipoTexto.PequenoNegrito)
        FiltroCategoria(Periodo.entries.map { it to it.rotulo }, periodo, { periodo = it })

        ListaDeRoles(estado, "Nenhum rolê encontrado com esses filtros.", aoAbrirRole)
    }
}

/** Carregando / erro / lista vazia / cards — comum ao Início e ao Explorar. */
@Composable
private fun ListaDeRoles(estado: EstadoRoles, textoVazio: String, aoAbrirRole: (Long) -> Unit) {
    when {
        estado.carregando && estado.roles.isEmpty() -> Carregando()
        estado.erro != null -> Texto(estado.erro, cor = MaterialTheme.colorScheme.error)
        !estado.carregando && estado.roles.isEmpty() ->
            Texto(textoVazio, cor = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    estado.roles.forEach { CardRole(it, aoAbrirRole) }
}
