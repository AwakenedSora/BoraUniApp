package br.com.borauni.servicos

import br.com.borauni.cliente.ClienteApi.chamar
import br.com.borauni.modelo.AtualizacaoPerfil
import br.com.borauni.modelo.DadosCadastro
import br.com.borauni.modelo.DadosLogin
import br.com.borauni.modelo.FiltrosRoles
import br.com.borauni.modelo.NovoRole
import br.com.borauni.sessao.Sessao

/*
 * Serviços: as telas só acessam os dados por aqui (igual à pasta src/services/ da versão Expo).
 * Cada função faz uma chamada HTTP ao webservice pelo Retrofit. As telas não sabem que existe
 * Room, Ktor nem HTTP: se um dia o webservice for para a nuvem, as telas não mudam.
 * Em caso de falha, as funções lançam ErroDoApp com a mensagem para mostrar ao usuário.
 */

object AuthServico {
    /** Cria a conta e o perfil, e já deixa o usuário logado. */
    suspend fun cadastrar(dados: DadosCadastro) {
        Sessao.salvar(chamar { cadastrar(dados) })
    }

    suspend fun entrar(email: String, senha: String) {
        Sessao.salvar(chamar { entrar(DadosLogin(email, senha)) })
    }

    suspend fun sair() {
        // Mesmo se o webservice falhar, o usuário sai do app
        runCatching { chamar { sair() } }
        Sessao.encerrar()
    }
}

object RolesServico {
    suspend fun listarRoles(filtros: FiltrosRoles = FiltrosRoles()) = chamar {
        listarRoles(
            busca = filtros.busca.ifBlank { null },
            categoria = filtros.categoria?.valor,
            cidade = filtros.cidade.ifBlank { null },
            ate = filtros.ate?.toString(),
        )
    }

    suspend fun buscarRole(id: Long) = chamar { buscarRole(id) }

    /** Publica o rolê e devolve o id criado. */
    suspend fun criarRole(novo: NovoRole): Long = chamar { criarRole(novo) }.id

    suspend fun listarRolesCriados(usuarioId: String) = chamar { listarRolesCriados(usuarioId) }
}

object ParticipacoesServico {
    suspend fun participar(roleId: Long) = chamar { participar(roleId) }

    suspend fun cancelarParticipacao(roleId: Long) = chamar { cancelarParticipacao(roleId) }

    suspend fun listarParticipantes(roleId: Long) = chamar { listarParticipantes(roleId) }

    /** Rolês em que o usuário confirmou presença. */
    suspend fun listarRolesParticipando(usuarioId: String) = chamar { listarRolesParticipando(usuarioId) }
}

object PerfisServico {
    suspend fun buscarPerfil(id: String) = chamar { buscarPerfil(id) }

    suspend fun atualizarPerfil(id: String, dados: AtualizacaoPerfil) = chamar { atualizarPerfil(id, dados) }
}

object AdminServico {
    /** Volta o banco para os dados de exemplo. Todas as sessões são apagadas, então o usuário sai. */
    suspend fun restaurarDadosExemplo() {
        chamar { restaurarDadosExemplo() }
        Sessao.encerrar()
    }
}
