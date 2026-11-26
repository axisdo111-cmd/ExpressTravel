/*
 * ─────────────────────────────────────────────────────────────────────────────
 * EcranReglages.kt — L'ONGLET RÉGLAGES (couche « ui »)
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   Paramètres permanents de l'entreprise : véhicule, taux horaires, valeurs proposées
 *   par défaut (repas, nuit, TVA) et règles du devis (imprévus, frais de gestion, arrondi).
 *
 * MÉTHODE
 *   Une colonne qui défile (verticalScroll) contenant des « modules de rack » (ModuleRack).
 *   Chaque tambour reçoit la valeur actuelle et une lambda qui demande la modification :
 *     RouleauNombre(r.prixRepas, { v -> maj { it.copy(prixRepas = v) } }, …)
 *     → maj (= vm.majReglages) crée des réglages modifiés et les enregistre.
 *
 * DÉBOGAGE
 *   Un réglage qui ne « tient » pas après redémarrage ? Vérifier data/Stockage.kt.
 * ─────────────────────────────────────────────────────────────────────────────
 */
package com.perso.expresstravel.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.perso.expresstravel.domain.Arrondi
import com.perso.expresstravel.domain.BaremeUrssaf
import com.perso.expresstravel.domain.Reglages
import com.perso.expresstravel.domain.TauxTva
import com.perso.expresstravel.domain.fmtEuro
import com.perso.expresstravel.domain.fmtNb
import com.perso.expresstravel.ui.vintage.BoutonAcier
import com.perso.expresstravel.ui.vintage.Vintage
import com.perso.expresstravel.ui.vintage.Emplacement
import com.perso.expresstravel.ui.vintage.Gravure
import com.perso.expresstravel.ui.vintage.ModuleRack
import com.perso.expresstravel.ui.vintage.Rangee
import com.perso.expresstravel.ui.vintage.RouleauListe
import com.perso.expresstravel.ui.vintage.RouleauNombre
import com.perso.expresstravel.ui.vintage.chassis
import kotlin.math.abs


/**
 * Écran des réglages.
 * @param r        réglages actuels (à afficher)
 * @param maj      fonction de modification : reçoit une transformation (Reglages) -> Reglages
 * @param modifier taille/marges imposées par l'écran parent (convention Compose : toujours le proposer)
 */
@Composable
fun EcranReglages(r: Reglages, maj: ((Reglages) -> Reglages) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .chassis()                              // fond d'acier sombre
            .verticalScroll(rememberScrollState())  // la colonne défile au doigt
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp), // 14 dp entre chaque module
    ) {
        // Même panneau que sur l'écran Estimation : modifier ici ou là-bas, c'est la même donnée
        ModuleRack("Véhicule") {
            PanneauVehicule(1, r.vehicule(0), { nv -> maj { it.avecVehicule(0, nv) } })
        }

        ModuleRack("Temps de route") {
            Rangee { // passe à la ligne si l'écran est trop étroit
                Emplacement("Mon taux horaire", unite = "€/H") {
                    // 3 chiffres + 2 décimales : de 000,00 à 999,99
                    RouleauNombre(r.tauxHoraireConducteur, { v -> maj { it.copy(tauxHoraireConducteur = v) } }, entiers = 3, decimales = 2)
                }
                Emplacement("Taux salarié", unite = "€/H") {
                    RouleauNombre(r.tauxHoraireSalarie, { v -> maj { it.copy(tauxHoraireSalarie = v) } }, entiers = 3, decimales = 2)
                }
            }
            Gravure("Taux facturé au client pour le temps passé sur la route.")
        }

        ModuleRack("Valeurs par défaut") {
            Rangee {
                Emplacement("Repas", unite = "€") {
                    RouleauNombre(r.prixRepas, { v -> maj { it.copy(prixRepas = v) } }, entiers = 3, decimales = 2)
                }
                Emplacement("Nuit d'hôtel", unite = "€") {
                    RouleauNombre(r.prixNuit, { v -> maj { it.copy(prixNuit = v) } }, entiers = 3, decimales = 2)
                }
            }
            Emplacement("TVA") {
                // minBy { } : le taux de la liste le plus proche de la valeur enregistrée
                RouleauListe(TauxTva.entries, TauxTva.entries.minBy { abs(it.taux - r.tvaPct) }, { t -> maj { it.copy(tvaPct = t.taux) } }, { it.libelle }, largeur = 230.dp)
            }
            Gravure("Appliquées à chaque nouvelle estimation. ${BaremeUrssaf.LIBELLE} : repas ${fmtEuro(BaremeUrssaf.REPAS)} ; nuit + petit-déjeuner ${fmtEuro(BaremeUrssaf.NUIT_PROVINCE)} (province), ${fmtEuro(BaremeUrssaf.NUIT_PARIS)} (Paris, 92, 93, 94).")
        }

        ModuleRack("Devis") {
            Rangee {
                Emplacement("Imprévus", unite = "%") {
                    RouleauNombre(r.imprevusPct, { v -> maj { it.copy(imprevusPct = v) } }, entiers = 2)
                }
                Emplacement("Frais de gestion", unite = "%") {
                    RouleauNombre(r.margePct, { v -> maj { it.copy(margePct = v) } }, entiers = 2)
                }
                Emplacement("Arrondi HT (sup.)") {
                    RouleauListe(Arrondi.entries, r.arrondi, { a -> maj { it.copy(arrondi = a) } }, { it.libelle.uppercase() }, largeur = 96.dp)
                }
            }
        }

        ModuleRack("Barème fiscal") {
            Gravure(
                // les « + » assemblent plusieurs morceaux de texte sur plusieurs lignes de code
                "Le barème kilométrique est publié chaque année par l'administration fiscale. Vérifiez sur impots.gouv.fr ; " +
                    "s'il a changé, activez « mon propre coût ». Véhicule 1 à ${fmtNb(r.vehicule(0).kmAnnuels)} km/an : " +
                    "${fmtEuro(r.vehicule(0).coutKmBareme, 3)}/km avec le barème actuel."
            )
        }
    }
}
