package br.ufu.facom.pondera.ui

import br.ufu.facom.pondera.core.model.Criterion
import br.ufu.facom.pondera.core.model.CriterionType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PT_BR = Locale.forLanguageTag("pt-BR")

/** Formatação para apresentação (pt-BR). Os valores armazenados nunca são arredondados. */
fun Double.fmt(decimals: Int = 4): String = String.format(PT_BR, "%.${decimals}f", this)

fun Double.percent(decimals: Int = 1): String = String.format(PT_BR, "%.${decimals}f%%", this * 100)

fun formatDate(millis: Long): String = SimpleDateFormat("dd/MM/yyyy HH:mm", PT_BR).format(Date(millis))

/** Valor com agrupamento de milhar e até 2 casas, para tabelas. */
fun Double.fmtValue(): String =
    if (this == kotlin.math.floor(this) && kotlin.math.abs(this) < 1e12) String.format(PT_BR, "%,.0f", this)
    else String.format(PT_BR, "%,.2f", this)

fun CriterionType.label(): String = if (this == CriterionType.BENEFIT) "Benefício (maior é melhor)" else "Custo (menor é melhor)"

fun CriterionType.shortLabel(): String = if (this == CriterionType.BENEFIT) "benefício" else "custo"

fun Criterion.display(): String = "$name ($unit)"

/** Texto de apoio da escala de Saaty para o valor 1–9. */
fun saatyMeaning(value: Int): String = when (value) {
    1 -> "igual importância"
    2 -> "entre igual e moderada"
    3 -> "importância moderada"
    4 -> "entre moderada e forte"
    5 -> "importância forte"
    6 -> "entre forte e muito forte"
    7 -> "importância muito forte"
    8 -> "entre muito forte e extrema"
    else -> "importância extrema"
}

/** Descrição da posição do controle: 0 = iguais; negativo favorece [first]; positivo favorece [second]. */
fun judgmentSentence(first: String, second: String, position: Int): String {
    if (position == 0) return "$first e $second têm igual importância (1)"
    val value = kotlin.math.abs(position) + 1
    val (winner, loser) = if (position < 0) first to second else second to first
    return "$winner tem ${saatyMeaning(value)} sobre $loser ($value)"
}
