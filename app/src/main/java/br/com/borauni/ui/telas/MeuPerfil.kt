package br.com.borauni.ui.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import br.com.borauni.cliente.ErroDoApp
import br.com.borauni.modelo.Perfil
import br.com.borauni.modelo.RoleComDetalhes
import br.com.borauni.servicos.AdminServico
import br.com.borauni.servicos.AuthServico
import br.com.borauni.servicos.ParticipacoesServico
import br.com.borauni.servicos.PerfisServico
import br.com.borauni.servicos.RolesServico
import br.com.borauni.sessao.Sessao
import br.com.borauni.ui.componentes.Avatar
import br.com.borauni.ui.componentes.Botao
import br.com.borauni.ui.componentes.CardRole
import br.com.borauni.ui.componentes.Carregando
import br.com.borauni.ui.componentes.LocalAvisos
import br.com.borauni.ui.componentes.Tela
import br.com.borauni.ui.componentes.Texto
import br.com.borauni.ui.componentes.TipoTexto
import br.com.borauni.ui.componentes.VarianteBotao
import br.com.borauni.ui.tema.Espaco
import br.com.borauni.util.enderecoNaRede
import br.com.borauni.webservice.ServidorBoraUni
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Tela 6 — Meu perfil + minhas atividades */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeuPerfil(aoAbrirRole: (Long) -> Unit) {
    val avisos = LocalAvisos.current
    val escopo = rememberCoroutineScope()
    val usuarioId = Sessao.usuario.collectAsState().value?.id ?: return

    var perfil by remember { mutableStateOf<Perfil?>(null) }
    var criados by remember { mutableStateOf<List<RoleComDetalhes>>(emptyList()) }
    var participando by remember { mutableStateOf<List<RoleComDetalhes>>(emptyList()) }

    // Três requisições em paralelo, refeitas sempre que a aba volta a aparecer
    LaunchedEffect(usuarioId) {
        try {
            coroutineScope {
                val p = async { PerfisServico.buscarPerfil(usuarioId) }
                val c = async { RolesServico.listarRolesCriados(usuarioId) }
                val part = async { ParticipacoesServico.listarRolesParticipando(usuarioId) }
                perfil = p.await()
                criados = c.await()
                participando = part.await()
            }
        } catch (e: ErroDoApp) {
            avisos.avisar("Erro ao carregar o perfil", e.message)
        }
    }

    val p = perfil
    if (p == null) {
        Tela { Carregando() }
        return
    }

    Tela {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Espaco.um)) {
            Avatar(p.nome, tamanho = 96.dp)
            Texto(p.nome, tipo = TipoTexto.Subtitulo)
            Texto("${p.curso} · ${p.universidade}", cor = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (p.interesses.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Espaco.dois), verticalArrangement = Arrangement.spacedBy(Espaco.dois)) {
                p.interesses.forEach { interesse ->
                    Texto(
                        interesse,
                        tipo = TipoTexto.Pequeno,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = Espaco.tres, vertical = Espaco.um),
                    )
                }
            }
        }

        Texto("Rolês em que vou (${participando.size})", tipo = TipoTexto.PequenoNegrito)
        participando.forEach { CardRole(it, aoAbrirRole) }

        Texto("Rolês que criei (${criados.size})", tipo = TipoTexto.PequenoNegrito)
        criados.forEach { CardRole(it, aoAbrirRole) }

        CartaoWebservice(
            aoRestaurar = {
                escopo.launch {
                    try {
                        AdminServico.restaurarDadosExemplo()
                        avisos.avisar("Dados restaurados", "O banco voltou aos dados de exemplo. Entre novamente.")
                    } catch (e: ErroDoApp) {
                        avisos.avisar("Não foi possível restaurar", e.message)
                    }
                }
            },
        )

        Botao("Sair da conta", variante = VarianteBotao.Secundario, onClick = { escopo.launch { AuthServico.sair() } })
    }
}

/** Mostra onde o webservice está rodando, para abrir no navegador de outro aparelho. */
@Composable
private fun CartaoWebservice(aoRestaurar: () -> Unit) {
    val ip by produceState<String?>(null) { value = withContext(Dispatchers.IO) { enderecoNaRede() } }
    val cores = MaterialTheme.colorScheme

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cores.surfaceVariant)
            .padding(Espaco.tres),
        verticalArrangement = Arrangement.spacedBy(Espaco.dois),
    ) {
        Texto("Webservice REST", tipo = TipoTexto.PequenoNegrito)
        Texto(
            "Rodando no próprio celular, porta ${ServidorBoraUni.PORTA}. " +
                "Na mesma rede Wi-Fi, abra no navegador:",
            tipo = TipoTexto.Pequeno,
            cor = cores.onSurfaceVariant,
        )
        Texto(
            ip?.let { "http://$it:${ServidorBoraUni.PORTA}" } ?: "Conecte o celular a uma rede Wi-Fi para ver o endereço.",
            tipo = TipoTexto.PequenoNegrito,
            cor = cores.primary,
        )
        Botao("Restaurar dados de exemplo", variante = VarianteBotao.Perigo, onClick = aoRestaurar)
    }
}
