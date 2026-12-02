package br.com.borauni.banco

import androidx.room.withTransaction
import br.com.borauni.modelo.Categoria
import br.com.borauni.util.hashSenha
import java.time.ZonedDateTime

/** Conta de demonstração já cadastrada. */
object ContaDemo {
    const val EMAIL = "demo@borauni.app"
    const val SENHA = "123456"
}

/**
 * Usuários, rolês e participações de exemplo (os mesmos da versão Expo).
 * São gravados na primeira vez que o app abre, e de novo ao tocar em "Restaurar dados de exemplo".
 */
object DadosExemplo {

    /** Data daqui a `dias` dias, no horário dado, em milissegundos. */
    private fun daquiA(dias: Long, hora: Int, minuto: Int = 0): Long =
        ZonedDateTime.now()
            .plusDays(dias)
            .withHour(hora).withMinute(minuto).withSecond(0).withNano(0)
            .toInstant().toEpochMilli()

    suspend fun popular(banco: BancoLocal) {
        val agora = System.currentTimeMillis()

        banco.withTransaction {
            val usuarios = listOf(
                UsuarioEntity("ana", ContaDemo.EMAIL, hashSenha(ContaDemo.SENHA)),
                UsuarioEntity("lucas", "lucas@borauni.app", hashSenha("123456")),
                UsuarioEntity("marina", "marina@borauni.app", hashSenha("123456")),
            )
            usuarios.forEach { banco.usuarios().inserir(it) }

            listOf(
                PerfilEntity("ana", "Ana Souza", null, "UFG", "Engenharia de Software",
                    listOf("Futebol", "Games", "Corrida"), agora),
                PerfilEntity("lucas", "Lucas Ferreira", null, "PUC Goiás", "Direito",
                    listOf("Futebol", "Vôlei"), agora),
                PerfilEntity("marina", "Marina Costa", null, "IFG", "Design Gráfico",
                    listOf("Poesia", "Estudos", "Fotografia"), agora),
            ).forEach { banco.perfis().inserir(it) }

            listOf(
                RoleEntity(1, "Futebol society no fim da tarde",
                    "Pelada tranquila, todos os níveis. Leve água e chuteira society.",
                    Categoria.ESPORTE, daquiA(1, 18), "Quadra do Campus Samambaia (UFG)", "Goiânia",
                    14, "lucas", agora),
                RoleEntity(2, "Grupo de estudos de Cálculo I",
                    "Revisão para a prova: limites e derivadas. Traga suas dúvidas!",
                    Categoria.ESTUDOS, daquiA(2, 14), "Biblioteca Central da UFG", "Goiânia",
                    8, "marina", agora),
                RoleEntity(3, "Corrida no Parque Vaca Brava", "5 km em ritmo leve, depois um açaí.",
                    Categoria.ESPORTE, daquiA(3, 7), "Parque Vaca Brava", "Goiânia",
                    null, "ana", agora),
                RoleEntity(4, "Sarau de poesia universitária",
                    "Microfone aberto: leia um texto seu ou só venha ouvir.",
                    Categoria.CULTURA, daquiA(4, 19, 30), "Centro Cultural Oscar Niemeyer", "Goiânia",
                    null, "marina", agora),
                RoleEntity(5, "Vôlei de areia", "",
                    Categoria.ESPORTE, daquiA(5, 16), "Parque da Criança", "Aparecida de Goiânia",
                    12, "lucas", agora),
                RoleEntity(6, "Piquenique no Bosque dos Buritis",
                    "Cada um leva algo para dividir. Vai ter violão!",
                    Categoria.LAZER, daquiA(6, 10), "Bosque dos Buritis", "Goiânia",
                    20, "lucas", agora),
            ).forEach { banco.roles().inserir(it) }

            listOf(1L to "ana", 1L to "marina", 2L to "lucas", 4L to "ana").forEach { (roleId, usuarioId) ->
                banco.participacoes().inserir(ParticipacaoEntity(roleId, usuarioId, criadoEm = agora))
            }
        }
    }
}
