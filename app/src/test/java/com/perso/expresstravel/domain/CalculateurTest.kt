/*
 * ─────────────────────────────────────────────────────────────────────────────
 * CalculateurTest.kt — TESTS AUTOMATIQUES du moteur de calcul
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   Vérifie, sans téléphone, que les calculs donnent les bons montants
 *   (barème, options A/B/C, imprévus, frais de gestion, arrondi, lecture des nombres).
 *
 * MÉTHODE (bibliothèque JUnit)
 *   - chaque fonction marquée @Test est un test indépendant ;
 *   - assertEquals(attendu, obtenu, eps) échoue si l'écart dépasse eps (1e-6 = 0,000001),
 *     tolérance nécessaire car les nombres à virgule ne sont pas exacts en informatique ;
 *   - les noms de fonction entre accolades décrivent le cas testé.
 *
 * LANCER
 *   ./gradlew testDebugUnitTest   ou, dans Android Studio, la flèche verte à gauche de la classe.
 *   Rapport : app/build/reports/tests/testDebugUnitTest/index.html
 * ─────────────────────────────────────────────────────────────────────────────
 */
package com.perso.expresstravel.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculateurTest {

    /** Tolérance des comparaisons de nombres à virgule. */
    private val eps = 1e-6

    @Test
    fun bareme_voiture_5cv_tranche2() {
        // 15 000 km × 0,357 + 1 395 = 6 750 € → 0,45 €/km
        val montant = BaremeKilometrique.montantAnnuel(TypeVehicule.VOITURE, 5, 15_000.0, Energie.THERMIQUE)
        assertEquals(6750.0, montant, eps)
        assertEquals(0.45, BaremeKilometrique.coutParKm(TypeVehicule.VOITURE, 5, 15_000.0, Energie.THERMIQUE), eps)
    }

    @Test
    fun bareme_electrique_majore_de_20_pourcent() {
        val t = BaremeKilometrique.montantAnnuel(TypeVehicule.VOITURE, 4, 4_000.0, Energie.THERMIQUE)
        val e = BaremeKilometrique.montantAnnuel(TypeVehicule.VOITURE, 4, 4_000.0, Energie.ELECTRIQUE)
        assertEquals(t * 1.2, e, eps)
    }

    @Test
    fun bareme_cv_hors_bornes_rabattu() {
        val a = BaremeKilometrique.montantAnnuel(TypeVehicule.VOITURE, 11, 25_000.0, Energie.THERMIQUE)
        assertEquals(25_000 * 0.470, a, eps)
    }

    @Test
    fun forfait_aller_retour_complet() {
        val r = Reglages(vehicules = listOf(Vehicule(coutKmPerso = 0.5)), tauxHoraireConducteur = 40.0, tauxHoraireSalarie = 30.0, arrondi = Arrondi.AUCUN)
        val d = Deplacement(
            distanceAllerKm = 100.0, dureeAllerMin = 90.0, peagesAller = listOf(10.0), nbSalaries = 1,
            jours = 2, nuits = 1, repasParJour = 2, prixRepas = 15.0, prixNuit = 80.0, parkingParJour = 5.0, tvaPct = 20.0,
        )
        val res = Calculateur.calculer(r, d)
        // véhicule 200 km × 0,5 = 100 ; temps 3 h × 40 = 120 ; salarié 3 h × 30 = 90
        // péages 20 ; parking 10 ; repas 2 pers × 2 × 2 j × 15 = 120 ; nuit 2 pers × 80 = 160
        assertEquals(620.0, res.totalHt, eps)
        assertEquals(124.0, res.tva, eps)
        assertEquals(744.0, res.totalTtc, eps)
        assertNull(res.prixKmHt)
    }

    @Test
    fun chantier_hebdomadaire_calcule_ar_et_nuits() {
        val d = Deplacement(mode = ModeCalcul.CHANTIER, jours = 12, frequence = Frequence.HEBDOMADAIRE)
        assertEquals(3, Calculateur.nbAllersRetours(d))
        assertEquals(9, Calculateur.nuits(d))
        val q = d.copy(frequence = Frequence.QUOTIDIEN)
        assertEquals(12, Calculateur.nbAllersRetours(q))
        assertEquals(0, Calculateur.nuits(q))
        val u = d.copy(frequence = Frequence.UNIQUE)
        assertEquals(1, Calculateur.nbAllersRetours(u))
        assertEquals(11, Calculateur.nuits(u))
    }

    @Test
    fun chantier_lisse_par_jour() {
        val r = Reglages(vehicules = listOf(Vehicule(coutKmPerso = 0.5)), tauxHoraireConducteur = 0.0, arrondi = Arrondi.AUCUN)
        val d = Deplacement(mode = ModeCalcul.CHANTIER, distanceAllerKm = 50.0, jours = 10, frequence = Frequence.QUOTIDIEN)
        val res = Calculateur.calculer(r, d)
        assertEquals(500.0, res.totalHt, eps) // 10 A/R × 100 km × 0,5
        assertEquals(50.0, res.parJourHt!!, eps)
    }

    @Test
    fun forfait_km_avec_et_sans_temps() {
        val r = Reglages(vehicules = listOf(Vehicule(coutKmPerso = 0.5)), tauxHoraireConducteur = 40.0, margePct = 10.0, arrondi = Arrondi.AUCUN)
        val d = Deplacement(mode = ModeCalcul.KILOMETRIQUE, distanceAllerKm = 100.0, dureeAllerMin = 60.0)
        // (100 + 80) × 1,1 / 200 km
        assertEquals(0.99, Calculateur.calculer(r, d).prixKmHt!!, eps)
        assertEquals(0.55, Calculateur.calculer(r, d.copy(tempsDansPrixKm = false)).prixKmHt!!, eps)
    }

    @Test
    fun imprevus_marge_arrondi() {
        val r = Reglages(vehicules = listOf(Vehicule(coutKmPerso = 1.0)), tauxHoraireConducteur = 0.0, imprevusPct = 10.0, margePct = 10.0, arrondi = Arrondi.CINQ)
        val d = Deplacement(distanceAllerKm = 50.0) // 100 € → 110 → 121 → arrondi 125
        val res = Calculateur.calculer(r, d)
        assertEquals(125.0, res.totalHt, eps)
        assertEquals(4.0, res.arrondi, eps)
    }

    @Test
    fun arrondi_exact_ne_monte_pas() {
        assertEquals(120.0, Calculateur.arrondirSup(120.0, 5.0), eps)
        // pas de zéro négatif (affichait « -0,00 » sur le compteur)
        assertEquals("0,00", String.format(java.util.Locale.FRANCE, "%.2f", Calculateur.arrondirSup(0.0, 1.0)))
        assertEquals(120.0, Calculateur.arrondirSup(119.9999999999, 1.0), 1e-6)
    }

    @Test
    fun saisie_virgule() {
        assertEquals(12.5, parseNombre("12,5")!!, eps)
        assertEquals(1200.0, parseNombre("1 200")!!, eps)
        assertNull(parseNombre(""))
    }
}
