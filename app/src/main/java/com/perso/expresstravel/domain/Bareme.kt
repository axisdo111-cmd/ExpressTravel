/*
 * ─────────────────────────────────────────────────────────────────────────────
 * Bareme.kt — LE BARÈME KILOMÉTRIQUE DES IMPÔTS (couche « domain »)
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   Calcule le coût de revient d'un véhicule selon le barème officiel
 *   (BOFiP BOI-BAREME-000001, arrêté du 27/03/2023, en vigueur pour la déclaration 2026).
 *
 * MÉTHODE
 *   Le barème donne un MONTANT ANNUEL selon la distance annuelle d, par tranches :
 *     tranche 1 : d × a1      tranche 2 : d × a2 + b2      tranche 3 : d × a3
 *   On en déduit un coût moyen au km = montant annuel / d.
 *   Voitures : tranches ≤ 5 000 / 5 001–20 000 / > 20 000 km.
 *   Motos et cyclomoteurs : ≤ 3 000 / 3 001–6 000 / > 6 000 km.
 *
 * DÉBOGAGE / MISE À JOUR
 *   Nouveau barème publié ? Modifier les tables `voitures`, `motos`, `cyclomoteur`,
 *   puis le test app/src/test/.../BaremeOfficielTest.kt (qui recopie les formules officielles).
 * ─────────────────────────────────────────────────────────────────────────────
 */
package com.perso.expresstravel.domain

/**
 * Barème kilométrique fiscal (impôts.gouv – BOI-BAREME-000001).
 * Il couvre : dépréciation/usure, réparations, entretien, pneus, carburant et assurance.
 * Il NE couvre PAS : péages, stationnement (ajoutés séparément dans l'estimation).
 *
 * Formules : montant annuel = d × a (tranche 1) ; d × a + b (tranche 2) ; d × a (tranche 3).
 * À mettre à jour chaque année à la publication du nouveau barème.
 *
 * `object` : objet unique ; on appelle directement BaremeKilometrique.coutParKm(…).
 */
object BaremeKilometrique {

    /** Arrêté du 27 mars 2023, toujours en vigueur pour la déclaration 2026 (revenus 2025). */
    const val LIBELLE = "Barème fiscal en vigueur (arrêté du 27/03/2023)"

    /** Majoration légale pour les véhicules 100 % électriques. */
    const val MAJORATION_ELECTRIQUE = 0.20

    /**
     * Une ligne du barème : les 3 coefficients des tranches (a1, a2 + b2, a3).
     * `private` : invisible en dehors de cet objet.
     */
    private data class Ligne(val a1: Double, val a2: Double, val b2: Double, val a3: Double)

    // Voitures : tranches ≤ 5 000 km / 5 001 à 20 000 km / > 20 000 km
    // `mapOf(clé to valeur, …)` : dictionnaire puissance (CV) → ligne du barème.
    private val voitures = mapOf(
        3 to Ligne(0.529, 0.316, 1065.0, 0.370), // 3 CV et moins
        4 to Ligne(0.606, 0.340, 1330.0, 0.407),
        5 to Ligne(0.636, 0.357, 1395.0, 0.427),
        6 to Ligne(0.665, 0.374, 1457.0, 0.447),
        7 to Ligne(0.697, 0.394, 1515.0, 0.470), // 7 CV et plus
    )

    // Motocyclettes (> 50 cm³) : tranches ≤ 3 000 km / 3 001 à 6 000 km / > 6 000 km
    private val motos = mapOf(
        2 to Ligne(0.395, 0.099, 891.0, 0.248),  // 1 ou 2 CV
        5 to Ligne(0.468, 0.082, 1158.0, 0.275), // 3, 4 ou 5 CV
        6 to Ligne(0.606, 0.079, 1583.0, 0.343), // plus de 5 CV
    )

    // Cyclomoteurs (≤ 50 cm³) : mêmes tranches que les motos
    private val cyclomoteur = Ligne(0.315, 0.079, 711.0, 0.198)

    /**
     * Montant annuel du barème pour `kmAnnuels` km parcourus dans l'année.
     * Exemple : voiture 5 CV, 15 000 km → 15 000 × 0,357 + 1 395 = 6 750 €.
     */
    fun montantAnnuel(type: TypeVehicule, cv: Int, kmAnnuels: Double, energie: Energie): Double {
        val d = kmAnnuels.coerceAtLeast(0.0) // jamais négatif
        // `when` peut renvoyer une valeur : `base` reçoit le résultat de la branche choisie
        val base = when (type) {
            TypeVehicule.VOITURE -> {
                // coerceIn(3, 7) : ramène la puissance entre 3 et 7 (2 CV → ligne 3, 11 CV → ligne 7)
                // getValue() : lit le dictionnaire (erreur si la clé n'existe pas — impossible ici)
                val l = voitures.getValue(cv.coerceIn(3, 7))
                when { // `when` sans argument : la première condition vraie l'emporte
                    d <= 5_000 -> d * l.a1
                    d <= 20_000 -> d * l.a2 + l.b2
                    else -> d * l.a3
                }
            }
            TypeVehicule.MOTO, TypeVehicule.CYCLOMOTEUR -> { // une branche pour deux valeurs
                val l = if (type == TypeVehicule.CYCLOMOTEUR) cyclomoteur else motos.getValue(
                    when {
                        cv <= 2 -> 2
                        cv <= 5 -> 5
                        else -> 6
                    }
                )
                when {
                    d <= 3_000 -> d * l.a1
                    d <= 6_000 -> d * l.a2 + l.b2
                    else -> d * l.a3
                }
            }
        }
        // véhicule électrique : + 20 % sur le montant obtenu
        return if (energie == Energie.ELECTRIQUE) base * (1 + MAJORATION_ELECTRIQUE) else base
    }

    /**
     * Coût de revient moyen au km selon le kilométrage annuel déclaré.
     * Fonction « à expression » : `= …` remplace `{ return … }`.
     */
    fun coutParKm(type: TypeVehicule, cv: Int, kmAnnuels: Double, energie: Energie): Double =
        if (kmAnnuels <= 0) 0.0 else montantAnnuel(type, cv, kmAnnuels, energie) / kmAnnuels

    /** Intitulé exact du barème pour une puissance (affiché sur le tambour PUISSANCE FISCALE et dans le listing). */
    fun libelleCv(type: TypeVehicule, cv: Int): String = when (type) {
        TypeVehicule.VOITURE -> when {
            cv <= 3 -> "3 CV et moins"
            cv >= 7 -> "7 CV et plus"
            else -> "$cv CV" // "$cv" insère la valeur de la variable cv dans le texte
        }
        TypeVehicule.CYCLOMOTEUR -> "50 cm³ ou moins"
        TypeVehicule.MOTO -> when {
            cv <= 2 -> "1 ou 2 CV"
            cv <= 5 -> "3, 4 ou 5 CV"
            else -> "plus de 5 CV"
        }
    }
}
