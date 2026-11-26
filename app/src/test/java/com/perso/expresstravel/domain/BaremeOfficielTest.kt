/*
 * ─────────────────────────────────────────────────────────────────────────────
 * BaremeOfficielTest.kt — CONTRÔLE DU BARÈME KILOMÉTRIQUE OFFICIEL
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   Recopie les formules officielles (page BOFiP) et vérifie que domain/Bareme.kt
 *   donne exactement les mêmes montants, pour chaque puissance et chaque tranche.
 *   Une faute de frappe dans Bareme.kt fait échouer ce test.
 *
 * MISE À JOUR ANNUELLE
 *   Nouveau barème : modifier Bareme.kt ET les tableaux `officiel` / `motos` ci-dessous.
 * ─────────────────────────────────────────────────────────────────────────────
 */
package com.perso.expresstravel.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Barème officiel BOFiP BOI-BAREME-000001 (arrêté du 27/03/2023), en vigueur pour la déclaration 2026.
 * Chaque formule est recopiée de la page et vérifiée dans ses trois tranches.
 */
class BaremeOfficielTest {

    private val eps = 1e-6
    /** Raccourci : montant annuel d'un véhicule thermique. */
    private fun m(t: TypeVehicule, cv: Int, d: Double) = BaremeKilometrique.montantAnnuel(t, cv, d, Energie.THERMIQUE)

    @Test
    fun voitures() {
        // cv to (a1, a2, b2, a3) — d jusqu'à 5 000 | 5 001 à 20 000 | au-delà de 20 000
        val officiel = mapOf(
            3 to listOf(0.529, 0.316, 1065.0, 0.370),
            4 to listOf(0.606, 0.340, 1330.0, 0.407),
            5 to listOf(0.636, 0.357, 1395.0, 0.427),
            6 to listOf(0.665, 0.374, 1457.0, 0.447),
            7 to listOf(0.697, 0.394, 1515.0, 0.470),
        )
        officiel.forEach { (cv, f) ->
            assertEquals("$cv CV ≤ 5000", 4000 * f[0], m(TypeVehicule.VOITURE, cv, 4000.0), eps)
            assertEquals("$cv CV 5001-20000", 10000 * f[1] + f[2], m(TypeVehicule.VOITURE, cv, 10000.0), eps)
            assertEquals("$cv CV > 20000", 25000 * f[3], m(TypeVehicule.VOITURE, cv, 25000.0), eps)
        }
        // « 3 CV et moins » / « 7 CV et plus »
        assertEquals(m(TypeVehicule.VOITURE, 3, 4000.0), m(TypeVehicule.VOITURE, 2, 4000.0), eps)
        assertEquals(m(TypeVehicule.VOITURE, 7, 4000.0), m(TypeVehicule.VOITURE, 11, 4000.0), eps)
    }

    @Test
    fun motos_et_cyclomoteurs() {
        // jusqu'à 3 000 | 3 001 à 6 000 | au-delà de 6 000
        val motos = mapOf(
            2 to listOf(0.395, 0.099, 891.0, 0.248),
            5 to listOf(0.468, 0.082, 1158.0, 0.275),
            6 to listOf(0.606, 0.079, 1583.0, 0.343),
        )
        motos.forEach { (cv, f) ->
            assertEquals(2000 * f[0], m(TypeVehicule.MOTO, cv, 2000.0), eps)
            assertEquals(5000 * f[1] + f[2], m(TypeVehicule.MOTO, cv, 5000.0), eps)
            assertEquals(8000 * f[3], m(TypeVehicule.MOTO, cv, 8000.0), eps)
        }
        assertEquals(2000 * 0.315, m(TypeVehicule.CYCLOMOTEUR, 1, 2000.0), eps)
        assertEquals(5000 * 0.079 + 711, m(TypeVehicule.CYCLOMOTEUR, 1, 5000.0), eps)
        assertEquals(8000 * 0.198, m(TypeVehicule.CYCLOMOTEUR, 1, 8000.0), eps)
    }

    @Test
    fun electrique_majore_20_pourcent() {
        listOf(TypeVehicule.VOITURE, TypeVehicule.MOTO, TypeVehicule.CYCLOMOTEUR).forEach { t ->
            val cv = t.choixCv.first()
            assertEquals(
                m(t, cv, 7000.0) * 1.2,
                BaremeKilometrique.montantAnnuel(t, cv, 7000.0, Energie.ELECTRIQUE), eps,
            )
        }
    }
}
