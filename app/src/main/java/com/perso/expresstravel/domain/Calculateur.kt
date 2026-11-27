/*
 * ─────────────────────────────────────────────────────────────────────────────
 * Calculateur.kt — LE MOTEUR DE CALCUL (couche « domain »)
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   Transforme les réglages (Reglages) + la saisie (Deplacement) en résultat chiffré (Resultat).
 *   C'est la SEULE fonction qui calcule des montants : calculer(reglages, deplacement).
 *
 * MÉTHODE (dans l'ordre)
 *   1. nombre d'allers/retours et de nuits (selon l'option A, B ou C) ;
 *   2. coût du véhicule = km parcourus × coût au km ;
 *   3. temps de route (vous + salariés) × taux horaire × majoration ;
 *   4. péages, stationnement, repas, hébergement ;
 *   5. sous-total → + imprévus % → + frais de gestion % → arrondi au pas supérieur = HT ;
 *   6. TVA, TTC ; prix au km (option B) ; coût par jour (option C).
 *
 * DÉBOGAGE
 *   Un montant faux à l'écran ? Le recalculer à la main avec les étapes ci-dessus,
 *   ou écrire un test dans app/src/test/.../CalculateurTest.kt (exemples déjà présents).
 *   Ce fichier ne dépend pas d'Android : les tests tournent sans téléphone.
 * ─────────────────────────────────────────────────────────────────────────────
 */
package com.perso.expresstravel.domain

// `import` : rend utilisables des fonctions d'autres bibliothèques (ici les maths de Kotlin)
import kotlin.math.ceil // arrondi à l'entier supérieur : ceil(2.1) = 3.0
import kotlin.math.max  // le plus grand de deux nombres : max(0, 3) = 3

object Calculateur {

    /** Jours ouvrés par semaine, pour l'option C « retour chaque week-end ». */
    private const val JOURS_PAR_SEMAINE = 5

    /**
     * Nombre d'allers/retours à facturer.
     * Option C : chaque soir → 1 par jour ; chaque week-end → 1 par semaine entamée ; unique → 1.
     * Options A et B : toujours 1.
     */
    fun nbAllersRetours(d: Deplacement): Int = when (d.mode) {
        ModeCalcul.CHANTIER -> when (d.frequence) {
            Frequence.QUOTIDIEN -> max(d.jours, 1)
            // 12 jours / 5 = 2,4 → ceil → 3 semaines entamées → 3 A/R
            Frequence.HEBDOMADAIRE -> max(ceil(d.jours / JOURS_PAR_SEMAINE.toDouble()).toInt(), 1)
            Frequence.UNIQUE -> 1
        }
        else -> 1
    }

    /**
     * Nombre de nuits d'hébergement.
     * Option C : on dort sur place tous les jours sauf ceux où l'on rentre (1 retour = 1 nuit à la maison).
     * Options A et B : la valeur saisie.
     */
    fun nuits(d: Deplacement): Int = when (d.mode) {
        ModeCalcul.CHANTIER -> when (d.frequence) {
            Frequence.QUOTIDIEN -> 0
            else -> max(d.jours - nbAllersRetours(d), 0) // ex. 12 jours − 3 A/R = 9 nuits
        }
        else -> max(d.nuits, 0)
    }

    /**
     * Coût au km retenu pour un déplacement : coût du véhicule (barème ou propre coût)
     * majoré du surcoût charge / remorque de CE déplacement (ex. 10 % → × 1,10).
     */
    fun coutKmRetenu(v: Vehicule, d: Deplacement): Double = v.coutKmEffectif * (1 + max(d.surcoutPct, 0.0) / 100)

    /** LE calcul complet. `r` = réglages de l'entreprise, `d` = déplacement saisi. */
    fun calculer(r: Reglages, d: Deplacement): Resultat {
        // ── 1. Quantités de base ─────────────────────────────────────────────
        val nbAr = nbAllersRetours(d)
        val nuits = nuits(d)
        val jours = max(d.jours, 1)
        val vehicules = max(d.nbVehicules, 1)
        val personnes = 1 + max(d.nbSalaries, 0)                  // vous + vos salariés
        // (0 until n) = les entiers de 0 à n-1 ; map { } transforme chacun → liste des véhicules utilisés
        val parc = (0 until vehicules).map { r.vehicule(it) }
        val kmParVehicule = d.distanceAllerKm * 2 * nbAr          // aller + retour, × nombre d'A/R
        val kmTotal = kmParVehicule * vehicules
        val heuresRoute = d.dureeAllerMin / 60.0 * 2 * nbAr       // minutes → heures, aller + retour
        val coefTemps = 1 + d.majorationTempsPct / 100            // ex. 25 % → × 1,25

        // ── 2. Véhicule et temps de route ────────────────────────────────────
        // sumOf { } : additionne une valeur calculée pour chaque élément
        val vehicule = parc.sumOf { kmParVehicule * coutKmRetenu(it, d) }
        // coût moyen pondéré au km (affichage, forfait B)
        val coutKm = if (kmTotal > 0) vehicule / kmTotal else parc.map { coutKmRetenu(it, d) }.average()
        val tempsConducteur = heuresRoute * r.tauxHoraireConducteur * coefTemps
        val tempsSalaries = heuresRoute * r.tauxHoraireSalarie * max(d.nbSalaries, 0) * coefTemps
        // option B avec le bouton « Temps / km » sur NON : le temps de route n'est pas compté
        val compterTemps = d.mode != ModeCalcul.KILOMETRIQUE || d.tempsDansPrixKm

        // ── 3. Frais annexes ─────────────────────────────────────────────────
        val peagesParVehicule = (0 until vehicules).map { d.peage(it) }
        val peages = peagesParVehicule.sum() * 2 * nbAr           // péage aller × 2 (retour) × nb A/R
        val parking = d.parkingParJour * jours * vehicules
        val repas = d.repasParJour * d.prixRepas * jours * personnes
        val hebergement = nuits * d.prixNuit * personnes

        // ── 4. Lignes du détail (affichées dans le listing) ──────────────────
        // buildList { add(…) } : construit une liste en ajoutant les éléments un par un
        val lignes = buildList {
            // forEachIndexed { i, v -> } : parcourt la liste avec l'index i et l'élément v
            parc.forEachIndexed { i, v ->
                add(
                    LigneCout(
                        if (parc.size == 1) "Véhicule" else "Véhicule ${i + 1}",
                        "${v.resume} · ${fmtNb(kmParVehicule)} km × ${fmtEuro(coutKmRetenu(v, d), 3)}",
                        kmParVehicule * coutKmRetenu(v, d),
                    )
                )
            }
            // une ligne n'est ajoutée que si son montant est utile (> 0)
            if (compterTemps && tempsConducteur > 0)
                add(LigneCout("Temps de route", "${fmtHeures(heuresRoute)} × ${fmtEuro(r.tauxHoraireConducteur)}/h", tempsConducteur))
            if (compterTemps && tempsSalaries > 0)
                add(LigneCout("Salarié(s) accompagnant(s)", "${d.nbSalaries} × ${fmtHeures(heuresRoute)} × ${fmtEuro(r.tauxHoraireSalarie)}/h", tempsSalaries))
            if (peages > 0) {
                val detail = if (vehicules == 1) "${2 * nbAr} passage(s) × ${fmtEuro(d.peage(0))}"
                // joinToString(" + ") : assemble la liste en un seul texte séparé par « + »
                else "${2 * nbAr} passage(s) × (" + peagesParVehicule.joinToString(" + ") { fmtEuro(it) } + ")"
                add(LigneCout("Péages", detail, peages))
            }
            if (parking > 0) add(LigneCout("Stationnement", "$jours j × $vehicules véh.", parking))
            if (repas > 0) add(LigneCout("Repas", "$personnes pers. × ${d.repasParJour}/j × $jours j", repas))
            if (hebergement > 0) add(LigneCout("Hébergement", "$personnes pers. × $nuits nuit(s)", hebergement))
        }

        // ── 5. Totaux ────────────────────────────────────────────────────────
        val sousTotal = lignes.sumOf { it.montant }
        val imprevus = sousTotal * r.imprevusPct / 100
        val marge = (sousTotal + imprevus) * r.margePct / 100     // frais de gestion, appliqués après imprévus
        val brut = sousTotal + imprevus + marge
        val totalHt = arrondirSup(brut, r.arrondi.pas)
        val tva = totalHt * d.tvaPct / 100

        // ── 6. Indicateurs des options B et C ────────────────────────────────
        val coef = (1 + r.imprevusPct / 100) * (1 + r.margePct / 100)
        // `if … else null` : le prix au km n'existe qu'en option B (sinon null = « pas de valeur »)
        val prixKmHt = if (d.mode == ModeCalcul.KILOMETRIQUE && kmTotal > 0) {
            val base = vehicule + if (d.tempsDansPrixKm) tempsConducteur + tempsSalaries else 0.0
            base * coef / kmTotal
        } else null

        // Arguments NOMMÉS (lignes = …) : plus lisible et sans risque d'inverser deux valeurs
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

    /**
     * Arrondi au pas supérieur (avec tolérance pour les erreurs de flottants).
     * Ex. : 121,00 au pas de 5 → 125 ; 120,00 reste 120.
     * Le « - 1e-9 » évite qu'un 119,9999999999 (erreur d'arrondi des nombres à virgule) devienne 125.
     */
    fun arrondirSup(montant: Double, pas: Double): Double {
        if (montant <= 0) return 0.0 // évite aussi le « -0,0 » de ceil()
        if (pas <= 0) return Math.round(montant * 100) / 100.0 // sans arrondi : au centime
        return ceil(montant / pas - 1e-9) * pas
    }
}
