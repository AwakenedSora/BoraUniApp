package br.com.borauni.webservice

import android.util.Log
import br.com.borauni.banco.BancoLocal
import br.com.borauni.modelo.MensagemErro
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import io.ktor.server.routing.routing
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * O webservice REST do BoraUni, rodando dentro do próprio app (servidor HTTP Ktor, porta 8080).
 *
 * O app conversa com ele por HTTP em http://127.0.0.1:8080, como conversaria com um servidor
 * na internet. Como ele escuta em todas as interfaces (0.0.0.0), outro aparelho na mesma rede
 * Wi-Fi também consegue acessar, por ex. http://192.168.0.15:8080/api/roles no navegador.
 */
object ServidorBoraUni {
    const val PORTA = 8080
    private const val TAG = "ServidorBoraUni"

    /** Completa quando o servidor está aceitando conexões. O cliente espera por isso antes da 1ª chamada. */
    val pronto = CompletableDeferred<Unit>()

    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var servidor: EmbeddedServer<*, *>? = null

    fun iniciar(banco: BancoLocal) {
        if (servidor != null) return
        escopo.launch {
            try {
                val regras = RegrasBoraUni(banco)
                regras.popularSeVazio()
                servidor = embeddedServer(CIO, port = PORTA, host = "0.0.0.0") {
                    configurar(regras)
                }.start(wait = false)
                Log.i(TAG, "Webservice rodando na porta $PORTA")
                pronto.complete(Unit)
            } catch (e: Exception) {
                Log.e(TAG, "Não foi possível iniciar o webservice", e)
                pronto.completeExceptionally(e)
            }
        }
    }
}

/** Plugins do Ktor: JSON automático, tradução de erros para HTTP e as rotas. */
private fun Application.configurar(regras: RegrasBoraUni) {
    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = true // inclui campos nulos, ex.: "limite_participantes": null
            }
        )
    }

    install(StatusPages) {
        // Erros previstos pelas regras: 400, 401, 403, 404, 409 com mensagem para o usuário
        exception<ErroApi> { call, erro ->
            call.respond(erro.status, MensagemErro(erro.message))
        }
        // JSON malformado ou faltando campos
        exception<BadRequestException> { call, _ ->
            call.respond(HttpStatusCode.BadRequest, MensagemErro("Dados inválidos na requisição."))
        }
        exception<Throwable> { call, erro ->
            Log.e("ServidorBoraUni", "Erro inesperado", erro)
            call.respond(HttpStatusCode.InternalServerError, MensagemErro("Erro interno no webservice."))
        }
    }

    routing {
        rotasBoraUni(regras)
    }
}
