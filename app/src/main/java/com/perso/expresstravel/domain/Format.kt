/*
 * ─────────────────────────────────────────────────────────────────────────────
 * Format.kt — MISE EN FORME FRANÇAISE des nombres (couche « domain »)
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   Transforme des nombres en texte « à la française » : 1 234,50 €, 15 000 km, 1 h 30.
 *
 * MÉTHODE
 *   S'appuie sur java.text.NumberFormat (bibliothèque Java, utilisable directement depuis Kotlin)
 *   avec la langue Locale.FRANCE : virgule décimale, espace des milliers, symbole € après.
 *
 * ATTENTION
 *   Le format français sépare les milliers par une ESPACE INSÉCABLE (invisible, différente
 *   d'une espace normale). Certains écrans (listing) la remplacent par une espace normale.
 * ─────────────────────────────────────────────────────────────────────────────
 */
package com.perso.expresstravel.domain

import java.text.NumberFormat
import java.util.Locale

/** Langue/pays utilisés pour tous les formats. `private` = visible dans ce fichier seulement. */
private val FR = Locale.FRANCE

/**
 * Montant en euros : fmtEuro(1234.5) → « 1 234,50 € » ; fmtEuro(0.45, 3) → « 0,450 € ».
 * `decimales: Int = 2` : paramètre avec valeur par défaut (facultatif à l'appel).
 * `.apply { … }` : configure l'objet (ici le format) puis le renvoie.
 */
fun fmtEuro(v: Double, decimales: Int = 2): String =
    NumberFormat.getCurrencyInstance(FR).apply {
        minimumFractionDigits = decimales
        maximumFractionDigits = decimales
    }.format(v)

/** Nombre simple : fmtNb(15000.0) → « 15 000 » ; fmtNb(12.5, 1) → « 12,5 » (décimales seulement si utiles). */
fun fmtNb(v: Double, decimales: Int = 0): String =
    NumberFormat.getNumberInstance(FR).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = decimales
    }.format(v)

/** Durée : fmtHeures(1.5) → « 1 h 30 » ; fmtHeures(3.0) → « 3 h ». */
fun fmtHeures(h: Double): String {
    val totalMin = Math.round(h * 60) // heures → minutes entières (Long)
    val hh = totalMin / 60            // division entière : nombre d'heures
    val mm = totalMin % 60            // reste (modulo) : minutes restantes
    // "%02d".format(mm) : nombre sur 2 chiffres (5 → « 05 ») ; 0L = zéro de type Long
    return if (mm == 0L) "${hh} h" else "${hh} h ${"%02d".format(mm)}"
}

/**
 * Lit un nombre tapé au clavier. Accepte "12,5", "12.5", " 1 200 " ; renvoie null si vide ou invalide.
 * Retire les espaces (normale, insécable, fine insécable), remplace la virgule par un point,
 * puis toDoubleOrNull() convertit sans planter (null si le texte n'est pas un nombre).
 * (Utilitaire conservé pour une éventuelle saisie clavier ; les tambours ne s'en servent pas.)
 */
fun parseNombre(s: String): Double? =
    s.replace(" ", "").replace(" ", "").replace(" ", "").replace(',', '.').toDoubleOrNull()

/** Affichage d'un Double dans un champ de saisie, sans ".0" inutile : 12.0 → « 12 », 12.5 → « 12,5 ».
 *  (Utilitaire de la première version, non utilisé par les tambours.) */
fun saisie(v: Double): String =
    if (v == Math.floor(v) && !v.isInfinite()) v.toLong().toString() else v.toString().replace('.', ',')
