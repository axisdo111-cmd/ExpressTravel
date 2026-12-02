/*
 * ─────────────────────────────────────────────────────────────────────────────
 * PanneauVehicule.kt — LE PANNEAU « VÉHICULE » (couche « ui »)
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   Sous-plaque encastrée de saisie du véhicule, dans l'onglet Réglages : type, puissance
 *   fiscale, énergie, kilométrage annuel, bouton OUI/NON « propre coût » et, sur OUI,
 *   le tambour MON COÛT. L'onglet Estimation n'en affiche qu'un résumé (ResumeVehicule).
 *   Le surcoût charge / remorque dépend du déplacement : il est dans le tableau TRAJET.
 *
 * MÉTHODE
 *   Composant « sans état » : il reçoit le véhicule `v` et une fonction `onMaj`.
 *   Chaque tambour appelle onMaj(v.copy(…)) avec un véhicule modifié ; c'est l'appelant
 *   qui l'enregistre dans les réglages.
 *
 * DÉBOGAGE
 *   Coût au km inattendu ? La ligne gravée du bas affiche le coût retenu et son origine
 *   (barème ou coût personnel) ; le calcul est dans domain/Models.kt (Vehicule.coutKmEffectif).
 * ─────────────────────────────────────────────────────────────────────────────
 */
package com.perso.expresstravel.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.perso.expresstravel.domain.BaremeKilometrique
import com.perso.expresstravel.domain.Energie
import com.perso.expresstravel.domain.TypeVehicule
import com.perso.expresstravel.domain.Vehicule
import com.perso.expresstravel.domain.fmtEuro
import com.perso.expresstravel.domain.fmtNb
import com.perso.expresstravel.ui.vintage.Emplacement
import com.perso.expresstravel.ui.vintage.Gravure
import com.perso.expresstravel.ui.vintage.BoutonOuiNon
import com.perso.expresstravel.ui.vintage.ZoneBouton
import com.perso.expresstravel.ui.vintage.Rangee
import com.perso.expresstravel.ui.vintage.RouleauListe
import com.perso.expresstravel.ui.vintage.RouleauNombre
import com.perso.expresstravel.ui.vintage.Vintage
import com.perso.expresstravel.ui.vintage.Voyant
import com.perso.expresstravel.ui.vintage.encastre
import kotlin.math.abs

/** Largeur commune des tambours CARBURANT / ÉNERGIE et KILOMÉTRAGE ANNUEL. */
private val LARGEUR_ENERGIE = 240.dp
// 6 roues + 5 espaces de 2 dp = 240 dp
private val LARGEUR_ROUE_KM = (240.dp - 10.dp) / 6

/**
 * Sous-plaque d'un véhicule : type, puissance, carburant/énergie, kilométrage annuel
 * et coût personnel. Chaque véhicule a son propre coût au km.
 * Le barème fiscal ne distingue que thermique (essence, diesel, GPL, hybride) et électrique.
 *
 * @param numero numéro affiché si `titre` est vrai (vestige de la version multi-véhicules)
 * @param v      véhicule à afficher
 * @param onMaj  appelée avec le véhicule modifié à chaque changement
 */
@Composable
fun PanneauVehicule(numero: Int, v: Vehicule, onMaj: (Vehicule) -> Unit, titre: Boolean = false) {
    Column(
        Modifier
            .fillMaxWidth()
            .encastre(5.dp, Color.Black.copy(alpha = 0.10f)) // creux légèrement assombri
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (titre) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Voyant(true)
                Text("VÉHICULE $numero", style = Vintage.grave.copy(fontSize = 13.sp, letterSpacing = 2.5.sp))
            }
        }
        // TYPE et PUISSANCE FISCALE sur la même ligne : la puissance prend toute la place restante,
        // bords et police réduits pour afficher « 3 CV ET MOINS » même sur un écran de 360 dp.
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Emplacement("Type") {
                RouleauListe(TypeVehicule.entries, v.type, { t ->
                    // en changeant de type, on garde la puissance la plus proche disponible pour ce type
                    onMaj(v.copy(type = t, cv = t.choixCv.minBy { abs(it - v.cv) }))
                }, { it.libelle.uppercase() }, largeur = 100.dp)
            }
            val choixCv = v.type.choixCv
            // Modifier.weight(1f) : prend toute la largeur restante de la ligne ; remplir = le tambour s'étire
            Emplacement("Puissance fiscale", Modifier.weight(1f), remplir = true) {
                RouleauListe(
                    choixCv, choixCv.minBy { abs(it - v.cv) }, { cv -> onMaj(v.copy(cv = cv)) },
                    // intitulés exacts du barème des impôts (pas de majuscules forcées)
                    { BaremeKilometrique.libelleCv(v.type, it) },
                    modifier = Modifier.fillMaxWidth(), taillePolice = 12,
                )
            }
        }
        Rangee {
            Emplacement("Carburant / énergie") {
                RouleauListe(Energie.entries, v.energie, { e -> onMaj(v.copy(energie = e)) }, { it.libelle.uppercase() }, largeur = LARGEUR_ENERGIE)
            }
            Emplacement("Kilométrage annuel", unite = "KM") {
                // même largeur que le tambour CARBURANT / ÉNERGIE (240 dp) : roues élargies, hauteur inchangée
                RouleauNombre(v.kmAnnuels, { km -> onMaj(v.copy(kmAnnuels = km)) }, entiers = 6, largeurRoue = LARGEUR_ROUE_KM)
            }
        }
        // Bouton OUI/NON centré, son titre à sa gauche ; le tambour MON COÛT n'apparaît que sur OUI.
        Row(verticalAlignment = Alignment.Bottom) {
            ZoneBouton("Propre coût", centre = true) {
                BoutonOuiNon(v.coutKmPerso != null, { on ->
                    // OUI : on part du coût du barème arrondi au millième ; NON : null = retour au barème
                    onMaj(v.copy(coutKmPerso = if (on) Math.round(v.coutKmBareme * 1000) / 1000.0 else null))
                }, "Utiliser mon propre coût")
            }
        }
        // `?.let { perso -> }` : ce bloc n'est affiché que si coutKmPerso n'est pas null (bouton sur OUI)
        v.coutKmPerso?.let { perso ->
            Emplacement("Mon coût", unite = "€/KM") {
                RouleauNombre(perso, { c -> onMaj(v.copy(coutKmPerso = c)) }, entiers = 1, decimales = 3)
            }
        }
        // Ligne de synthèse : coût retenu et son origine
        Gravure(
            "Coût retenu : ${fmtEuro(v.coutKmEffectif, 3)}/km — " + origineCout(v) +
                ". Le surcoût charge / remorque se règle à chaque estimation (tableau TRAJET)."
        )
    }
}

/** Origine du coût au km : propre coût, ou barème (kilométrage, énergie). */
private fun origineCout(v: Vehicule): String =
    if (v.coutKmPerso != null) "votre propre coût" else {
        "barème fiscal à ${fmtNb(v.kmAnnuels)} km/an" +
            if (v.energie == Energie.ELECTRIQUE) ", majoration électrique +20 %" else ", hybrides comptés comme thermiques"
    }

/**
 * Résumé du véhicule pour l'onglet Estimation (lecture seule) :
 * le véhicule se règle dans l'onglet Réglages, une seule fois.
 */
@Composable
fun ResumeVehicule(v: Vehicule) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            // ex. « VOITURE 5 CV · THERMIQUE · 0,450 €/KM »
            "${v.type.libelle} ${BaremeKilometrique.libelleCv(v.type, v.cv)} · ${v.energie.libelle} · ${fmtEuro(v.coutKmEffectif, 3)}/km".uppercase(),
            style = Vintage.grave.copy(fontSize = 13.sp, letterSpacing = 1.sp),
        )
        Gravure("Coût au km : " + origineCout(v) + ". Véhicule modifiable dans l'onglet RÉGLAGES.")
    }
}
