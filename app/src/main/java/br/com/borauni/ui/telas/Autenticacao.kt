package br.com.borauni.ui.telas

import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import br.com.borauni.banco.ContaDemo
import br.com.borauni.cliente.ErroDoApp
import br.com.borauni.modelo.DadosCadastro
import br.com.borauni.servicos.AuthServico
import br.com.borauni.ui.componentes.Botao
import br.com.borauni.ui.componentes.Campo
import br.com.borauni.ui.componentes.LocalAvisos
import br.com.borauni.ui.componentes.TelaComBarra
import br.com.borauni.ui.componentes.Texto
import br.com.borauni.ui.componentes.TipoTexto
import br.com.borauni.ui.componentes.VarianteBotao
import kotlinx.coroutines.launch

/** Entrar */
@Composable
fun Login(aoVoltar: () -> Unit, aoIrParaCadastro: () -> Unit) {
    val avisos = LocalAvisos.current
    val escopo = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf("") }
    var senha by rememberSaveable { mutableStateOf("") }
    var enviando by remember { mutableStateOf(false) }

    fun entrar() = escopo.launch {
        enviando = true
        try {
            // Ao logar, a Sessao muda e a navegação troca para as abas automaticamente
            AuthServico.entrar(email.trim(), senha)
        } catch (e: ErroDoApp) {
            avisos.avisar("Não foi possível entrar", e.message)
        } finally {
            enviando = false
        }
    }

    TelaComBarra("Entrar", aoVoltar) {
        Campo("E-mail", email, { email = it }, teclado = KeyboardType.Email)
        Campo("Senha", senha, { senha = it }, senha = true)

        Botao("Entrar", onClick = { entrar() }, carregando = enviando, habilitado = email.isNotBlank() && senha.isNotEmpty())

        Botao(
            "Entrar com a conta de demonstração",
            variante = VarianteBotao.Secundario,
            onClick = {
                email = ContaDemo.EMAIL
                senha = ContaDemo.SENHA
            },
        )

        Texto(
            "Ainda não tem conta? Cadastre-se",
            tipo = TipoTexto.Link,
            cor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable(onClick = aoIrParaCadastro),
        )
    }
}

/** Criar conta */
@Composable
fun Cadastro(aoVoltar: () -> Unit) {
    val avisos = LocalAvisos.current
    val escopo = rememberCoroutineScope()
    var nome by rememberSaveable { mutableStateOf("") }
    var universidade by rememberSaveable { mutableStateOf("") }
    var curso by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var senha by rememberSaveable { mutableStateOf("") }
    var enviando by remember { mutableStateOf(false) }

    val completo = nome.isNotBlank() && universidade.isNotBlank() && curso.isNotBlank() &&
        email.isNotBlank() && senha.length >= 6

    fun cadastrar() = escopo.launch {
        enviando = true
        try {
            // O usuário já fica logado e a navegação leva para as abas
            AuthServico.cadastrar(
                DadosCadastro(
                    email = email.trim(),
                    senha = senha,
                    nome = nome.trim(),
                    universidade = universidade.trim(),
                    curso = curso.trim(),
                )
            )
        } catch (e: ErroDoApp) {
            avisos.avisar("Não foi possível criar a conta", e.message)
        } finally {
            enviando = false
        }
    }

    TelaComBarra("Criar conta", aoVoltar) {
        Campo("Nome", nome, { nome = it }, capitalizacao = KeyboardCapitalization.Words)
        Campo("Universidade", universidade, { universidade = it }, dica = "Ex.: UFG, PUC Goiás")
        Campo("Curso", curso, { curso = it })
        Campo("E-mail", email, { email = it }, teclado = KeyboardType.Email)
        Campo("Senha (mínimo 6 caracteres)", senha, { senha = it }, senha = true)

        Botao("Criar conta", onClick = { cadastrar() }, carregando = enviando, habilitado = completo)
    }
}
