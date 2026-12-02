package br.com.borauni.webservice

import br.com.borauni.modelo.AtualizacaoPerfil
import br.com.borauni.modelo.Categoria
import br.com.borauni.modelo.DadosCadastro
import br.com.borauni.modelo.DadosLogin
import br.com.borauni.modelo.FiltrosRoles
import br.com.borauni.modelo.IdCriado
import br.com.borauni.modelo.NovoRole
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.time.Instant

/*
 * Endpoints REST do webservice. Cada linha liga "método HTTP + caminho" a uma regra de negócio.
 * Leituras (GET) são públicas, para dar para abrir no navegador durante a demonstração;
 * tudo que altera dados exige o token de login no cabeçalho "Authorization: Bearer <token>".
 */
fun Route.rotasBoraUni(regras: RegrasBoraUni) {

    get("/") { call.respondText(PAGINA_INICIAL, ContentType.Text.Html) }

    route("/api") {

        route("/auth") {
            post("/cadastro") {
                call.respond(HttpStatusCode.Created, regras.cadastrar(call.receive<DadosCadastro>()))
            }
            post("/login") {
                call.respond(regras.entrar(call.receive<DadosLogin>()))
            }
            post("/logout") {
                regras.sair(call.token())
                call.respond(HttpStatusCode.NoContent)
            }
            get("/sessao") {
                call.respond(regras.usuarioDoToken(call.token()))
            }
        }

        route("/roles") {
            // GET /api/roles?busca=futebol&categoria=esporte&cidade=goiania&ate=2026-12-31T23:59:59Z
            get {
                val p = call.request.queryParameters
                val filtros = FiltrosRoles(
                    busca = p["busca"].orEmpty(),
                    categoria = Categoria.deValor(p["categoria"]),
                    cidade = p["cidade"].orEmpty(),
                    ate = p["ate"]?.let { lerInstante(it) },
                )
                call.respond(regras.listarRoles(filtros))
            }
            post {
                val usuario = regras.usuarioDoToken(call.token())
                val id = regras.criarRole(usuario.id, call.receive<NovoRole>())
                call.respond(HttpStatusCode.Created, IdCriado(id))
            }
            get("/{id}") {
                call.respond(regras.buscarRole(call.idDoRole()))
            }
            get("/{id}/participantes") {
                call.respond(regras.listarParticipantes(call.idDoRole()))
            }
            post("/{id}/participacao") {
                val usuario = regras.usuarioDoToken(call.token())
                regras.participar(usuario.id, call.idDoRole())
                call.respond(HttpStatusCode.Created)
            }
            delete("/{id}/participacao") {
                val usuario = regras.usuarioDoToken(call.token())
                regras.cancelarParticipacao(usuario.id, call.idDoRole())
                call.respond(HttpStatusCode.NoContent)
            }
        }

        route("/perfis/{id}") {
            get {
                call.respond(regras.buscarPerfil(call.parameters["id"]!!))
            }
            patch {
                val usuario = regras.usuarioDoToken(call.token())
                val perfil = regras.atualizarPerfil(usuario.id, call.parameters["id"]!!, call.receive<AtualizacaoPerfil>())
                call.respond(perfil)
            }
            get("/roles-criados") {
                call.respond(regras.listarRolesCriados(call.parameters["id"]!!))
            }
            get("/roles-participando") {
                call.respond(regras.listarRolesParticipando(call.parameters["id"]!!))
            }
        }

        // Volta o banco para os dados de exemplo (útil entre uma demonstração e outra)
        post("/admin/restaurar") {
            regras.restaurarDadosExemplo()
            call.respond(HttpStatusCode.NoContent)
        }
    }
}

/** Token enviado no cabeçalho "Authorization: Bearer <token>". */
private fun ApplicationCall.token(): String? =
    request.headers[HttpHeaders.Authorization]?.removePrefix("Bearer ")?.trim()?.ifEmpty { null }

private fun ApplicationCall.idDoRole(): Long =
    parameters["id"]?.toLongOrNull() ?: throw ErroApi(HttpStatusCode.BadRequest, "Id de rolê inválido.")

private fun lerInstante(texto: String): Instant =
    runCatching { Instant.parse(texto) }.getOrElse {
        throw ErroApi(HttpStatusCode.BadRequest, "Data inválida: $texto")
    }

/** Página mostrada ao abrir o endereço do webservice no navegador. */
private val PAGINA_INICIAL = """
    <!doctype html>
    <html lang="pt-BR"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width">
    <title>Bora Uni · Webservice</title>
    <style>body{font-family:sans-serif;max-width:720px;margin:24px auto;padding:0 16px;line-height:1.5}
    code{background:#f0f0f3;padding:2px 6px;border-radius:6px}h1{color:#6D28D9}</style></head>
    <body>
    <h1>Bora Uni · Webservice REST</h1>
    <p>Este servidor roda dentro do app, no próprio celular. Respostas em JSON.</p>
    <h2>Abra no navegador</h2>
    <ul>
      <li><a href="/api/roles">/api/roles</a> — próximos rolês</li>
      <li><a href="/api/roles?categoria=esporte">/api/roles?categoria=esporte</a> — filtrar por categoria</li>
      <li><a href="/api/roles/1">/api/roles/1</a> — um rolê</li>
      <li><a href="/api/roles/1/participantes">/api/roles/1/participantes</a> — quem vai</li>
      <li><a href="/api/perfis/ana">/api/perfis/ana</a> — um perfil</li>
      <li><a href="/api/perfis/ana/roles-participando">/api/perfis/ana/roles-participando</a></li>
    </ul>
    <h2>Exigem login (cabeçalho <code>Authorization: Bearer &lt;token&gt;</code>)</h2>
    <ul>
      <li><code>POST /api/auth/cadastro</code>, <code>POST /api/auth/login</code> (devolvem o token)</li>
      <li><code>POST /api/roles</code> — criar rolê</li>
      <li><code>POST</code> / <code>DELETE /api/roles/{id}/participacao</code> — confirmar / cancelar presença</li>
      <li><code>PATCH /api/perfis/{id}</code> — editar o próprio perfil</li>
    </ul>
    </body></html>
""".trimIndent()
