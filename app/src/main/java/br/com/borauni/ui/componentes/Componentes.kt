package br.com.borauni.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.borauni.modelo.Perfil
import br.com.borauni.modelo.RoleComDetalhes
import br.com.borauni.ui.tema.Espaco
import br.com.borauni.util.formatarData
import br.com.borauni.util.iniciais

/*
 * Componentes reutilizáveis: os mesmos de src/components/ da versão Expo, agora como funções
 * @Composable. A ideia é a mesma do React: a tela é uma função do estado, e quando o estado
 * muda o Compose redesenha só o que mudou.
 */

// ---------- Texto (themed-text.tsx) ----------

enum class TipoTexto(val estilo: TextStyle) {
    Titulo(TextStyle(fontSize = 48.sp, lineHeight = 52.sp, fontWeight = FontWeight.SemiBold)),
    Subtitulo(TextStyle(fontSize = 32.sp, lineHeight = 44.sp, fontWeight = FontWeight.SemiBold)),
    Padrao(TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium)),
    Pequeno(TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)),
    PequenoNegrito(TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)),
    Link(TextStyle(fontSize = 14.sp, lineHeight = 30.sp, fontWeight = FontWeight.Medium)),
}

@Composable
fun Texto(
    texto: String,
    modifier: Modifier = Modifier,
    tipo: TipoTexto = TipoTexto.Padrao,
    cor: Color = MaterialTheme.colorScheme.onBackground,
    alinhamento: TextAlign? = null,
) {
    Text(texto, modifier = modifier, style = tipo.estilo, color = cor, textAlign = alinhamento)
}

// ---------- Botão (botao.tsx) ----------

enum class VarianteBotao { Primario, Secundario, Perigo }

@Composable
fun Botao(
    titulo: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variante: VarianteBotao = VarianteBotao.Primario,
    carregando: Boolean = false,
    habilitado: Boolean = true,
) {
    val cores = MaterialTheme.colorScheme
    val fundo = when (variante) {
        VarianteBotao.Primario -> cores.primary
        VarianteBotao.Secundario -> cores.surfaceVariant
        VarianteBotao.Perigo -> cores.error
    }
    val cor = if (variante == VarianteBotao.Secundario) cores.onBackground else cores.onPrimary

    Button(
        onClick = onClick,
        enabled = habilitado && !carregando,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = fundo,
            contentColor = cor,
            disabledContainerColor = fundo.copy(alpha = 0.5f),
            disabledContentColor = cor.copy(alpha = 0.5f),
        ),
    ) {
        if (carregando) {
            CircularProgressIndicator(color = cor, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        } else {
            Text(titulo, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// ---------- Campo de formulário (campo.tsx) ----------

@Composable
fun Campo(
    rotulo: String,
    valor: String,
    aoMudar: (String) -> Unit,
    modifier: Modifier = Modifier,
    dica: String? = null,
    teclado: KeyboardType = KeyboardType.Text,
    senha: Boolean = false,
    multilinha: Boolean = false,
    capitalizacao: KeyboardCapitalization = KeyboardCapitalization.Sentences,
) {
    val cores = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Espaco.um)) {
        Texto(rotulo, tipo = TipoTexto.PequenoNegrito)
        TextField(
            value = valor,
            onValueChange = aoMudar,
            modifier = Modifier.fillMaxWidth().heightIn(min = if (multilinha) 96.dp else 48.dp),
            placeholder = dica?.let { { Text(it) } },
            singleLine = !multilinha,
            visualTransformation = if (senha) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (senha) KeyboardType.Password else teclado,
                capitalization = if (teclado == KeyboardType.Email || senha) KeyboardCapitalization.None else capitalizacao,
                autoCorrectEnabled = !senha && teclado != KeyboardType.Email,
            ),
            shape = RoundedCornerShape(12.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = cores.surfaceVariant,
                unfocusedContainerColor = cores.surfaceVariant,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedPlaceholderColor = cores.onSurfaceVariant,
                unfocusedPlaceholderColor = cores.onSurfaceVariant,
            ),
            textStyle = TextStyle(fontSize = 16.sp),
        )
    }
}

// ---------- Linha de chips (filtro-categoria.tsx) ----------

/**
 * Linha de "chips" para escolher uma opção (categorias, período...).
 * Tocar de novo na opção marcada desmarca (se [permiteNenhum]).
 */
@Composable
fun <T> FiltroCategoria(
    opcoes: List<Pair<T, String>>,
    selecionado: T?,
    aoMudar: (T?) -> Unit,
    permiteNenhum: Boolean = true,
) {
    val cores = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Espaco.dois),
    ) {
        opcoes.forEach { (valor, rotulo) ->
            val ativo = valor == selecionado
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(if (ativo) cores.primary else cores.surfaceVariant)
                    .clickable { aoMudar(if (ativo && permiteNenhum) null else valor) }
                    .padding(horizontal = Espaco.tres, vertical = Espaco.dois),
            ) {
                Texto(rotulo, tipo = TipoTexto.PequenoNegrito, cor = if (ativo) cores.onPrimary else cores.onBackground)
            }
        }
    }
}

// ---------- Avatar (avatar.tsx) ----------

/** Iniciais do nome num círculo. (Upload de foto é um próximo passo, como na versão Expo.) */
@Composable
fun Avatar(nome: String, tamanho: Dp = 40.dp) {
    val cores = MaterialTheme.colorScheme
    Box(
        Modifier.size(tamanho).clip(CircleShape).background(cores.primary),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            iniciais(nome),
            color = cores.onPrimary,
            fontSize = (tamanho.value * 0.4f).sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

// ---------- Card de rolê (card-role.tsx) ----------

/** Card de um rolê no feed; abre a tela de detalhes ao tocar. */
@Composable
fun CardRole(role: RoleComDetalhes, aoTocar: (Long) -> Unit) {
    val cores = MaterialTheme.colorScheme
    val vagas = if (role.limiteParticipantes != null) {
        "${role.totalParticipantes}/${role.limiteParticipantes} vagas"
    } else {
        "${role.totalParticipantes} vão"
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cores.surfaceVariant)
            .clickable { aoTocar(role.id) }
            .padding(Espaco.tres),
        verticalArrangement = Arrangement.spacedBy(Espaco.um),
    ) {
        Box(
            Modifier
                .padding(bottom = Espaco.um)
                .clip(RoundedCornerShape(8.dp))
                .background(cores.primary)
                .padding(horizontal = Espaco.dois),
        ) {
            Texto(role.categoria.rotulo, tipo = TipoTexto.PequenoNegrito, cor = cores.onPrimary)
        }
        Text(role.titulo, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = cores.onBackground)
        Texto(formatarData(role.data), tipo = TipoTexto.Pequeno, cor = cores.onSurfaceVariant)
        Texto("${role.local} · ${role.cidade}", tipo = TipoTexto.Pequeno, cor = cores.onSurfaceVariant)
        Texto(vagas, tipo = TipoTexto.Pequeno)
    }
}

// ---------- Lista de participantes (lista-participantes.tsx) ----------

@Composable
fun ListaParticipantes(participantes: List<Perfil>) {
    if (participantes.isEmpty()) {
        Texto(
            "Ninguém confirmou ainda. Seja o primeiro!",
            tipo = TipoTexto.Pequeno,
            cor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(Espaco.tres)) {
        participantes.forEach { p ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espaco.dois)) {
                Avatar(p.nome, tamanho = 36.dp)
                Column {
                    Texto(p.nome, tipo = TipoTexto.PequenoNegrito)
                    Texto(
                        "${p.curso} · ${p.universidade}",
                        tipo = TipoTexto.Pequeno,
                        cor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Indicador de carregamento centralizado (ActivityIndicator). */
@Composable
fun Carregando() {
    Box(Modifier.fillMaxWidth().padding(Espaco.tres), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}
