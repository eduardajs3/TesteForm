package edu.front.psi.clin.utils

import edu.front.psi.clin.model.enums.DiaSemana
import kotlinx.datetime.LocalDate

fun abreviacaoDia(data: LocalDate): String {
    val diaEnum = when (data.dayOfWeek.ordinal) {
        0 -> DiaSemana.SEGUNDA
        1 -> DiaSemana.TERCA
        2 -> DiaSemana.QUARTA
        3 -> DiaSemana.QUINTA
        4 -> DiaSemana.SEXTA
        5 -> DiaSemana.SABADO
        else -> DiaSemana.DOMINGO
    }
    return diaEnum.rotulo.substringBefore("-").take(3)
}

fun String.dataIsoParte(): String = substringBefore('T')

fun String.horaCurtaIsoParte(): String = substringAfter('T', "").take(5)

fun String.toMinutos(): Int? {
    val partes = take(5).split(':')
    if (partes.size != 2) return null
    val hora = partes[0].toIntOrNull() ?: return null
    val minuto = partes[1].toIntOrNull() ?: return null
    if (hora !in 0..23 || minuto !in 0..59) return null
    return hora * 60 + minuto
}

fun formatarDataBrasileiraParaIso(data: String): String {
    val partes = data.split("/")
    return if (partes.size == 3) {
        "${partes[2]}-${partes[1]}-${partes[0]}"
    } else {
        data
    }
}

fun formatarDataIsoParaBrasileira(data: String): String {
    val partes = data.substringBefore('T').split("-")
    return if (partes.size == 3) {
        "${partes[2]}/${partes[1]}/${partes[0]}"
    } else {
        data
    }
}

fun formatarDataHoraIsoParaBrasileira(dataHora: String): String {
    val partes = dataHora.split('T', limit = 2)
    if (partes.size != 2 || !partes[0].matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
        return formatarDataIsoParaBrasileira(dataHora)
    }

    val hora = partes[1].take(5)
    if (!hora.matches(Regex("\\d{2}:\\d{2}"))) return dataHora

    return "${formatarDataIsoParaBrasileira(partes[0])} $hora"
}

fun formatarDataBrasileiraOuIsoParaDataHoraIso(
    data: String,
    mensagemErro: String = "Data inválida: use dd/MM/yyyy, yyyy-MM-dd ou uma data e hora ISO."
): String =
    when {
        data.matches(Regex("\\d{2}/\\d{2}/\\d{4}")) -> {
            val (dia, mes, ano) = data.split("/")
            "$ano-$mes-${dia}T00:00:00"
        }
        data.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) -> "${data}T00:00:00"
        data.matches(Regex("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}(:\\d{2}(\\.\\d{1,9})?)?")) -> data
        else -> throw IllegalArgumentException(mensagemErro)
    }