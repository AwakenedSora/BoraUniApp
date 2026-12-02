package br.com.borauni.banco

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import br.com.borauni.modelo.Categoria

/*
 * Tabelas do banco SQLite. São as mesmas de supabase/migrations/…_esquema_inicial.sql do projeto Expo,
 * com os mesmos nomes de colunas. A tabela `usuarios` faz o papel do `auth.users` do Supabase,
 * e `sessoes` guarda os tokens de login.
 * Datas ficam em milissegundos (Long): assim o SQLite compara e ordena por data sem erro.
 */

@Entity(tableName = "usuarios", indices = [Index(value = ["email"], unique = true)])
data class UsuarioEntity(
    @PrimaryKey val id: String,
    val email: String,
    /** Nunca a senha em si: só o hash SHA-256 dela. */
    @ColumnInfo(name = "senha_hash") val senhaHash: String,
)

@Entity(
    tableName = "perfis",
    foreignKeys = [
        ForeignKey(UsuarioEntity::class, ["id"], ["id"], onDelete = ForeignKey.CASCADE),
    ],
)
data class PerfilEntity(
    @PrimaryKey val id: String,
    val nome: String,
    @ColumnInfo(name = "foto_url") val fotoUrl: String?,
    val universidade: String,
    val curso: String,
    val interesses: List<String>,
    @ColumnInfo(name = "criado_em") val criadoEm: Long,
)

@Entity(
    tableName = "roles",
    foreignKeys = [
        ForeignKey(PerfilEntity::class, ["id"], ["criador_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("data"), Index("criador_id")],
)
data class RoleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titulo: String,
    val descricao: String,
    val categoria: Categoria,
    val data: Long,
    val local: String,
    val cidade: String,
    @ColumnInfo(name = "limite_participantes") val limiteParticipantes: Int?,
    @ColumnInfo(name = "criador_id") val criadorId: String,
    @ColumnInfo(name = "criado_em") val criadoEm: Long,
)

@Entity(
    tableName = "participacoes",
    primaryKeys = ["role_id", "usuario_id"],
    foreignKeys = [
        ForeignKey(RoleEntity::class, ["id"], ["role_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(PerfilEntity::class, ["id"], ["usuario_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("usuario_id")],
)
data class ParticipacaoEntity(
    @ColumnInfo(name = "role_id") val roleId: Long,
    @ColumnInfo(name = "usuario_id") val usuarioId: String,
    val status: String = "confirmado",
    @ColumnInfo(name = "criado_em") val criadoEm: Long,
)

@Entity(
    tableName = "sessoes",
    foreignKeys = [
        ForeignKey(UsuarioEntity::class, ["id"], ["usuario_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("usuario_id")],
)
data class SessaoEntity(
    @PrimaryKey val token: String,
    @ColumnInfo(name = "usuario_id") val usuarioId: String,
    @ColumnInfo(name = "criado_em") val criadoEm: Long,
)

/** Resultado da consulta de rolês: a linha da tabela + organizador + total de participantes. */
data class RoleLinha(
    @Embedded val role: RoleEntity,
    @ColumnInfo(name = "criador_nome") val criadorNome: String?,
    @ColumnInfo(name = "criador_foto_url") val criadorFotoUrl: String?,
    @ColumnInfo(name = "total_participantes") val totalParticipantes: Int,
)
