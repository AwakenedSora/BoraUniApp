package br.com.borauni.cliente

import br.com.borauni.modelo.AtualizacaoPerfil
import br.com.borauni.modelo.DadosCadastro
import br.com.borauni.modelo.DadosLogin
import br.com.borauni.modelo.IdCriado
import br.com.borauni.modelo.NovoRole
import br.com.borauni.modelo.Perfil
import br.com.borauni.modelo.RespostaAuth
import br.com.borauni.modelo.RoleComDetalhes
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Os endpoints do webservice, do ponto de vista do app. O Retrofit lê as anotações e
 * gera sozinho o código que monta a requisição HTTP e converte o JSON de resposta.
 */
interface ApiBoraUni {

    @POST("api/auth/cadastro")
    suspend fun cadastrar(@Body dados: DadosCadastro): RespostaAuth

    @POST("api/auth/login")
    suspend fun entrar(@Body dados: DadosLogin): RespostaAuth

    @POST("api/auth/logout")
    suspend fun sair()

    @GET("api/roles")
    suspend fun listarRoles(
        @Query("busca") busca: String?,
        @Query("categoria") categoria: String?,
        @Query("cidade") cidade: String?,
        @Query("ate") ate: String?,
    ): List<RoleComDetalhes>

    @GET("api/roles/{id}")
    suspend fun buscarRole(@Path("id") id: Long): RoleComDetalhes

    @POST("api/roles")
    suspend fun criarRole(@Body novo: NovoRole): IdCriado

    @GET("api/roles/{id}/participantes")
    suspend fun listarParticipantes(@Path("id") roleId: Long): List<Perfil>

    @POST("api/roles/{id}/participacao")
    suspend fun participar(@Path("id") roleId: Long)

    @DELETE("api/roles/{id}/participacao")
    suspend fun cancelarParticipacao(@Path("id") roleId: Long)

    @GET("api/perfis/{id}")
    suspend fun buscarPerfil(@Path("id") id: String): Perfil

    @PATCH("api/perfis/{id}")
    suspend fun atualizarPerfil(@Path("id") id: String, @Body dados: AtualizacaoPerfil): Perfil

    @GET("api/perfis/{id}/roles-criados")
    suspend fun listarRolesCriados(@Path("id") usuarioId: String): List<RoleComDetalhes>

    @GET("api/perfis/{id}/roles-participando")
    suspend fun listarRolesParticipando(@Path("id") usuarioId: String): List<RoleComDetalhes>

    @POST("api/admin/restaurar")
    suspend fun restaurarDadosExemplo()
}
