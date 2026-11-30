package edu.front.psi.clin.model.enums

import kotlinx.serialization.Serializable

@Serializable
enum class DiaSemana(
    val num: Int,
    val rotulo: String
) {
    DOMINGO(1, "Domingo"),
    SEGUNDA(2, "Segunda-feira"),
    TERCA(3, "Terça-feira"),
    QUARTA(4, "Quarta-feira"),
    QUINTA(5, "Quinta-feira"),
    SEXTA(6, "Sexta-feira"),
    SABADO(7, "Sábado");

    companion object {
        fun deValorApi(valor: String): DiaSemana {
            val limpo = valor.trim()
            return entries.firstOrNull {
                it.name.equals(limpo, ignoreCase = true) ||
                    it.rotulo.equals(limpo, ignoreCase = true)
            } ?: when (limpo.lowercase()) {
                "1", "dom", "domingo" -> DOMINGO
                "2", "seg", "segunda", "segunda-feira" -> SEGUNDA
                "3", "ter", "terca", "terça", "terca-feira", "terça-feira" -> TERCA
                "4", "qua", "quarta", "quarta-feira" -> QUARTA
                "5", "qui", "quinta", "quinta-feira" -> QUINTA
                "6", "sex", "sexta", "sexta-feira" -> SEXTA
                "7", "sab", "sáb", "sabado", "sábado" -> SABADO
                else -> SEGUNDA
            }
        }

        fun deNumero(numero: Int): DiaSemana =
            entries.firstOrNull { it.num == numero } ?: SEGUNDA
    }
}