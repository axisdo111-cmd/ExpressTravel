/*
 * ─────────────────────────────────────────────────────────────────────────────
 * Resume.kt — LE TEXTE PARTAGÉ (couche « domain »)
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   Fabrique le texte envoyé par le bouton PARTAGER (mail, SMS, WhatsApp…).
 *
 * MÉTHODE
 *   buildString { appendLine(…) } construit un texte ligne par ligne.
 *   Fonction « de premier niveau » : elle n'appartient à aucune classe, on l'appelle
 *   directement : texteResume(deplacement, resultat).
 *
 * DÉBOGAGE
 *   Le texte partagé est différent du listing à l'écran ? Le listing est dessiné
 *   ailleurs (ui/EcranEstimation.kt → ListingEstimation) : modifier les deux.
 * ─────────────────────────────────────────────────────────────────────────────
 */
package com.perso.expresstravel.domain

/** Texte récapitulatif à partager (mail, SMS, WhatsApp…) ou à coller dans un devis. */
fun texteResume(d: Deplacement, r: Resultat): String = buildString {
    appendLine("Express Travel – Estimation des frais de déplacement")
    // isNotBlank() : vrai si le texte contient autre chose que des espaces
    if (d.libelle.isNotBlank()) appendLine(d.libelle)
    appendLine("Option ${d.mode.court} – ${d.mode.libelle}")
    appendLine("Distance aller : ${fmtNb(d.distanceAllerKm, 1)} km – ${r.nbAllersRetours} aller(s)/retour(s)")
    if (d.mode == ModeCalcul.CHANTIER) appendLine("Chantier : ${d.jours} jour(s) – ${d.frequence.libelle.lowercase()}")
    appendLine() // ligne vide
    // forEach { } : pour chaque ligne du détail ; `it` désigne l'élément courant
    r.lignes.forEach { appendLine("• ${it.libelle} (${it.detail}) : ${fmtEuro(it.montant)}") }
    if (r.imprevus > 0) appendLine("• Imprévus : ${fmtEuro(r.imprevus)}")
    if (r.marge > 0) appendLine("• Frais de gestion : ${fmtEuro(r.marge)}")
    appendLine()
    // `?.let { }` : exécute le bloc SEULEMENT si la valeur n'est pas null (prix au km = option B uniquement)
    r.prixKmHt?.let { appendLine("Tarif kilométrique : ${fmtEuro(it, 3)} HT / km") }
    r.parJourHt?.let { appendLine("Soit ${fmtEuro(it)} HT par jour de chantier") }
    appendLine("Total HT : ${fmtEuro(r.totalHt)}")
    if (d.tvaPct > 0) {
        appendLine("TVA ${fmtNb(d.tvaPct, 1)} % : ${fmtEuro(r.tva)}")
        appendLine("Total TTC : ${fmtEuro(r.totalTtc)}")
    } else {
        // mention obligatoire pour un auto-entrepreneur en franchise de TVA
        appendLine("TVA non applicable, art. 293 B du CGI")
    }
}
