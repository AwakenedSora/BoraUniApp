# Bora Uni — Android nativo

Sua universidade. Sua galera. Seus rolês.

Versão Android nativa do BoraUni (antes em React Native + Expo + Supabase). É um projeto
padrão do **Android Studio**: abra a pasta, espere o Gradle sincronizar e aperte ▶ Run.
Funciona em qualquer celular com **Android 8.0 ou mais novo**, sem internet e sem conta em serviço externo.

**Conta de demonstração:** `demo@borauni.app` / `123456` (há um botão que preenche na tela de login).
Também existem `lucas@borauni.app` e `marina@borauni.app`, com a mesma senha.

---

## Como rodar

**No Android Studio:** File → Open → pasta `BoraUniAndroid` → aguarde o "Gradle sync" → escolha
o celular (ou emulador) → ▶ Run.

**No celular, via cabo:** ative "Depuração USB" nas Opções do desenvolvedor, conecte e aperte ▶ Run.

**Gerar o APK para instalar em qualquer celular:**

```bash
./gradlew assembleDebug
# APK em app/build/outputs/apk/debug/app-debug.apk — copie para o celular e instale
```

---

## A stack, e por que cada peça

| Camada | Tecnologia | Substitui (versão Expo) |
| --- | --- | --- |
| Linguagem | **Kotlin** | TypeScript |
| Interface | **Jetpack Compose** + Material 3 | React Native + componentes próprios |
| Navegação | **Navigation Compose** | Expo Router |
| Banco local | **Room** (SQLite) | Supabase (Postgres) / localStorage |
| Webservice | **REST + JSON com Ktor**, rodando dentro do app | API do Supabase |
| Cliente HTTP | **Retrofit** + kotlinx.serialization | supabase-js |
| Build | Gradle (Kotlin DSL) + catálogo de versões | Expo / Metro |

- **Kotlin**: é a linguagem oficial do Android desde 2019. O código fica parecido com o
  TypeScript original (tipos, `data class` no lugar de `type`, `null` seguro), então a lógica foi
  portada quase linha a linha.
- **Jetpack Compose**: o jeito atual de fazer telas no Android, e o padrão de projeto novo do Android
  Studio. Funciona como o React: a tela é uma função do estado (`@Composable`), e quando o estado muda
  ela é redesenhada. Por isso os componentes do BoraUni (`Botao`, `Campo`, `CardRole`,
  `FiltroCategoria`, `Avatar`, `Tela`...) viraram funções com os mesmos nomes. Não há XML de layout.
- **Room**: biblioteca oficial do Google em cima do SQLite, que já vem em todo Android. Você escreve o
  SQL e o Room confere as consultas **na hora de compilar** (coluna com nome errado = erro de build) e
  gera o código chato de ler o resultado. As tabelas são as mesmas da migration do Supabase.
- **REST + JSON**: o tipo de webservice mais usado hoje, o mais fácil de explicar (cada URL é um recurso,
  cada método HTTP é uma ação) e de testar (dá para abrir no navegador). SOAP seria mais verboso (XML,
  WSDL) sem nenhum ganho para este app.
- **Ktor**: framework de servidor HTTP da JetBrains (criadora do Kotlin). Leve o bastante para rodar
  **dentro do celular**, e as rotas ficam muito legíveis:
  `get("/api/roles") { call.respond(regras.listarRoles(filtros)) }`.
- **Retrofit**: o cliente HTTP mais usado no Android. Você descreve a API numa interface com anotações
  (`@GET("api/roles")`) e ele gera o código de requisição e conversão de JSON.

### Por que o webservice roda dentro do app?

O pedido era: **banco local para facilitar a demonstração** e **ter webservice**. Um servidor separado
(num PC ou na nuvem) exigiria internet ou o PC ligado na mesma rede durante a apresentação.
Com o servidor embutido:

- o app funciona sozinho, em qualquer celular, até no modo avião;
- a arquitetura continua sendo **cliente → HTTP → webservice → banco**, igual a um app com back-end
  de verdade (e igual ao que o Supabase fazia);
- na apresentação, dá para abrir `http://<ip-do-celular>:8080/api/roles` no navegador do PC (mesma
  rede Wi-Fi) e mostrar o JSON ao vivo. O endereço aparece na aba **Perfil**;
- para mover o webservice para a nuvem no futuro, basta trocar `URL_BASE` em `ClienteApi.kt`: as
  telas e os serviços não mudam.

---

## Arquitetura

```
 ┌──────────────── Celular (um único app) ────────────────────────────────┐
 │                                                                        │
 │  Telas (Compose)  ──►  servicos/  ──►  Retrofit  ──HTTP/JSON──┐        │
 │   ui/telas             AuthServico      cliente/              │        │
 │   ui/componentes       RolesServico     ClienteApi            ▼        │
 │        ▲               ...                         Webservice Ktor :8080 │
 │        │                                            webservice/Rotas     │
 │      Sessao (token salvo)                           webservice/Regras    │
 │                                                           │              │
 │                                                           ▼              │
 │                                                  Room → SQLite borauni.db│
 └────────────────────────────────────────────────────────────────────────┘
          ▲
          │ http://<ip-do-celular>:8080  (navegador de outro aparelho na mesma rede)
```

Regra principal: **as telas nunca tocam no banco**. Elas chamam os `servicos/`, que fazem HTTP para o
webservice, que é o único que fala com o Room. É a mesma regra da versão Expo ("as telas só acessam
os dados pela pasta `src/services/`").

### Estrutura de pastas

```
app/src/main/
├── AndroidManifest.xml          # permissão de rede, Activity, tema
├── res/                         # ícones, cores, textos, configuração de rede
└── java/br/com/borauni/
    ├── BoraUniApp.kt            # ao abrir o app: banco → sessão → webservice
    ├── MainActivity.kt          # a única Activity; desenha o Compose
    ├── modelo/Modelos.kt        # contrato JSON da API (usado pelo servidor E pelo app)
    ├── banco/                   # Room: tabelas, consultas SQL, dados de exemplo
    ├── webservice/              # servidor Ktor: rotas REST + regras de negócio
    ├── cliente/                 # Retrofit: interface da API + configuração
    ├── servicos/                # o que as telas chamam (= src/services/ do Expo)
    ├── sessao/Sessao.kt         # quem está logado (token salvo no aparelho)
    ├── ui/
    │   ├── tema/                # cores claro/escuro (= constants/theme.ts)
    │   ├── componentes/         # Botao, Campo, CardRole... (= src/components/)
    │   ├── estado/              # rememberRoles (= hooks/use-roles.ts)
    │   ├── navegacao/           # login x abas, barra de abas (= app/_layout.tsx)
    │   └── telas/               # as 8 telas (= src/app/)
    └── util/                    # datas, busca sem acento, hash de senha, IP
```

### Correspondência com a versão Expo

| Expo (antes) | Android nativo (agora) |
| --- | --- |
| `src/app/index.tsx` | `ui/telas/BoasVindas.kt` |
| `src/app/(auth)/login.tsx`, `cadastro.tsx` | `ui/telas/Autenticacao.kt` |
| `src/app/(tabs)/inicio.tsx`, `explorar.tsx` | `ui/telas/Feed.kt` |
| `src/app/(tabs)/criar.tsx` | `ui/telas/Criar.kt` |
| `src/app/(tabs)/perfil.tsx` | `ui/telas/MeuPerfil.kt` |
| `src/app/role/[id].tsx` | `ui/telas/DetalhesRole.kt` |
| `src/app/_layout.tsx` (Stack.Protected) | `ui/navegacao/Navegacao.kt` |
| `src/services/*.ts` | `servicos/Servicos.kt` |
| `src/lib/banco-local.ts` + `supabase/migrations` | `banco/` (Room) |
| triggers e RLS do Supabase | `webservice/RegrasBoraUni.kt` |
| `src/hooks/use-sessao.tsx` | `sessao/Sessao.kt` |
| `src/hooks/use-roles.ts` | `ui/estado/CarregarRoles.kt` |

---

## Como funcionam as funcionalidades principais

### 1. Inicialização (`BoraUniApp.kt`)

Antes de qualquer tela, a classe `Application` abre o banco, lê a sessão salva e sobe o webservice:

```kotlin
val banco = BancoLocal.criar(this)
Sessao.iniciar(this)
ServidorBoraUni.iniciar(banco)
```

`ServidorBoraUni.iniciar` roda numa thread de fundo: se o banco estiver vazio, grava os dados de
exemplo; depois liga o Ktor na porta 8080 e marca `pronto`.

**Por quê:** o webservice precisa existir antes da primeira tela pedir dados. Como subir o servidor
leva alguns milissegundos, o cliente HTTP espera o sinal `pronto` antes da primeira requisição (veja o
item 3), em vez de arriscar um "conexão recusada" logo ao abrir o app.

### 2. Webservice REST (`webservice/`)

**Rotas** (`Rotas.kt`): cada endpoint liga um método HTTP + caminho a uma regra:

| Método | Caminho | Login? | O que faz |
| --- | --- | --- | --- |
| POST | `/api/auth/cadastro` | não | cria conta + perfil, devolve token |
| POST | `/api/auth/login` | não | confere senha, devolve token |
| POST | `/api/auth/logout` | sim | apaga o token |
| GET | `/api/roles?busca=&categoria=&cidade=&ate=` | não | feed / busca com filtros |
| GET | `/api/roles/{id}` | não | um rolê |
| POST | `/api/roles` | sim | cria rolê |
| GET | `/api/roles/{id}/participantes` | não | quem vai |
| POST / DELETE | `/api/roles/{id}/participacao` | sim | confirma / cancela presença |
| GET | `/api/perfis/{id}` | não | perfil |
| PATCH | `/api/perfis/{id}` | sim (só o dono) | edita o perfil |
| GET | `/api/perfis/{id}/roles-criados` · `/roles-participando` | não | listas do perfil |
| POST | `/api/admin/restaurar` | não | volta aos dados de exemplo |

Leituras são públicas de propósito, para dar para abrir no navegador na apresentação.

**Regras** (`RegrasBoraUni.kt`): toda validação importante mora no servidor, porque o cliente pode ser
burlado. Este arquivo faz o papel dos *triggers* e das políticas RLS do Supabase. Exemplo, a regra de
vagas (era o trigger `verificar_vagas`):

```kotlin
suspend fun participar(usuarioId: String, roleId: Long) {
    banco.withTransaction {
        val role = banco.roles().buscarEntidade(roleId) ?: throw roleNaoEncontrado()
        if (banco.participacoes().existe(roleId, usuarioId))
            throw ErroApi(HttpStatusCode.Conflict, "Você já confirmou presença neste rolê.")
        val limite = role.limiteParticipantes
        if (limite != null && banco.participacoes().contar(roleId) >= limite)
            throw ErroApi(HttpStatusCode.Conflict, "Este rolê está lotado.")
        banco.participacoes().inserir(ParticipacaoEntity(roleId, usuarioId, criadoEm = agora))
    }
}
```

**Por quê da transação:** contar as vagas e inserir são dois passos. Dentro de uma transação, duas
pessoas não conseguem pegar a última vaga ao mesmo tempo.

**Erros:** as regras lançam `ErroApi(status, mensagem)`. O plugin `StatusPages` do Ktor transforma isso
numa resposta HTTP com o código certo (400, 401, 403, 404, 409) e o corpo `{"erro": "mensagem"}`.
Assim o app mostra exatamente a mensagem que o servidor mandou.

### 3. Cliente HTTP (`cliente/`)

`ApiBoraUni.kt` descreve os endpoints numa interface; o Retrofit gera a implementação:

```kotlin
@GET("api/roles/{id}")
suspend fun buscarRole(@Path("id") id: Long): RoleComDetalhes
```

`ClienteApi.kt` configura o Retrofit com um **interceptador**, um trecho que roda antes de toda
requisição. Ele (1) espera o webservice ficar pronto e (2) põe o token no cabeçalho
`Authorization: Bearer <token>`. Assim nenhuma tela ou serviço precisa lembrar de mandar o token.

A função `chamar { }` envolve toda chamada e converte qualquer falha em `ErroDoApp` com uma mensagem
legível: lê o `{"erro": ...}` do servidor, trata "sem conexão", e, se o token deixou de valer (401),
encerra a sessão e volta para a tela inicial.

**Por quê:** as telas só precisam de um `try/catch (e: ErroDoApp)` e mostrar `e.message`, igual ao
`avisar(..., mensagemDeErro(e))` da versão Expo.

### 4. Banco local (`banco/`)

- `Entidades.kt`: as tabelas (`usuarios`, `perfis`, `roles`, `participacoes`, `sessoes`), com chaves
  estrangeiras `ON DELETE CASCADE` e índices, como na migration do Supabase.
- `Daos.kt`: as consultas SQL. A do feed junta organizador e total de participantes numa única consulta:

```sql
SELECT r.*, p.nome AS criador_nome, p.foto_url AS criador_foto_url,
       (SELECT COUNT(*) FROM participacoes pa WHERE pa.role_id = r.id) AS total_participantes
FROM roles r LEFT JOIN perfis p ON p.id = r.criador_id
WHERE r.data >= :inicio AND (:ate IS NULL OR r.data <= :ate)
  AND (:categoria IS NULL OR r.categoria = :categoria)
ORDER BY r.data
```

- `DadosExemplo.kt`: os mesmos 3 usuários, 6 rolês e 4 participações da versão Expo, com datas
  relativas a hoje (amanhã, daqui a 2 dias...), então a demonstração nunca fica com rolês vencidos.

**Decisões:**
- **Datas em milissegundos (`Long`)** no banco: o SQLite não tem tipo de data, e número compara e
  ordena certo. Na API elas viajam como texto ISO-8601 (`"2026-12-03T21:00:00Z"`), o padrão em JSON.
- **Senha com hash SHA-256**: a senha nunca fica gravada como texto (a versão Expo guardava em texto
  puro). Num servidor real se usaria bcrypt/Argon2 com *salt*; SHA-256 basta para a demonstração.
- **Busca sem acento feita em Kotlin**: o SQL filtra data e categoria (aproveitando o índice), e a
  busca por texto (`"calculo"` acha `"Cálculo"`) é feita depois, porque o SQLite não ignora acentos.

### 5. Login e sessão (`sessao/Sessao.kt` + `ui/navegacao/Navegacao.kt`)

1. A tela de login chama `AuthServico.entrar(email, senha)` → `POST /api/auth/login`.
2. O servidor confere o hash da senha, cria um **token** aleatório (UUID) na tabela `sessoes` e o devolve.
3. `Sessao.salvar` grava o token nas `SharedPreferences` (continua logado ao reabrir o app) e atualiza
   um `StateFlow` com o usuário.
4. `Navegacao()` observa esse `StateFlow`:

```kotlin
val usuario by Sessao.usuario.collectAsState()
if (usuario == null) NavegacaoVisitante() else NavegacaoLogado()
```

**Por quê:** é o mesmo comportamento do `Stack.Protected` do Expo Router. Nenhuma tela precisa
"navegar para as abas" depois do login: mudou a sessão, o app troca de conjunto de telas sozinho, e
quem não está logado não consegue chegar às abas por nenhum caminho.

### 6. Feed, busca e filtros (`ui/telas/Feed.kt` + `ui/estado/CarregarRoles.kt`)

```kotlin
var categoria by rememberSaveable { mutableStateOf<Categoria?>(null) }
val estado = rememberRoles(FiltrosRoles(categoria = categoria))
```

`rememberRoles` é o equivalente do hook `useRoles`: um `LaunchedEffect(filtros)` chama o webservice
sempre que os filtros mudam. Se a pessoa digitar rápido na busca, o Compose **cancela** a chamada
anterior e só a última vai ao servidor. Ao voltar dos detalhes, a tela é recriada e recarrega, então o
número de vagas aparece atualizado (como o `useFocusEffect`).

O filtro "Quando" calcula sempre o **fim do dia** (23:59:59), para o filtro não mudar a cada segundo e
disparar recargas sem fim.

### 7. Criar rolê (`ui/telas/Criar.kt`)

Valida na hora (data no formato `DD/MM/AAAA HH:MM`, data futura, limite inteiro > 0), chama
`RolesServico.criarRole` → `POST /api/roles` e abre os detalhes do rolê criado.

**Validação em dois lugares, de propósito:** no app, para dar resposta imediata; no servidor, porque
é a que vale (impede, por exemplo, alguém criar rolê no passado chamando a API direto).

Os campos usam `rememberSaveable`, então o rascunho sobrevive a trocar de aba.

### 8. Detalhes e confirmar presença (`ui/telas/DetalhesRole.kt`)

Busca o rolê e os participantes **em paralelo** (duas requisições ao mesmo tempo, com `async`). O botão
muda conforme o estado: "Bora! Confirmar presença", "Cancelar presença", "Lotado", ou o texto
"Você organiza este rolê". Depois de confirmar/cancelar, recarrega para mostrar vagas atualizadas.

### 9. Perfil (`ui/telas/MeuPerfil.kt`)

Carrega perfil, rolês criados e rolês em que vai (3 requisições em paralelo). Tem também o cartão
**Webservice REST**, que mostra o endereço para abrir no navegador e o botão
**Restaurar dados de exemplo** (útil entre uma apresentação e outra).

---

## Mostrando o webservice na apresentação

1. Celular e PC na **mesma rede Wi-Fi**.
2. No app, aba **Perfil** → cartão "Webservice REST" mostra algo como `http://192.168.0.15:8080`.
3. Abra esse endereço no navegador do PC: aparece a página com os links dos endpoints.
4. Abra `/api/roles` e mostre o JSON. Confirme presença num rolê pelo app e recarregue
   `/api/roles/1/participantes`: o novo participante aparece.

Testando pelo terminal (com `curl`):

```bash
IP=192.168.0.15
curl http://$IP:8080/api/roles
TOKEN=$(curl -s -X POST http://$IP:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"demo@borauni.app","senha":"123456"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')
curl -X POST http://$IP:8080/api/roles/2/participacao -H "Authorization: Bearer $TOKEN" -i
```

No emulador do Android Studio, use `adb forward tcp:8080 tcp:8080` e acesse `http://localhost:8080`.

---

## Limitações conhecidas

- O webservice só responde enquanto o app está aberto (ou recém-minimizado): ele vive no processo do app.
- Os dados ficam só naquele celular. Para compartilhar entre aparelhos, o webservice teria que ir para
  um servidor; o app já está pronto para isso (troca de `URL_BASE`).
- A data do rolê é digitada (`DD/MM/AAAA HH:MM`), como na versão Expo.

## Próximos passos

- Seletor de data e hora nativo no formulário de criar rolê.
- Edição de perfil e interesses na interface (o endpoint `PATCH /api/perfis/{id}` já existe).
- Upload de foto de perfil.
- Publicar o webservice num servidor para os dados serem compartilhados entre aparelhos.
