package br.com.borauni.ui.navegacao

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.com.borauni.R
import br.com.borauni.sessao.Sessao
import br.com.borauni.ui.telas.BoasVindas
import br.com.borauni.ui.telas.Cadastro
import br.com.borauni.ui.telas.Criar
import br.com.borauni.ui.telas.DetalhesRole
import br.com.borauni.ui.telas.Explorar
import br.com.borauni.ui.telas.Inicio
import br.com.borauni.ui.telas.Login
import br.com.borauni.ui.telas.MeuPerfil

/**
 * Decide o que aparece com e sem login (o _layout.tsx com Stack.Protected da versão Expo).
 * Quem não está logado só alcança boas-vindas/login/cadastro; quem está, só as abas e os detalhes.
 * Como a decisão observa a Sessao, entrar ou sair troca as telas sozinho.
 */
@Composable
fun Navegacao() {
    val usuario by Sessao.usuario.collectAsState()
    if (usuario == null) NavegacaoVisitante() else NavegacaoLogado()
}

@Composable
private fun NavegacaoVisitante() {
    val nav = rememberNavController()
    NavHost(nav, startDestination = "boas_vindas") {
        composable("boas_vindas") {
            BoasVindas(aoCriarConta = { nav.navigate("cadastro") }, aoEntrar = { nav.navigate("login") })
        }
        composable("login") {
            Login(
                aoVoltar = { nav.popBackStack() },
                aoIrParaCadastro = { nav.navigate("cadastro") { popUpTo("login") { inclusive = true } } },
            )
        }
        composable("cadastro") {
            Cadastro(aoVoltar = { nav.popBackStack() })
        }
    }
}

private data class Aba(val rota: String, val rotulo: String, @DrawableRes val icone: Int)

private val ABAS = listOf(
    Aba("inicio", "Início", R.drawable.ic_inicio),
    Aba("explorar", "Explorar", R.drawable.ic_explorar),
    Aba("criar", "Criar", R.drawable.ic_criar),
    Aba("perfil", "Perfil", R.drawable.ic_perfil),
)

@Composable
private fun NavegacaoLogado() {
    val nav = rememberNavController()
    val rotaAtual = nav.currentBackStackEntryAsState().value?.destination?.route
    val abrirRole: (Long) -> Unit = { id -> nav.navigate("role/$id") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            // A barra de abas some na tela de detalhes, como no app Expo
            if (ABAS.any { it.rota == rotaAtual }) BarraDeAbas(nav, rotaAtual)
        },
    ) { espacos ->
        NavHost(
            nav,
            startDestination = "inicio",
            modifier = Modifier.padding(espacos).consumeWindowInsets(espacos),
        ) {
            composable("inicio") { Inicio(aoAbrirRole = abrirRole, aoCriar = { irParaAba(nav, "criar") }) }
            composable("explorar") { Explorar(aoAbrirRole = abrirRole) }
            composable("criar") {
                Criar(aoPublicar = { id -> nav.navigate("role/$id") })
            }
            composable("perfil") { MeuPerfil(aoAbrirRole = abrirRole) }
            composable("role/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entrada ->
                DetalhesRole(roleId = entrada.arguments!!.getLong("id"), aoVoltar = { nav.popBackStack() })
            }
        }
    }
}

@Composable
private fun BarraDeAbas(nav: NavHostController, rotaAtual: String?) {
    val cores = MaterialTheme.colorScheme
    NavigationBar(containerColor = cores.background) {
        ABAS.forEach { aba ->
            NavigationBarItem(
                selected = aba.rota == rotaAtual,
                onClick = { irParaAba(nav, aba.rota) },
                icon = { Icon(painterResource(aba.icone), contentDescription = null) },
                label = { Text(aba.rotulo) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = cores.primary,
                    selectedTextColor = cores.primary,
                    indicatorColor = cores.surfaceVariant,
                ),
            )
        }
    }
}

/** Troca de aba sem empilhar telas, guardando o estado de cada aba (ex.: o formulário de Criar). */
private fun irParaAba(nav: NavHostController, rota: String) {
    nav.navigate(rota) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
