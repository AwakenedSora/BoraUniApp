package br.com.borauni

import android.app.Application
import br.com.borauni.banco.BancoLocal
import br.com.borauni.sessao.Sessao
import br.com.borauni.webservice.ServidorBoraUni

/**
 * Primeira coisa que roda quando o app abre (antes de qualquer tela).
 * Liga as três camadas:
 *   1. abre o banco SQLite (Room);
 *   2. lê a sessão salva (quem está logado);
 *   3. sobe o webservice REST na porta 8080, que usa o banco.
 * Depois disso, as telas falam só com o webservice, por HTTP.
 */
class BoraUniApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val banco = BancoLocal.criar(this)
        Sessao.iniciar(this)
        ServidorBoraUni.iniciar(banco)
    }
}
