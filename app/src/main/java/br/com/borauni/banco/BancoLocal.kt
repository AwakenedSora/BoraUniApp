package br.com.borauni.banco

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import br.com.borauni.modelo.Categoria
import kotlinx.serialization.json.Json

/**
 * Banco de dados local do app: um arquivo SQLite ("borauni.db") salvo no próprio celular.
 * Substitui o Postgres do Supabase; não precisa de internet nem de conta em nenhum serviço.
 */
@Database(
    entities = [
        UsuarioEntity::class,
        PerfilEntity::class,
        RoleEntity::class,
        ParticipacaoEntity::class,
        SessaoEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Conversores::class)
abstract class BancoLocal : RoomDatabase() {
    abstract fun usuarios(): UsuarioDao
    abstract fun sessoes(): SessaoDao
    abstract fun perfis(): PerfilDao
    abstract fun roles(): RoleDao
    abstract fun participacoes(): ParticipacaoDao

    companion object {
        fun criar(context: Context): BancoLocal =
            Room.databaseBuilder(context, BancoLocal::class.java, "borauni.db").build()
    }
}

/** Ensina o Room a guardar tipos que o SQLite não tem (lista de texto e categoria). */
class Conversores {
    @TypeConverter
    fun listaParaTexto(lista: List<String>): String = Json.encodeToString(lista)

    @TypeConverter
    fun textoParaLista(texto: String): List<String> = Json.decodeFromString(texto)

    // Guarda "esporte", "lazer"... igual ao enum `categoria` do esquema do Supabase
    @TypeConverter
    fun categoriaParaTexto(categoria: Categoria?): String? = categoria?.valor

    @TypeConverter
    fun textoParaCategoria(texto: String?): Categoria? = Categoria.deValor(texto)
}
