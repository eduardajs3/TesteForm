package edu.front.psi.clin.utils

import kotlinx.datetime.LocalDate

fun horaEmMinutos(valor: String): Int? {
    val partes = valor.take(5).split(":")
    if (partes.size != 2) return null
    val hora = partes[0].toIntOrNull() ?: return null
    val minuto = partes[1].toIntOrNull() ?: return null
    if (hora !in 0..23 || minuto !in 0..59) return null
    return hora * 60 + minuto
}

fun duracaoEmMinutos(valor: String): Int? {
    val partes = valor.split(":")
    if (partes.size != 2) return valor.toIntOrNull()
    val hora = partes[0].toIntOrNull() ?: return null
    val minuto = partes[1].take(2).toIntOrNull() ?: return null
    if (hora < 0 || minuto !in 0..59) return null
    return hora * 60 + minuto
}

fun formatarHora(minutos: Int): String =
    "${(minutos / 60).toString().padStart(2, '0')}:${(minutos % 60).toString().padStart(2, '0')}"

fun String.toLocalDateOrNull(): LocalDate? {
    val partes = if (contains('/')) split('/') else split('-')
    if (partes.size != 3) return null
    return runCatching {
        if (contains('/')) {
            LocalDate(partes[2].toInt(), partes[1].toInt(), partes[0].toInt())
        } else {
            LocalDate(partes[0].toInt(), partes[1].toInt(), partes[2].toInt())
        }
    }.getOrNull()
}