package br.com.borauni.webservice

import androidx.room.withTransaction
import br.com.borauni.banco.BancoLocal
import br.com.borauni.banco.DadosExemplo
import br.com.borauni.banco.ParticipacaoEntity
import br.com.borauni.banco.PerfilEntity
import br.com.borauni.banco.RoleEntity
import br.com.borauni.banco.RoleLinha
import br.com.borauni.banco.SessaoEntity
import br.com.borauni.banco.UsuarioEntity
import br.com.borauni.modelo.AtualizacaoPerfil
import br.com.borauni.modelo.Criador
import br.com.borauni.modelo.DadosCadastro
import br.com.borauni.modelo.DadosLogin
import br.com.borauni.modelo.FiltrosRoles
import br.com.borauni.modelo.NovoRole
import br.com.borauni.modelo.Perfil
import br.com.borauni.modelo.RespostaAuth
import br.com.borauni.modelo.RoleComDetalhes
import br.com.borauni.modelo.UsuarioSessao
import br.com.borauni.util.hashSenha
import br.com.borauni.util.normalizar
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.UUID

/** Erro com código HTTP; o servidor responde {"erro": message} com esse status. */
class ErroApi(val status: HttpStatusCode, override val message: String) : Exception(message)

/**
 * Regras de negócio do webservice. Faz o papel que no Supabase era dos triggers e das
 * políticas de segurança (RLS): validar dados, checar vagas, exigir login e permissões.
 * As regras ficam no servidor porque o cliente pode ser burlado; o servidor não.
 */
class RegrasBoraUni(private val banco: BancoLocal) {

    // ---------- Dados de exemplo ----------

    suspend fun popularSeVazio() {
        if (banco.usuarios().contar() == 0) DadosExemplo.popular(banco)
    }

    suspend fun restaurarDadosExemplo() {
        withContext(Dispatchers.IO) { banco.clearAllTables() }
        DadosExemplo.popular(banco)
    }

    // ---------- Autenticação ----------

    suspend fun cadastrar(dados: DadosCadastro): RespostaAuth {
        val email = dados.email.trim().lowercase()
        if (listOf(dados.nome, dados.universidade, dados.curso, email).any { it.isBlank() }) {
            throw ErroApi(HttpStatusCode.BadRequest, "Preencha todos os campos.")
        }
        if (!email.contains('@')) throw ErroApi(HttpStatusCode.BadRequest, "E-mail inválido.")
        if (dados.senha.length < 6) {
            throw ErroApi(HttpStatusCode.BadRequest, "A senha precisa ter pelo menos 6 caracteres.")
        }
        if (banco.usuarios().buscarPorEmail(email) != null) {
            throw ErroApi(HttpStatusCode.Conflict, "Já existe uma conta com este e-mail.")
        }

        val id = UUID.randomUUID().toString()
        // Usuário e perfil são criados juntos: ou os dois, ou nenhum
        banco.withTransaction {
            banco.usuarios().inserir(UsuarioEntity(id, email, hashSenha(dados.senha)))
            banco.perfis().inserir(
                PerfilEntity(
                    id = id,
                    nome = dados.nome.trim(),
                    fotoUrl = null,
                    universidade = dados.universidade.trim(),
                    curso = dados.curso.trim(),
                    interesses = emptyList(),
                    criadoEm = System.currentTimeMillis(),
                )
            )
        }
        return abrirSessao(id, email)
    }

    suspend fun entrar(dados: DadosLogin): RespostaAuth {
        val usuario = banco.usuarios().buscarPorEmail(dados.email.trim().lowercase())
        if (usuario == null || usuario.senhaHash != hashSenha(dados.senha)) {
            throw ErroApi(HttpStatusCode.Unauthorized, "E-mail ou senha incorretos.")
        }
        return abrirSessao(usuario.id, usuario.email)
    }

    private suspend fun abrirSessao(usuarioId: String, email: String): RespostaAuth {
        val token = UUID.randomUUID().toString()
        banco.sessoes().inserir(SessaoEntity(token, usuarioId, System.currentTimeMillis()))
        return RespostaAuth(token, UsuarioSessao(usuarioId, email))
    }

    suspend fun sair(token: String?) {
        if (token != null) banco.sessoes().apagar(token)
    }

    /** Descobre quem está fazendo a requisição pelo token; sem token válido, responde 401. */
    suspend fun usuarioDoToken(token: String?): UsuarioSessao {
        val sessao = token?.let { banco.sessoes().buscar(it) }
        val usuario = sessao?.let { banco.usuarios().buscarPorId(it.usuarioId) }
            ?: throw ErroApi(HttpStatusCode.Unauthorized, "Sessão expirada. Entre novamente.")
        return UsuarioSessao(usuario.id, usuario.email)
    }

    // ---------- Rolês ----------

    suspend fun listarRoles(filtros: FiltrosRoles): List<RoleComDetalhes> {
        val inicio = Instant.now() // não lista rolês que já passaram
        val busca = normalizar(filtros.busca)
        val cidade = normalizar(filtros.cidade)

        // O SQL filtra por data e categoria; a busca por texto ignora acentos, por isso é feita aqui
        return banco.roles()
            .listar(inicio.toEpochMilli(), filtros.ate?.toEpochMilli(), filtros.categoria)
            .filter {
                normalizar("${it.role.titulo} ${it.role.descricao}").contains(busca) &&
                    normalizar(it.role.cidade).contains(cidade)
            }
            .map { it.paraApi() }
    }

    suspend fun buscarRole(id: Long): RoleComDetalhes =
        banco.roles().buscar(id)?.paraApi() ?: throw roleNaoEncontrado()

    suspend fun criarRole(criadorId: String, novo: NovoRole): Long {
        val titulo = novo.titulo.trim()
        if (titulo.length !in 3..100) {
            throw ErroApi(HttpStatusCode.BadRequest, "O título precisa ter entre 3 e 100 caracteres.")
        }
        if (novo.local.isBlank() || novo.cidade.isBlank()) {
            throw ErroApi(HttpStatusCode.BadRequest, "Informe o local e a cidade.")
        }
        val data = try {
            Instant.parse(novo.data)
        } catch (_: DateTimeParseException) {
            throw ErroApi(HttpStatusCode.BadRequest, "Data inválida.")
        }
        if (data.isBefore(Instant.now())) {
            throw ErroApi(HttpStatusCode.BadRequest, "O rolê precisa ser numa data futura.")
        }
        if (novo.limiteParticipantes != null && novo.limiteParticipantes < 1) {
            throw ErroApi(HttpStatusCode.BadRequest, "O limite de participantes precisa ser maior que zero.")
        }

        return banco.roles().inserir(
            RoleEntity(
                titulo = titulo,
                descricao = novo.descricao.trim(),
                categoria = novo.categoria,
                data = data.toEpochMilli(),
                local = novo.local.trim(),
                cidade = novo.cidade.trim(),
                limiteParticipantes = novo.limiteParticipantes,
                criadorId = criadorId,
                criadoEm = System.currentTimeMillis(),
            )
        )
    }

    suspend fun listarRolesCriados(usuarioId: String) =
        banco.roles().criadosPor(usuarioId).map { it.paraApi() }

    suspend fun listarRolesParticipando(usuarioId: String) =
        banco.roles().participandoDe(usuarioId).map { it.paraApi() }

    // ---------- Participações ----------

    /**
     * Confirma presença. Contar as vagas e inserir acontecem na mesma transação,
     * para dois usuários não ocuparem a última vaga ao mesmo tempo.
     */
    suspend fun participar(usuarioId: String, roleId: Long) {
        banco.withTransaction {
            val role = banco.roles().buscarEntidade(roleId) ?: throw roleNaoEncontrado()
            if (banco.participacoes().existe(roleId, usuarioId)) {
                throw ErroApi(HttpStatusCode.Conflict, "Você já confirmou presença neste rolê.")
            }
            val limite = role.limiteParticipantes
            if (limite != null && banco.participacoes().contar(roleId) >= limite) {
                throw ErroApi(HttpStatusCode.Conflict, "Este rolê está lotado.")
            }
            banco.participacoes().inserir(
                ParticipacaoEntity(roleId, usuarioId, criadoEm = System.currentTimeMillis())
            )
        }
    }

    suspend fun cancelarParticipacao(usuarioId: String, roleId: Long) {
        banco.participacoes().apagar(roleId, usuarioId)
    }

    suspend fun listarParticipantes(roleId: Long): List<Perfil> =
        banco.perfis().participantesDoRole(roleId).map { it.paraApi() }

    // ---------- Perfis ----------

    suspend fun buscarPerfil(id: String): Perfil =
        banco.perfis().buscar(id)?.paraApi()
            ?: throw ErroApi(HttpStatusCode.NotFound, "Perfil não encontrado.")

    suspend fun atualizarPerfil(usuarioId: String, id: String, dados: AtualizacaoPerfil): Perfil {
        if (usuarioId != id) throw ErroApi(HttpStatusCode.Forbidden, "Você só pode editar o seu perfil.")
        val atual = banco.perfis().buscar(id)
            ?: throw ErroApi(HttpStatusCode.NotFound, "Perfil não encontrado.")
        val novo = atual.copy(
            nome = dados.nome?.trim() ?: atual.nome,
            fotoUrl = dados.fotoUrl ?: atual.fotoUrl,
            universidade = dados.universidade?.trim() ?: atual.universidade,
            curso = dados.curso?.trim() ?: atual.curso,
            interesses = dados.interesses ?: atual.interesses,
        )
        banco.perfis().atualizar(novo)
        return novo.paraApi()
    }

    private fun roleNaoEncontrado() = ErroApi(HttpStatusCode.NotFound, "Rolê não encontrado.")
}

// ---------- Conversão das linhas do banco para o formato JSON da API ----------

private fun Long.paraIso(): String = Instant.ofEpochMilli(this).toString()

private fun PerfilEntity.paraApi() = Perfil(
    id = id,
    nome = nome,
    fotoUrl = fotoUrl,
    universidade = universidade,
    curso = curso,
    interesses = interesses,
    criadoEm = criadoEm.paraIso(),
)

private fun RoleLinha.paraApi() = RoleComDetalhes(
    id = role.id,
    titulo = role.titulo,
    descricao = role.descricao,
    categoria = role.categoria,
    data = role.data.paraIso(),
    local = role.local,
    cidade = role.cidade,
    limiteParticipantes = role.limiteParticipantes,
    criadorId = role.criadorId,
    criadoEm = role.criadoEm.paraIso(),
    criador = criadorNome?.let { Criador(it, criadorFotoUrl) },
    totalParticipantes = totalParticipantes,
)
