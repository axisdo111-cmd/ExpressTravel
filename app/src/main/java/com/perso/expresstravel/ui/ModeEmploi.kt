/*
 * ─────────────────────────────────────────────────────────────────────────────
 * ModeEmploi.kt — LE MODE D'EMPLOI INTÉGRÉ (couche « ui »)
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   Explique CE QUE le calculateur permet de calculer et COMMENT : pour chaque tableau
 *   (module), ce qu'il calcule, la formule utilisée et un exemple chiffré.
 *   Imprimé sur papier listing comme le résultat d'une estimation.
 *   Ouvert par le bouton MODE EMPLOI sous le listing de l'onglet Estimation.
 *
 * MÉTHODE
 *   ModeEmploi() : fenêtre plein écran (Dialog) sur fond de châssis, avec un bouton FERMER
 *   en haut et en bas ; le geste « retour » d'Android la ferme aussi (onDismissRequest).
 *   Une fenêtre (plutôt qu'un remplacement de l'écran) conserve la position de défilement
 *   de l'estimation : on retrouve la saisie exactement où on l'avait laissée.
 *   ListingModeEmploi() : le texte, écrit avec l'Imprimante (vintage/Listing.kt) :
 *   titre() pour un tableau, point() pour une rubrique, paragraphe() pour du texte libre.
 *   Les exemples chiffrés sont ceux de PROCEDURE_TEST.md, vérifiés par les tests automatiques.
 *
 * DÉBOGAGE
 *   Le texte ne correspond plus au calcul ? Le mettre à jour en même temps que
 *   domain/Calculateur.kt ou domain/Bareme.kt.
 * ─────────────────────────────────────────────────────────────────────────────
 */
package com.perso.expresstravel.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.perso.expresstravel.domain.BaremeUrssaf
import com.perso.expresstravel.domain.fmtEuro
import com.perso.expresstravel.ui.vintage.BoutonAcier
import com.perso.expresstravel.ui.vintage.Imprimante
import com.perso.expresstravel.ui.vintage.PapierListing
import com.perso.expresstravel.ui.vintage.PlaqueLaiton
import com.perso.expresstravel.ui.vintage.chassis

/**
 * Fenêtre plein écran du mode d'emploi.
 * usePlatformDefaultWidth = false : la fenêtre n'est pas limitée à la largeur d'une boîte de dialogue.
 */
@Composable
fun ModeEmploi(onFermer: () -> Unit) {
    Dialog(onDismissRequest = onFermer, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .fillMaxSize()
                .chassis()
                .safeDrawingPadding() // hors des barres système et de l'encoche
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // En-tête fixe : plaque de titre + FERMER, toujours visibles pendant la lecture
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlaqueLaiton("Mode d'emploi")
                Spacer(Modifier.weight(1f))
                BoutonAcier("Fermer", onFermer)
            }
            // weight(1f) : la partie qui défile prend toute la hauteur restante
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ListingModeEmploi()
                BoutonAcier("Fermer", onFermer, Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

/** Titre de tableau : ligne blanche, nom en gras, trait. */
@Composable
private fun Imprimante.titre(texte: String) {
    vide()
    ligne(texte, gras = true, pointilles = false)
    trait()
}

/** Une rubrique : son nom en gras, puis le texte en retrait. */
@Composable
private fun Imprimante.point(nom: String, texte: String) {
    paragraphe("> $nom", gras = true)
    paragraphe(texte, retrait = 16.dp)
}

/** Le texte du mode d'emploi, sur papier listing. */
@Composable
fun ListingModeEmploi() {
    PapierListing {
        centre("*** EXPRESS TRAVEL ***", gras = true)
        centre("CE QUE CALCULE L'APPAREIL")
        trait(double = true)
        paragraphe(
            "Express Travel chiffre au plus juste les frais de déplacement à facturer sur un " +
                "devis : ce que coûte le trajet (véhicule, temps de route, péages) et le séjour " +
                "sur place (repas, nuits, parking). Chaque tableau de l'écran fournit une partie " +
                "du calcul ; le listing additionne le tout et le compteur TOTAL affiche le résultat."
        )

        // ── Organisation ──
        titre("OÙ SE RÈGLE QUOI")
        point(
            "ONGLET RÉGLAGES",
            "Ce qui est propre à votre entreprise et change rarement : le véhicule, vos taux " +
                "horaires, les valeurs proposées par défaut et vos conditions de devis. " +
                "Réglé une fois, valable pour toutes les estimations.",
        )
        point(
            "ONGLET ESTIMATION",
            "Ce qui est propre à CE déplacement : option de calcul, trajet, surcoût remorque, " +
                "équipe, séjour, frais sur place et TVA. Le véhicule y est seulement rappelé " +
                "en résumé.",
        )
        paragraphe(
            "Les exemples ci-dessous utilisent une voiture 5 CV thermique à 15 000 km/an, " +
                "vous à 35 €/h, un salarié à 30 €/h, sans imprévus ni frais de gestion."
        )

        // ── Option de calcul ──
        titre("OPTION DE CALCUL")
        paragraphe("Choisit la forme du prix à porter sur le devis.")
        point(
            "A · FORFAIT ALLER/RETOUR",
            "Un prix global pour un déplacement complet : un aller + un retour, plus le séjour " +
                "sur place. C'est la somme de toutes les lignes du listing.",
        )
        point(
            "B · FORFAIT KILOMÉTRIQUE",
            "Un tarif HT par kilomètre, à appliquer sur le devis à la distance réelle. " +
                "Tarif au km = (coût véhicule, surcoût compris, + temps de route si TEMPS / KM est sur OUI) " +
                "× imprévus × frais de gestion ÷ km parcourus. Péages et frais sur place ne sont " +
                "pas dans ce tarif : ils restent dans le total, à facturer à part.",
        )
        point(
            "C · LISSAGE CHANTIER LONG",
            "Le coût de TOUS les déplacements d'un chantier de plusieurs jours, puis ce coût " +
                "réparti par jour de chantier (total HT ÷ durée), pour l'intégrer au prix de " +
                "la journée.",
        )

        // ── Véhicule ──
        titre("VÉHICULE (réglé dans RÉGLAGES)")
        paragraphe(
            "Calcule le coût de revient du véhicule par kilomètre. Il se règle dans l'onglet " +
                "Réglages ; l'onglet Estimation en affiche le résumé (type, puissance, énergie, " +
                "coût au km)."
        )
        point(
            "BARÈME FISCAL",
            "Le barème kilométrique officiel des impôts donne un montant annuel selon le type " +
                "(voiture, moto, cyclo), la puissance fiscale et le kilométrage annuel. " +
                "Coût au km = montant annuel ÷ kilométrage annuel. Il couvre l'usure, " +
                "l'entretien, l'assurance et le carburant. Électrique : +20 %.",
        )
        point(
            "EXEMPLE",
            "Voiture 5 CV, 15 000 km/an : (15 000 × 0,357 + 1 395) ÷ 15 000 = 0,450 €/km.",
        )
        point(
            "PROPRE COÛT",
            "Sur OUI, votre coût réel au km remplace le barème (si vous le connaissez par votre " +
                "comptabilité, ou si le barème a changé).",
        )

        // ── Trajet ──
        titre("TRAJET")
        paragraphe("Calcule les kilomètres parcourus, le coût du véhicule et les péages.")
        point(
            "KILOMÈTRES",
            "Km parcourus = distance aller × 2 (aller + retour) × nombre d'allers/retours " +
                "(1 en options A et B, calculé en option C).",
        )
        point(
            "SURCOÛT CHARGE / REMORQUE",
            "Propre à ce déplacement : majore le coût au km du véhicule s'il roule chargé ou " +
                "tracte une remorque. Coût au km retenu = coût du véhicule × (1 + surcoût). " +
                "Exemple : 0,450 + 10 % = 0,495 €/km. Revient à 0 % à chaque remise à zéro.",
        )
        point("COÛT VÉHICULE", "Km parcourus × coût au km retenu.")
        point("PÉAGES", "Péage aller × 2 × nombre d'allers/retours.")
        point(
            "TEMPS DE ROUTE",
            "Temps aller × 2 × nombre d'allers/retours : sert au tableau ÉQUIPE.",
        )
        point(
            "EXEMPLE",
            "100 km aller, péage 10 €, 1 h 30 : 200 km × 0,450 = 90 € ; péages 2 × 10 = 20 € ; " +
                "3 h de route.",
        )

        // ── Équipe ──
        titre("ÉQUIPE")
        paragraphe("Calcule le prix du temps passé sur la route, pour vous et vos salariés.")
        point(
            "TEMPS DE ROUTE",
            "Vous : heures de route × votre taux horaire × (1 + majoration). Salariés : heures " +
                "de route × taux salarié × nombre de salariés × (1 + majoration).",
        )
        point(
            "MAJORATION",
            "Augmente le prix des heures de route : heures supplémentaires, nuit, week-end.",
        )
        point(
            "TEMPS / KM (option B)",
            "OUI : le temps de route entre dans le tarif au km. NON : le tarif au km ne couvre " +
                "que le véhicule, et le temps n'est pas compté.",
        )
        point(
            "EXEMPLE",
            "3 h de route, 1 salarié : vous 3 × 35 = 105 € ; salarié 3 × 30 = 90 €. " +
                "Option B, 100 km, 1 h, TEMPS / KM sur OUI : (90 + 70) ÷ 200 km = 0,800 €/km ; " +
                "sur NON : 0,450 €/km.",
        )

        // ── Séjour / chantier ──
        titre("SÉJOUR SUR PLACE (A et B)")
        paragraphe(
            "Donne la durée sur place : le nombre de JOURS (pour les repas et le parking) et " +
                "de NUITS (pour l'hébergement)."
        )

        titre("CHANTIER (C)")
        paragraphe(
            "Calcule, d'après la durée du chantier et la fréquence des retours, le nombre " +
                "d'allers/retours et de nuits à prévoir."
        )
        point("RETOUR CHAQUE SOIR", "Un aller/retour par jour, aucune nuit.")
        point(
            "RETOUR CHAQUE WEEK-END",
            "Un aller/retour par semaine de 5 jours (arrondi au-dessus) ; nuits = jours − " +
                "allers/retours.",
        )
        point("UN SEUL ALLER/RETOUR", "Un aller/retour ; nuits = jours − 1.")
        point(
            "EXEMPLE",
            "50 km aller, 12 jours, retour chaque week-end, nuit à 80 € : 3 allers/retours et " +
                "9 nuits. Véhicule 300 km × 0,450 = 135 € ; hébergement 9 × 80 = 720 € ; " +
                "total 855 € HT, soit 71,25 € HT par jour de chantier.",
        )

        // ── Frais sur place ──
        titre("FRAIS SUR PLACE")
        paragraphe("Calcule les frais de séjour, pour vous + chaque salarié.")
        point("REPAS", "Repas par jour × prix d'un repas × jours × personnes.")
        point("HÉBERGEMENT", "Nuits × prix d'une nuit × personnes.")
        point("STATIONNEMENT", "Parking par jour × jours.")
        point(
            "FORFAITS URSSAF",
            "Prix proposés par défaut (grand déplacement) : repas ${fmtEuro(BaremeUrssaf.REPAS)}, " +
                "nuit + petit-déjeuner ${fmtEuro(BaremeUrssaf.NUIT_PROVINCE)} en province, " +
                "${fmtEuro(BaremeUrssaf.NUIT_PARIS)} à Paris et dans le 92, 93, 94. " +
                "Remplacez-les par vos prix réels si vous les connaissez.",
        )
        point(
            "EXEMPLE",
            "2 personnes, 2 jours, 1 nuit, 2 repas/jour à 15 €, nuit à 80 €, parking 5 €/jour : " +
                "repas 2 × 15 × 2 × 2 = 120 € ; hébergement 1 × 80 × 2 = 160 € ; parking 10 €.",
        )

        // ── Devis (réglages) ──
        titre("RÉGLAGES : TEMPS DE ROUTE")
        paragraphe(
            "Vos taux horaires (vous, un salarié) : le prix d'une heure de route facturée au " +
                "client. Utilisés par le tableau ÉQUIPE."
        )

        titre("RÉGLAGES : VALEURS PAR DÉFAUT")
        paragraphe(
            "Prix d'un repas, prix d'une nuit et TVA proposés à chaque NOUVELLE estimation. " +
                "Dans l'estimation, vous pouvez les ajuster pour le déplacement en cours sans " +
                "changer ces valeurs. Exemple : en franchise de TVA, réglez 0 % une fois pour " +
                "toutes."
        )

        titre("RÉGLAGES : DEVIS")
        paragraphe(
            "Ajoute votre marge de sécurité et votre rémunération de gestion, puis arrondit. " +
                "S'applique à toutes les estimations."
        )
        point("IMPRÉVUS", "Sous-total × taux d'imprévus : couvre les aléas (détour, bouchons…).")
        point(
            "FRAIS DE GESTION",
            "(Sous-total + imprévus) × taux de gestion : le temps de préparation et " +
                "d'administration du déplacement.",
        )
        point(
            "ARRONDI HT",
            "Le total HT est arrondi AU-DESSUS au pas choisi (1 €, 5 € ou 10 €) : vous ne " +
                "perdez jamais de centimes.",
        )
        point(
            "EXEMPLE",
            "Véhicule 45 €, imprévus 10 % = 4,50 €, gestion 10 % = 4,95 €, soit 54,45 € ; " +
                "arrondi 5 € → 55,00 € HT.",
        )

        // ── TVA ──
        titre("TVA")
        paragraphe("Calcule la TVA et le total TTC : TVA = total HT × taux ; TTC = HT + TVA.")
        point(
            "TAUX",
            "0 % en franchise (auto-entrepreneur, art. 293 B du CGI : seul le HT est affiché, " +
                "avec la mention légale), 5,5 % rénovation énergétique, 8,5 % DOM, 10 % " +
                "rénovation, 20 % neuf et autres prestations, ou un taux libre de 0 à 20 %.",
        )

        // ── Résultat ──
        titre("RÉSULTAT")
        paragraphe(
            "Total HT = véhicule + temps de route + salariés + péages + stationnement + repas " +
                "+ hébergement + imprévus + frais de gestion + arrondi."
        )
        point(
            "EXEMPLE COMPLET (option A)",
            "100 km aller, péage 10 €, 1 h 30, 1 salarié, 2 jours, 1 nuit, 2 repas/jour à " +
                "15 €, nuit 80 €, parking 5 €/jour, TVA 20 % : 90 + 105 + 90 + 20 + 10 + 120 " +
                "+ 160 = 595,00 € HT ; TVA 119,00 € ; 714,00 € TTC.",
        )
        point(
            "INDICATEURS",
            "Sous les totaux, le listing rappelle les km parcourus, le temps de route, le coût " +
                "au km du véhicule et, selon l'option, le TARIF KM HT (B) ou le prix PAR JOUR " +
                "DE CHANTIER (C).",
        )

        vide()
        trait(double = true)
        centre("--- FIN DU MODE D'EMPLOI ---")
    }
}
