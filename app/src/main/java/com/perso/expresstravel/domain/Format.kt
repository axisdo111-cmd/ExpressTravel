package com.perso.expresstravel.domain

import java.text.NumberFormat
import java.util.Locale

private val FR = Locale.FRANCE

fun fmtEuro(v: Double, decimales: Int = 2): String =
    NumberFormat.getCurrencyInstance(FR).apply {
        minimumFractionDigits = decimales
        maximumFractionDigits = decimales
    }.format(v)

fun fmtNb(v: Double, decimales: Int = 0): String =
    NumberFormat.getNumberInstance(FR).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = decimales
    }.format(v)

fun fmtHeures(h: Double): String {
    val totalMin = Math.round(h * 60)
    val hh = totalMin / 60
    val mm = totalMin % 60
    return if (mm == 0L) "${hh} h" else "${hh} h ${"%02d".format(mm)}"
}

/** Accepte "12,5", "12.5", " 1 200 " ; renvoie null si vide ou invalide. */
fun parseNombre(s: String): Double? =
    s.replace(" ", "").replace(" ", "").replace(" ", "").replace(',', '.').toDoubleOrNull()

/** Affichage d'un Double dans un champ de saisie, sans ".0" inutile. */
fun saisie(v: Double): String =
    if (v == Math.floor(v) && !v.isInfinite()) v.toLong().toString() else v.toString().replace('.', ',')
