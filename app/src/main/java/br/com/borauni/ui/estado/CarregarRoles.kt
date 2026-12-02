package br.com.borauni.ui.estado

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import br.com.borauni.cliente.ErroDoApp
import br.com.borauni.modelo.FiltrosRoles
import br.com.borauni.modelo.RoleComDetalhes
import br.com.borauni.servicos.RolesServico
import kotlinx.coroutines.delay

data class EstadoRoles(
    val roles: List<RoleComDetalhes> = emptyList(),
    val carregando: Boolean = true,
    val erro: String? = null,
)

/**
 * Carrega os rolês com os filtros dados (equivalente ao hook useRoles da versão Expo).
 *
 * Recarrega quando os filtros mudam e sempre que a tela volta a aparecer (ao voltar dos
 * detalhes, por exemplo), porque o Compose recria o efeito quando a tela é mostrada de novo.
 * Se o usuário digitar rápido, a busca anterior é cancelada e só a última vai ao webservice.
 */
@Composable
fun rememberRoles(filtros: FiltrosRoles): EstadoRoles {
    var estado by remember { mutableStateOf(EstadoRoles()) }

    LaunchedEffect(filtros) {
        estado = estado.copy(carregando = true)
        delay(150) // espera a pessoa parar de digitar
        estado = try {
            EstadoRoles(roles = RolesServico.listarRoles(filtros), carregando = false)
        } catch (e: ErroDoApp) {
            EstadoRoles(carregando = false, erro = e.message)
        }
    }

    return estado
}
