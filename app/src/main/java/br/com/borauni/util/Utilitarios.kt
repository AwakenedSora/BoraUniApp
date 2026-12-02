package br.com.borauni.util

import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.MessageDigest
import java.text.Normalizer
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")
private val FORMATO_DIA = DateTimeFormatter.ofPattern("EEE, dd 'de' MMM", PT_BR)
private val FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm", PT_BR)

/** Ex.: "sáb., 25 de out. · 19:30" (no fuso do celular). */
fun formatarData(iso: String): String {
    val data = Instant.parse(iso).atZone(ZoneId.systemDefault())
    return "${FORMATO_DIA.format(data)} · ${FORMATO_HORA.format(data)}"
}

/** Lê "25/10/2026 19:30" e devolve o instante, ou null se o texto for inválido. */
fun lerDataHora(texto: String): Instant? {
    val partes = Regex("""^(\d{2})/(\d{2})/(\d{4})\s+(\d{2}):(\d{2})$""").find(texto.trim()) ?: return null
    val (dia, mes, ano, hora, minuto) = partes.destructured
    return try {
        LocalDateTime.of(ano.toInt(), mes.toInt(), dia.toInt(), hora.toInt(), minuto.toInt())
            .atZone(ZoneId.systemDefault())
            .toInstant()
    } catch (_: DateTimeException) {
        null // ex.: 31/02 ou 25:00
    }
}

/** "Ana Souza" -> "AS" */
fun iniciais(nome: String): String =
    nome.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }

/** Para buscar sem diferenciar maiúsculas nem acentos ("calculo" acha "Cálculo"). */
fun normalizar(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

/** Hash SHA-256 da senha, em hexadecimal. Assim a senha em si nunca fica gravada no banco. */
fun hashSenha(senha: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(senha.toByteArray())
        .joinToString("") { "%02x".format(it) }

/** IP do celular na rede Wi-Fi (ex.: 192.168.0.15), para acessar o webservice de outro aparelho. */
fun enderecoNaRede(): String? =
    runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }
            ?.hostAddress
    }.getOrNull()
