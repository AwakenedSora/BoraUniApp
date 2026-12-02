package br.com.borauni.modelo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Contrato do webservice: o formato JSON que o servidor envia e o app recebe.
 * As mesmas classes são usadas pelos dois lados, então nunca ficam fora de sincronia.
 * Os nomes em snake_case (@SerialName) são os mesmos da versão Expo/Supabase do BoraUni.
 */

@Serializable
enum class Categoria(val rotulo: String) {
    @SerialName("esporte") ESPORTE("Esporte"),
    @SerialName("lazer") LAZER("Lazer"),
    @SerialName("estudos") ESTUDOS("Estudos"),
    @SerialName("cultura") CULTURA("Cultura");

    /** Como a categoria aparece no JSON, na URL e no banco: "esporte", "lazer"... */
    val valor: String get() = name.lowercase()

    companion object {
        fun deValor(valor: String?): Categoria? = entries.firstOrNull { it.valor == valor }
    }
}

@Serializable
data class Perfil(
    val id: String,
    val nome: String,
    @SerialName("foto_url") val fotoUrl: String? = null,
    val universidade: String,
    val curso: String,
    val interesses: List<String> = emptyList(),
    @SerialName("criado_em") val criadoEm: String,
)

@Serializable
data class Criador(
    val nome: String,
    @SerialName("foto_url") val fotoUrl: String? = null,
)

/** Rolê com o organizador e o total de participantes, como aparece no feed. */
@Serializable
data class RoleComDetalhes(
    val id: Long,
    val titulo: String,
    val descricao: String,
    val categoria: Categoria,
    /** Data e hora em ISO-8601 (UTC), ex.: "2026-12-03T21:00:00Z". */
    val data: String,
    val local: String,
    val cidade: String,
    @SerialName("limite_participantes") val limiteParticipantes: Int? = null,
    @SerialName("criador_id") val criadorId: String,
    @SerialName("criado_em") val criadoEm: String,
    val criador: Criador? = null,
    @SerialName("total_participantes") val totalParticipantes: Int,
)

/** Filtros da busca de rolês (viram parâmetros na URL: /api/roles?busca=...&categoria=...). */
data class FiltrosRoles(
    val busca: String = "",
    val categoria: Categoria? = null,
    val cidade: String = "",
    /** Até quando (null = sem limite). Rolês que já passaram nunca aparecem. */
    val ate: java.time.Instant? = null,
)

@Serializable
data class NovoRole(
    val titulo: String,
    val descricao: String,
    val categoria: Categoria,
    val data: String,
    val local: String,
    val cidade: String,
    @SerialName("limite_participantes") val limiteParticipantes: Int? = null,
)

@Serializable
data class AtualizacaoPerfil(
    val nome: String? = null,
    @SerialName("foto_url") val fotoUrl: String? = null,
    val universidade: String? = null,
    val curso: String? = null,
    val interesses: List<String>? = null,
)

@Serializable
data class DadosCadastro(
    val email: String,
    val senha: String,
    val nome: String,
    val universidade: String,
    val curso: String,
)

@Serializable
data class DadosLogin(val email: String, val senha: String)

/** Usuário logado (mesmo formato do `session.user` do Supabase). */
@Serializable
data class UsuarioSessao(val id: String, val email: String)

@Serializable
data class RespostaAuth(val token: String, val usuario: UsuarioSessao)

@Serializable
data class IdCriado(val id: Long)

/** Corpo de toda resposta de erro do webservice: {"erro": "mensagem para o usuário"}. */
@Serializable
data class MensagemErro(val erro: String)
