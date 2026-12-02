package br.com.borauni.sessao

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import br.com.borauni.modelo.RespostaAuth
import br.com.borauni.modelo.UsuarioSessao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Quem está logado no app. Guarda o token do webservice nas SharedPreferences, então o login
 * continua valendo depois de fechar o app. As telas observam [usuario]: quando ele muda
 * (login/logout), a navegação troca sozinha entre as telas de visitante e as abas.
 */
object Sessao {
    private lateinit var prefs: SharedPreferences

    private val _usuario = MutableStateFlow<UsuarioSessao?>(null)
    val usuario: StateFlow<UsuarioSessao?> = _usuario.asStateFlow()

    /** Token enviado em toda requisição ao webservice. */
    val token: String? get() = prefs.getString("token", null)

    fun iniciar(context: Context) {
        prefs = context.getSharedPreferences("sessao", Context.MODE_PRIVATE)
        val id = prefs.getString("usuario_id", null)
        val email = prefs.getString("email", null)
        _usuario.value = if (token != null && id != null && email != null) UsuarioSessao(id, email) else null
    }

    fun salvar(resposta: RespostaAuth) {
        prefs.edit {
            putString("token", resposta.token)
            putString("usuario_id", resposta.usuario.id)
            putString("email", resposta.usuario.email)
        }
        _usuario.value = resposta.usuario
    }

    fun encerrar() {
        prefs.edit { clear() }
        _usuario.value = null
    }
}
