/*
 * ─────────────────────────────────────────────────────────────────────────────
 * ProcedureTest.kt — LES VALEURS DE LA PROCÉDURE DE TEST MANUELLE
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   Chaque montant annoncé dans PROCEDURE_TEST.md (à vérifier sur le téléphone) est
 *   d'abord recalculé ici. Si ce test passe mais que l'écran affiche autre chose,
 *   le problème vient de l'affichage ou des tambours, pas du calcul.
 *
 * MAINTENANCE
 *   Modifier un montant dans PROCEDURE_TEST.md → modifier aussi le test correspondant
 *   (les noms de fonction rappellent la section : section3_optionA…).
 * ─────────────────────────────────────────────────────────────────────────────
 */
package com.perso.expresstravel.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/** Valeurs attendues de PROCEDURE_TEST.md, avec les réglages par défaut. */
class ProcedureTest {

    private val eps = 1e-6
    private val defaut = Reglages()

    @Test
    fun section2_bareme() {
        assertEquals(0.450, Vehicule().coutKmEffectif, eps)
        assertEquals(0.540, Vehicule(energie = Energie.ELECTRIQUE).coutKmEffectif, eps)
        assertEquals(0.636, Vehicule(kmAnnuels = 4000.0).coutKmEffectif, eps)
        // surcoût charge / remorque : réglé sur le déplacement (tableau TRAJET)
        assertEquals(0.495, Calculateur.coutKmRetenu(Vehicule(), Deplacement(surcoutPct = 10.0)), eps)
        assertEquals(99.0, Calculateur.calculer(defaut, Deplacement(distanceAllerKm = 100.0, surcoutPct = 10.0)).totalHt, eps)
        assertEquals(0.495, Vehicule(cv = 7).coutKmEffectif, eps) // 15 000 × 0,394 + 1 515

    }

    @Test
    fun section3_optionA() {
        val d = Deplacement(
            distanceAllerKm = 100.0, peagesAller = listOf(10.0), dureeAllerMin = 90.0, nbSalaries = 1,
            jours = 2, nuits = 1, repasParJour = 2, prixRepas = 15.0, prixNuit = 80.0,
            parkingParJour = 5.0, tvaPct = 20.0,
        )
        val r = Calculateur.calculer(defaut, d)
        assertEquals(listOf(90.0, 105.0, 90.0, 20.0, 10.0, 120.0, 160.0), r.lignes.map { Math.round(it.montant * 100) / 100.0 })
        assertEquals(595.0, r.totalHt, eps)
        assertEquals(119.0, r.tva, eps)
        assertEquals(714.0, r.totalTtc, eps)
    }

    @Test
    fun section4_optionB() {
        val d = Deplacement(mode = ModeCalcul.KILOMETRIQUE, distanceAllerKm = 100.0, dureeAllerMin = 60.0)
        val avec = Calculateur.calculer(defaut, d)
        assertEquals(0.800, avec.prixKmHt!!, eps)
        assertEquals(160.0, avec.totalHt, eps)
        val sans = Calculateur.calculer(defaut, d.copy(tempsDansPrixKm = false))
        assertEquals(0.450, sans.prixKmHt!!, eps)
        assertEquals(90.0, sans.totalHt, eps)
    }

    @Test
    fun section5_optionC() {
        val d = Deplacement(mode = ModeCalcul.CHANTIER, distanceAllerKm = 50.0, jours = 12, frequence = Frequence.HEBDOMADAIRE, prixNuit = 80.0)
        val r = Calculateur.calculer(defaut, d)
        assertEquals(3, r.nbAllersRetours); assertEquals(9, r.nuits)
        assertEquals(855.0, r.totalHt, eps)
        assertEquals(71.25, r.parJourHt!!, eps)
        val q = Calculateur.calculer(defaut, d.copy(jours = 10, frequence = Frequence.QUOTIDIEN))
        assertEquals(450.0, q.totalHt, eps); assertEquals(45.0, q.parJourHt!!, eps)
        val u = Calculateur.calculer(defaut, d.copy(frequence = Frequence.UNIQUE))
        assertEquals(1, u.nbAllersRetours); assertEquals(11, u.nuits)
    }

    @Test
    fun section6_imprevus_gestion_arrondi() {
        val reg = defaut.copy(imprevusPct = 10.0, margePct = 10.0, arrondi = Arrondi.CINQ)
        val r = Calculateur.calculer(reg, Deplacement(distanceAllerKm = 50.0, prixRepas = 0.0, prixNuit = 0.0))
        assertEquals(45.0, r.sousTotal, eps)
        assertEquals(4.5, r.imprevus, eps)
        assertEquals(4.95, r.marge, eps)
        assertEquals(0.55, r.arrondi, eps)
        assertEquals(55.0, r.totalHt, eps)
    }

    @Test
    fun valeurs_par_defaut_urssaf() {
        assertEquals(21.40, defaut.prixRepas, eps)
        assertEquals(56.80, defaut.prixNuit, eps)
        assertEquals(76.60, ZoneHebergement.PARIS.prix, eps)
        assertEquals(21.40, Deplacement().prixRepas, eps)
    }
}
