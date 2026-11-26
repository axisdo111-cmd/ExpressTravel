package com.perso.expresstravel.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.perso.expresstravel.domain.BaremeUrssaf
import com.perso.expresstravel.domain.ZoneHebergement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.perso.expresstravel.domain.Calculateur
import com.perso.expresstravel.domain.Deplacement
import com.perso.expresstravel.domain.Frequence
import com.perso.expresstravel.domain.ModeCalcul
import com.perso.expresstravel.domain.Reglages
import com.perso.expresstravel.domain.Resultat
import com.perso.expresstravel.domain.TauxTva
import com.perso.expresstravel.domain.fmtEuro
import com.perso.expresstravel.domain.fmtHeures
import com.perso.expresstravel.domain.fmtNb
import com.perso.expresstravel.ui.vintage.BoutonAcier
import com.perso.expresstravel.ui.vintage.BoutonLumineux
import com.perso.expresstravel.ui.vintage.ROUGE_LUMINEUX
import com.perso.expresstravel.ui.vintage.VERT_LUMINEUX
import com.perso.expresstravel.ui.vintage.Emplacement
import com.perso.expresstravel.ui.vintage.Gravure
import com.perso.expresstravel.ui.vintage.BoutonOuiNon
import com.perso.expresstravel.ui.vintage.RETRAIT_ZONE_BOUTON
import com.perso.expresstravel.ui.vintage.ZoneBouton
import com.perso.expresstravel.ui.vintage.ModuleRack
import com.perso.expresstravel.ui.vintage.PapierListing
import com.perso.expresstravel.ui.vintage.PlaqueLaiton
import com.perso.expresstravel.ui.vintage.Rangee
import com.perso.expresstravel.ui.vintage.RouleauEntier
import com.perso.expresstravel.ui.vintage.RouleauListe
import com.perso.expresstravel.ui.vintage.RouleauNombre
import com.perso.expresstravel.ui.vintage.RubanDymo
import com.perso.expresstravel.ui.vintage.Touches
import com.perso.expresstravel.ui.vintage.Vintage
import com.perso.expresstravel.ui.vintage.chassis
import com.perso.expresstravel.ui.vintage.montantListing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DESCRIPTIONS = mapOf(
    ModeCalcul.ALLER_RETOUR to "Prix fixe pour un déplacement complet (aller + retour), frais sur place compris.",
    ModeCalcul.KILOMETRIQUE to "Tarif au km à porter sur le devis. Péages et frais sur place s'ajoutent à part.",
    ModeCalcul.CHANTIER to "Coût total des déplacements d'un chantier de plusieurs jours, lissé par jour.",
)

private val POURCENTAGES = (0..100 step 5).toList()

@Composable
fun EcranEstimation(
    reglages: Reglages,
    d: Deplacement,
    r: Resultat,
    maj: ((Deplacement) -> Deplacement) -> Unit,
    majReglages: ((Reglages) -> Reglages) -> Unit,
    onEnregistrer: () -> Unit,
    onPartager: () -> Unit,
    onNouvelle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmerRaz by remember { mutableStateOf(false) }
    if (confirmerRaz) {
        AlertDialog(
            onDismissRequest = { confirmerRaz = false },
            title = { Text("Remettre la saisie à zéro ?") },
            text = { Text("Distance, temps, péages, séjour et frais reviennent aux valeurs par défaut. Les réglages et le parc de véhicules sont conservés.") },
            confirmButton = { TextButton(onClick = { onNouvelle(); confirmerRaz = false }) { Text("Remettre à zéro") } },
            dismissButton = { TextButton(onClick = { confirmerRaz = false }) { Text("Annuler") } },
        )
    }
    Column(
        modifier
            .chassis()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // ---------- Sélecteur d'option ----------
        ModuleRack("Option de calcul") {
            Touches(
                ModeCalcul.entries, d.mode,
                { "${it.court} · ${it.onglet.uppercase()}" },
                { m -> maj { it.copy(mode = m) } },
            )
            Gravure(DESCRIPTIONS.getValue(d.mode))
        }

        // ---------- Véhicule (relié aux réglages) ----------
        ModuleRack("Véhicule") {
            PanneauVehicule(1, reglages.vehicule(0), { nv -> majReglages { it.avecVehicule(0, nv) } })
        }

        // ---------- Trajet ----------
        ModuleRack("Trajet") {
            Emplacement("Client / chantier") {
                RubanDymo(d.libelle, { v -> maj { it.copy(libelle = v) } }, "Nom du client")
            }
            // retrait à droite = marge de la sous-plaque VÉHICULE : RAZ sous le bouton OUI/NON
            Row(Modifier.padding(end = RETRAIT_ZONE_BOUTON), verticalAlignment = Alignment.Bottom) {
                Emplacement("Distance aller", unite = "KM") {
                    RouleauNombre(d.distanceAllerKm, { v -> maj { it.copy(distanceAllerKm = v) } }, entiers = 4, description = "Distance aller en km")
                }
                // rouge lumineux, passe au vert tant que le doigt est dessus
                ZoneBouton {
                    BoutonLumineux("RAZ", ROUGE_LUMINEUX, { confirmerRaz = true }, couleurEnfonce = VERT_LUMINEUX, description = "Remettre la saisie à zéro")
                }
            }
            Emplacement("Péage aller", unite = "€") {
                RouleauNombre(d.peage(0), { v -> maj { it.avecPeage(0, v) } }, entiers = 3, decimales = 2, description = "Péage aller en euros")
            }
            Rangee {
                val h = (d.dureeAllerMin / 60).toInt()
                val mn = (d.dureeAllerMin - h * 60).toInt()
                Emplacement("Temps aller") {
                    RouleauEntier(h, { v -> maj { it.copy(dureeAllerMin = v * 60.0 + mn) } }, 0..23, largeur = 40.dp, format = { "%02d".format(it) })
                    Text("H", style = Vintage.tambour.copy(fontSize = 16.sp), color = Vintage.ivoire)
                    RouleauEntier(mn, { v -> maj { it.copy(dureeAllerMin = h * 60.0 + v) } }, 0..59, largeur = 40.dp, format = { "%02d".format(it) }, sansFin = true)
                }
            }
        }

        // ---------- Équipe ----------
        ModuleRack("Équipe") {
            Row(Modifier.padding(end = RETRAIT_ZONE_BOUTON), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Emplacement("Salariés") {
                    RouleauEntier(d.nbSalaries, { v -> maj { it.copy(nbSalaries = v) } }, 0..20)
                }
                Emplacement("Majoration", unite = "%") {
                    RouleauListe(POURCENTAGES, POURCENTAGES.minBy { kotlin.math.abs(it - d.majorationTempsPct) }, { v -> maj { it.copy(majorationTempsPct = v.toDouble()) } }, { "$it" }, largeur = 58.dp)
                }
                if (d.mode == ModeCalcul.KILOMETRIQUE) {
                    ZoneBouton("Temps / km") {
                        BoutonOuiNon(d.tempsDansPrixKm, { v -> maj { it.copy(tempsDansPrixKm = v) } }, "Temps de route inclus dans le prix au km")
                    }
                }
            }
            Gravure(
                "Taux horaires : ${fmtEuro(reglages.tauxHoraireConducteur)}/h (vous), ${fmtEuro(reglages.tauxHoraireSalarie)}/h (salarié). Majoration : heures sup., nuit, week-end." +
                    if (d.mode == ModeCalcul.KILOMETRIQUE) " TEMPS / KM : temps de route inclus dans le prix au km." else ""
            )
        }

        // ---------- Séjour / chantier ----------
        if (d.mode == ModeCalcul.CHANTIER) {
            ModuleRack("Chantier") {
                Emplacement("Durée du chantier", unite = "JOURS") {
                    RouleauNombre(d.jours.toDouble(), { v -> maj { it.copy(jours = v.toInt().coerceAtLeast(1)) } }, entiers = 3)
                }
                Emplacement("Fréquence des retours") {
                    RouleauListe(Frequence.entries, d.frequence, { f -> maj { it.copy(frequence = f) } }, { it.libelle.uppercase() }, largeur = 230.dp)
                }
                Gravure("→ ${Calculateur.nbAllersRetours(d)} aller(s)/retour(s) · ${Calculateur.nuits(d)} nuit(s) d'hébergement")
            }
        } else {
            ModuleRack("Séjour sur place") {
                Rangee {
                    Emplacement("Jours") {
                        RouleauEntier(d.jours, { v -> maj { it.copy(jours = v) } }, 1..90)
                    }
                    Emplacement("Nuits") {
                        RouleauEntier(d.nuits, { v -> maj { it.copy(nuits = v) } }, 0..90)
                    }
                }
            }
        }

        // ---------- Frais sur place ----------
        ModuleRack("Frais sur place") {
            Rangee {
                Emplacement("Repas / jour") {
                    RouleauEntier(d.repasParJour, { v -> maj { it.copy(repasParJour = v) } }, 0..3)
                }
                Emplacement("Prix d'un repas", unite = "€") {
                    RouleauNombre(d.prixRepas, { v -> maj { it.copy(prixRepas = v) } }, entiers = 3, decimales = 2)
                }
            }
            Emplacement("Prix d'une nuit", unite = "€") {
                RouleauNombre(d.prixNuit, { v -> maj { it.copy(prixNuit = v) } }, entiers = 3, decimales = 2)
            }
            val zones: List<ZoneHebergement?> = ZoneHebergement.entries + listOf(null)
            Emplacement("Forfait nuit URSSAF") {
                RouleauListe(zones, ZoneHebergement.entries.firstOrNull { it.prix == d.prixNuit },
                    { z -> if (z != null) maj { it.copy(prixNuit = z.prix) } }, { it?.libelle ?: "AUTRE PRIX" }, largeur = 240.dp)
            }
            // même format que le prix d'une nuit : 3 chiffres + 2 décimales
            Emplacement("Parking / jour", unite = "€") {
                RouleauNombre(d.parkingParJour, { v -> maj { it.copy(parkingParJour = v) } }, entiers = 3, decimales = 2)
            }
            Gravure("Repas et nuits par personne (vous + salariés). Valeurs par défaut : ${BaremeUrssaf.LIBELLE.lowercase()} – repas ${fmtEuro(BaremeUrssaf.REPAS)}, nuit + petit-déjeuner ${fmtEuro(BaremeUrssaf.NUIT_PROVINCE)} (province) ou ${fmtEuro(BaremeUrssaf.NUIT_PARIS)} (Paris, 92, 93, 94).")
        }

        // ---------- TVA ----------
        ModuleRack("TVA") {
            val preset = TauxTva.entries.firstOrNull { it.taux == d.tvaPct }
            val options: List<TauxTva?> = TauxTva.entries + listOf(null)
            Emplacement("Régime") {
                RouleauListe(options, preset, { t -> if (t != null) maj { it.copy(tvaPct = t.taux) } }, { it?.libelle ?: "AUTRE TAUX" }, largeur = 230.dp)
            }
            Emplacement("Taux appliqué", unite = "%") {
                RouleauNombre(d.tvaPct, { v -> maj { it.copy(tvaPct = v.coerceAtMost(20.0)) } }, entiers = 2, decimales = 1)
            }
            Gravure(preset?.detail ?: "Taux personnalisé (0 à 20 %).")
        }

        // ---------- Listing ----------
        PlaqueLaiton("Impression", Modifier.align(Alignment.CenterHorizontally))
        ListingEstimation(d, r, reglages)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BoutonAcier("Enregistrer", onEnregistrer, Modifier.weight(1f), actif = d.distanceAllerKm > 0, base = Vintage.laiton)
            BoutonAcier("Partager", onPartager, Modifier.weight(1f))
        }
        BoutonAcier("Nouvelle estimation", { confirmerRaz = true }, Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
fun ListingEstimation(d: Deplacement, r: Resultat, reglages: Reglages, date: Long = System.currentTimeMillis()) {
    val fmt = SimpleDateFormat("dd/MM/yyyy  HH:mm", Locale.FRANCE)
    PapierListing {
        centre("*** EXPRESS TRAVEL ***", gras = true)
        centre("ESTIMATION FRAIS DE DEPLACEMENT")
        ligne("DATE", fmt.format(Date(date)), pointilles = false)
        if (d.libelle.isNotBlank()) ligne("CLIENT", d.libelle.uppercase(), pointilles = false)
        ligne("OPTION ${d.mode.court}", d.mode.libelle.uppercase(), pointilles = false)
        ligne("DISTANCE ALLER", "${fmtNb(d.distanceAllerKm, 1)} KM", pointilles = false)
        if (d.mode == ModeCalcul.CHANTIER) ligne("CHANTIER", "${d.jours} J · ${r.nbAllersRetours} A/R", pointilles = false)
        trait()
        r.lignes.forEach {
            ligne(it.libelle.uppercase(), montantListing(it.montant))
            ligne("  " + it.detail, pointilles = false)
        }
        if (r.imprevus > 0) ligne("IMPREVUS ${fmtNb(reglages.imprevusPct, 1)} %", montantListing(r.imprevus))
        if (r.marge > 0) ligne("FRAIS GESTION ${fmtNb(reglages.margePct, 1)} %", montantListing(r.marge))
        if (r.arrondi > 0.004) ligne("ARRONDI", montantListing(r.arrondi))
        trait()
        ligne("TOTAL HT", montantListing(r.totalHt), gras = true)
        if (d.tvaPct > 0) {
            ligne("TVA ${fmtNb(d.tvaPct, 1)} %", montantListing(r.tva))
            ligne("TOTAL TTC", montantListing(r.totalTtc), gras = true)
        } else {
            centre("TVA NON APPLICABLE, ART. 293 B DU CGI")
        }
        trait(double = true)
        r.prixKmHt?.let { ligne("TARIF KM HT", "${fmtEuro(it, 3)}/KM".replace(' ', ' ').replace(' ', ' '), gras = true) }
        r.parJourHt?.let { ligne("PAR JOUR DE CHANTIER", montantListing(it) + " HT", gras = true) }
        ligne("KM PARCOURUS", fmtNb(r.kmTotal).replace(' ', ' '))
        ligne("TEMPS DE ROUTE", fmtHeures(r.heuresRoute).uppercase())
        ligne("COUT VEHICULE", "${fmtEuro(r.coutKm, 3)}/KM".replace(' ', ' ').replace(' ', ' '))
        vide()
        centre("--- FIN DE LISTING ---")
    }
}
