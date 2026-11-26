package com.perso.expresstravel.domain

import kotlin.math.ceil
import kotlin.math.max

object Calculateur {

    private const val JOURS_PAR_SEMAINE = 5

    fun nbAllersRetours(d: Deplacement): Int = when (d.mode) {
        ModeCalcul.CHANTIER -> when (d.frequence) {
            Frequence.QUOTIDIEN -> max(d.jours, 1)
            Frequence.HEBDOMADAIRE -> max(ceil(d.jours / JOURS_PAR_SEMAINE.toDouble()).toInt(), 1)
            Frequence.UNIQUE -> 1
        }
        else -> 1
    }

    fun nuits(d: Deplacement): Int = when (d.mode) {
        ModeCalcul.CHANTIER -> when (d.frequence) {
            Frequence.QUOTIDIEN -> 0
            else -> max(d.jours - nbAllersRetours(d), 0)
        }
        else -> max(d.nuits, 0)
    }

    fun calculer(r: Reglages, d: Deplacement): Resultat {
        val nbAr = nbAllersRetours(d)
        val nuits = nuits(d)
        val jours = max(d.jours, 1)
        val vehicules = max(d.nbVehicules, 1)
        val personnes = 1 + max(d.nbSalaries, 0)
        val parc = (0 until vehicules).map { r.vehicule(it) }
        val kmParVehicule = d.distanceAllerKm * 2 * nbAr
        val kmTotal = kmParVehicule * vehicules
        val heuresRoute = d.dureeAllerMin / 60.0 * 2 * nbAr
        val coefTemps = 1 + d.majorationTempsPct / 100

        val vehicule = parc.sumOf { kmParVehicule * it.coutKmEffectif }
        // coût moyen pondéré au km (affichage, forfait B)
        val coutKm = if (kmTotal > 0) vehicule / kmTotal else parc.map { it.coutKmEffectif }.average()
        val tempsConducteur = heuresRoute * r.tauxHoraireConducteur * coefTemps
        val tempsSalaries = heuresRoute * r.tauxHoraireSalarie * max(d.nbSalaries, 0) * coefTemps
        val compterTemps = d.mode != ModeCalcul.KILOMETRIQUE || d.tempsDansPrixKm

        val peagesParVehicule = (0 until vehicules).map { d.peage(it) }
        val peages = peagesParVehicule.sum() * 2 * nbAr
        val parking = d.parkingParJour * jours * vehicules
        val repas = d.repasParJour * d.prixRepas * jours * personnes
        val hebergement = nuits * d.prixNuit * personnes

        val lignes = buildList {
            parc.forEachIndexed { i, v ->
                add(
                    LigneCout(
                        if (parc.size == 1) "Véhicule" else "Véhicule ${i + 1}",
                        "${v.resume} · ${fmtNb(kmParVehicule)} km × ${fmtEuro(v.coutKmEffectif, 3)}",
                        kmParVehicule * v.coutKmEffectif,
                    )
                )
            }
            if (compterTemps && tempsConducteur > 0)
                add(LigneCout("Temps de route", "${fmtHeures(heuresRoute)} × ${fmtEuro(r.tauxHoraireConducteur)}/h", tempsConducteur))
            if (compterTemps && tempsSalaries > 0)
                add(LigneCout("Salarié(s) accompagnant(s)", "${d.nbSalaries} × ${fmtHeures(heuresRoute)} × ${fmtEuro(r.tauxHoraireSalarie)}/h", tempsSalaries))
            if (peages > 0) {
                val detail = if (vehicules == 1) "${2 * nbAr} passage(s) × ${fmtEuro(d.peage(0))}"
                else "${2 * nbAr} passage(s) × (" + peagesParVehicule.joinToString(" + ") { fmtEuro(it) } + ")"
                add(LigneCout("Péages", detail, peages))
            }
            if (parking > 0) add(LigneCout("Stationnement", "$jours j × $vehicules véh.", parking))
            if (repas > 0) add(LigneCout("Repas", "$personnes pers. × ${d.repasParJour}/j × $jours j", repas))
            if (hebergement > 0) add(LigneCout("Hébergement", "$personnes pers. × $nuits nuit(s)", hebergement))
        }

        val sousTotal = lignes.sumOf { it.montant }
        val imprevus = sousTotal * r.imprevusPct / 100
        val marge = (sousTotal + imprevus) * r.margePct / 100
        val brut = sousTotal + imprevus + marge
        val totalHt = arrondirSup(brut, r.arrondi.pas)
        val tva = totalHt * d.tvaPct / 100

        val coef = (1 + r.imprevusPct / 100) * (1 + r.margePct / 100)
        val prixKmHt = if (d.mode == ModeCalcul.KILOMETRIQUE && kmTotal > 0) {
            val base = vehicule + if (d.tempsDansPrixKm) tempsConducteur + tempsSalaries else 0.0
            base * coef / kmTotal
        } else null

        return Resultat(
            lignes = lignes,
            sousTotal = sousTotal,
            imprevus = imprevus,
            marge = marge,
            arrondi = totalHt - brut,
            totalHt = totalHt,
            tva = tva,
            totalTtc = totalHt + tva,
            kmTotal = kmTotal,
            heuresRoute = heuresRoute,
            nbAllersRetours = nbAr,
            nuits = nuits,
            coutKm = coutKm,
            prixKmHt = prixKmHt,
            parJourHt = if (d.mode == ModeCalcul.CHANTIER) totalHt / jours else null,
        )
    }

    /** Arrondi au pas supérieur (avec tolérance pour les erreurs de flottants). */
    fun arrondirSup(montant: Double, pas: Double): Double {
        if (montant <= 0) return 0.0 // évite aussi le « -0,0 » de ceil()
        if (pas <= 0) return Math.round(montant * 100) / 100.0
        return ceil(montant / pas - 1e-9) * pas
    }
}
