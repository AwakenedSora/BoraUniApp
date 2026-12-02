package br.com.borauni.banco

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import br.com.borauni.modelo.Categoria

/*
 * DAOs (Data Access Objects): cada função é uma consulta SQL. O Room confere o SQL na compilação
 * (erro de digitação em coluna = erro de build) e gera o código que executa a consulta.
 * Só o webservice usa os DAOs; as telas nunca acessam o banco diretamente.
 */

@Dao
interface UsuarioDao {
    @Insert
    suspend fun inserir(usuario: UsuarioEntity)

    @Query("SELECT * FROM usuarios WHERE email = :email")
    suspend fun buscarPorEmail(email: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE id = :id")
    suspend fun buscarPorId(id: String): UsuarioEntity?

    @Query("SELECT COUNT(*) FROM usuarios")
    suspend fun contar(): Int
}

@Dao
interface SessaoDao {
    @Insert
    suspend fun inserir(sessao: SessaoEntity)

    @Query("SELECT * FROM sessoes WHERE token = :token")
    suspend fun buscar(token: String): SessaoEntity?

    @Query("DELETE FROM sessoes WHERE token = :token")
    suspend fun apagar(token: String)
}

@Dao
interface PerfilDao {
    @Insert
    suspend fun inserir(perfil: PerfilEntity)

    @Update
    suspend fun atualizar(perfil: PerfilEntity)

    @Query("SELECT * FROM perfis WHERE id = :id")
    suspend fun buscar(id: String): PerfilEntity?

    /** Quem confirmou presença no rolê, na ordem em que confirmou. */
    @Query(
        """
        SELECT p.* FROM participacoes pa
        JOIN perfis p ON p.id = pa.usuario_id
        WHERE pa.role_id = :roleId
        ORDER BY pa.criado_em
        """
    )
    suspend fun participantesDoRole(roleId: Long): List<PerfilEntity>
}

/** Rolê + nome/foto do organizador (JOIN) + total de participantes (subconsulta COUNT). */
private const val ROLES_COM_DETALHES = """
    SELECT r.*,
           p.nome AS criador_nome,
           p.foto_url AS criador_foto_url,
           (SELECT COUNT(*) FROM participacoes pa WHERE pa.role_id = r.id) AS total_participantes
    FROM roles r
    LEFT JOIN perfis p ON p.id = r.criador_id
"""

@Dao
interface RoleDao {
    @Insert
    suspend fun inserir(role: RoleEntity): Long

    @Query("SELECT * FROM roles WHERE id = :id")
    suspend fun buscarEntidade(id: Long): RoleEntity?

    @Query(
        ROLES_COM_DETALHES + """
        WHERE r.data >= :inicio
          AND (:ate IS NULL OR r.data <= :ate)
          AND (:categoria IS NULL OR r.categoria = :categoria)
        ORDER BY r.data
        """
    )
    suspend fun listar(inicio: Long, ate: Long?, categoria: Categoria?): List<RoleLinha>

    @Query(ROLES_COM_DETALHES + " WHERE r.id = :id")
    suspend fun buscar(id: Long): RoleLinha?

    @Query(ROLES_COM_DETALHES + " WHERE r.criador_id = :usuarioId ORDER BY r.data DESC")
    suspend fun criadosPor(usuarioId: String): List<RoleLinha>

    @Query(
        ROLES_COM_DETALHES + """
        WHERE r.id IN (SELECT role_id FROM participacoes WHERE usuario_id = :usuarioId)
        ORDER BY r.data
        """
    )
    suspend fun participandoDe(usuarioId: String): List<RoleLinha>
}

@Dao
interface ParticipacaoDao {
    @Insert
    suspend fun inserir(participacao: ParticipacaoEntity)

    @Query("DELETE FROM participacoes WHERE role_id = :roleId AND usuario_id = :usuarioId")
    suspend fun apagar(roleId: Long, usuarioId: String)

    @Query("SELECT COUNT(*) FROM participacoes WHERE role_id = :roleId")
    suspend fun contar(roleId: Long): Int

    @Query("SELECT EXISTS(SELECT 1 FROM participacoes WHERE role_id = :roleId AND usuario_id = :usuarioId)")
    suspend fun existe(roleId: Long, usuarioId: String): Boolean
}
