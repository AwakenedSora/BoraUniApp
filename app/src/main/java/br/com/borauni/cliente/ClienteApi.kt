package br.com.borauni.cliente

import br.com.borauni.modelo.MensagemErro
import br.com.borauni.sessao.Sessao
import br.com.borauni.webservice.ServidorBoraUni
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Erro com uma mensagem pronta para mostrar ao usuário. */
class ErroDoApp(mensagem: String) : Exception(mensagem)

/** Configura o Retrofit apontando para o webservice local. */
object ClienteApi {
    /** Para usar um servidor externo no futuro, bastaria trocar este endereço. */
    const val URL_BASE = "http://127.0.0.1:${ServidorBoraUni.PORTA}/"

    private val json = Json { ignoreUnknownKeys = true }

    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        // Interceptador: roda antes de toda requisição
        .addInterceptor { chain ->
            // 1. Espera o webservice terminar de subir (só faz diferença logo que o app abre)
            try {
                runBlocking { ServidorBoraUni.pronto.await() }
            } catch (e: Exception) {
                throw IOException("O webservice não iniciou", e)
            }
            // 2. Envia o token de login, se houver
            val requisicao = chain.request().newBuilder().apply {
                Sessao.token?.let { header("Authorization", "Bearer $it") }
            }.build()
            chain.proceed(requisicao)
        }
        .build()

    val api: ApiBoraUni = Retrofit.Builder()
        .baseUrl(URL_BASE)
        .client(http)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create()

    /**
     * Executa uma chamada ao webservice e transforma qualquer falha em [ErroDoApp] com
     * a mensagem enviada pelo servidor (ex.: "Este rolê está lotado.").
     */
    suspend fun <T> chamar(bloco: suspend ApiBoraUni.() -> T): T =
        try {
            api.bloco()
        } catch (e: CancellationException) {
            throw e // a tela foi fechada; não é erro
        } catch (e: HttpException) {
            val corpo = e.response()?.errorBody()?.string()
            val mensagem = corpo
                ?.let { runCatching { json.decodeFromString<MensagemErro>(it).erro }.getOrNull() }
                ?: "Erro ${e.code()} no webservice."
            // Token inválido (ex.: depois de restaurar os dados): volta para a tela inicial
            if (e.code() == 401 && Sessao.token != null) Sessao.encerrar()
            throw ErroDoApp(mensagem)
        } catch (e: IOException) {
            throw ErroDoApp("Não foi possível conectar ao webservice.")
        } catch (e: Exception) {
            throw ErroDoApp(e.message ?: "Erro inesperado.")
        }
}
