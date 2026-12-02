package br.com.borauni.ui.telas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import br.com.borauni.cliente.ErroDoApp
import br.com.borauni.modelo.Perfil
import br.com.borauni.modelo.RoleComDetalhes
import br.com.borauni.servicos.ParticipacoesServico
import br.com.borauni.servicos.RolesServico
import br.com.borauni.sessao.Sessao
import br.com.borauni.ui.componentes.Avatar
import br.com.borauni.ui.componentes.Botao
import br.com.borauni.ui.componentes.Carregando
import br.com.borauni.ui.componentes.ListaParticipantes
import br.com.borauni.ui.componentes.LocalAvisos
import br.com.borauni.ui.componentes.TelaComBarra
import br.com.borauni.ui.componentes.Texto
import br.com.borauni.ui.componentes.TipoTexto
import br.com.borauni.ui.componentes.VarianteBotao
import br.com.borauni.ui.tema.Espaco
import br.com.borauni.util.formatarData
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Tela 3 — Detalhes do rolê */
@Composable
fun DetalhesRole(roleId: Long, aoVoltar: () -> Unit) {
    val avisos = LocalAvisos.current
    val escopo = rememberCoroutineScope()
    val usuario by Sessao.usuario.collectAsState()

    var role by remember { mutableStateOf<RoleComDetalhes?>(null) }
    var participantes by remember { mutableStateOf<List<Perfil>>(emptyList()) }
    var enviando by remember { mutableStateOf(false) }

    /** Busca o rolê e os participantes ao mesmo tempo (duas requisições em paralelo). */
    suspend fun carregar() {
        try {
            coroutineScope {
                val r = async { RolesServico.buscarRole(roleId) }
                val p = async { ParticipacoesServico.listarParticipantes(roleId) }
                role = r.await()
                participantes = p.await()
            }
        } catch (e: ErroDoApp) {
            avisos.avisar("Erro ao carregar o rolê", e.message)
        }
    }

    LaunchedEffect(roleId) { carregar() }

    TelaComBarra("Detalhes do rolê", aoVoltar) {
        val r = role
        if (r == null) {
            Carregando()
            return@TelaComBarra
        }

        val souOrganizador = r.criadorId == usuario?.id
        val vou = participantes.any { it.id == usuario?.id }
        val vagasRestantes = r.limiteParticipantes?.let { it - participantes.size }
        val lotado = vagasRestantes != null && vagasRestantes <= 0

        fun alternarParticipacao() = escopo.launch {
            enviando = true
            try {
                if (vou) ParticipacoesServico.cancelarParticipacao(roleId)
                else ParticipacoesServico.participar(roleId)
                carregar()
            } catch (e: ErroDoApp) {
                avisos.avisar("Não foi possível atualizar", e.message)
            } finally {
                enviando = false
            }
        }

        Texto(r.categoria.rotulo, tipo = TipoTexto.PequenoNegrito, cor = MaterialTheme.colorScheme.primary)
        Texto(r.titulo, tipo = TipoTexto.Subtitulo)

        Column(verticalArrangement = Arrangement.spacedBy(Espaco.um)) {
            Texto("📅 ${formatarData(r.data)}")
            Texto("📍 ${r.local} · ${r.cidade}")
            Texto(
                "👥 ${participantes.size} confirmados" +
                    (vagasRestantes?.let { " · ${maxOf(it, 0)} vagas restantes" } ?: "")
            )
        }

        if (r.descricao.isNotBlank()) Texto(r.descricao)

        r.criador?.let { criador ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espaco.dois)) {
                Avatar(criador.nome)
                Column {
                    Texto("Organizado por", tipo = TipoTexto.Pequeno, cor = MaterialTheme.colorScheme.onSurfaceVariant)
                    Texto(criador.nome, tipo = TipoTexto.PequenoNegrito)
                }
            }
        }

        if (souOrganizador) {
            Texto("Você organiza este rolê.", cor = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Botao(
                titulo = when {
                    vou -> "Cancelar presença"
                    lotado -> "Lotado"
                    else -> "Bora! Confirmar presença"
                },
                variante = if (vou) VarianteBotao.Secundario else VarianteBotao.Primario,
                onClick = { alternarParticipacao() },
                carregando = enviando,
                habilitado = vou || !lotado,
            )
        }

        Texto("Quem vai", tipo = TipoTexto.PequenoNegrito)
        ListaParticipantes(participantes)
    }
}
