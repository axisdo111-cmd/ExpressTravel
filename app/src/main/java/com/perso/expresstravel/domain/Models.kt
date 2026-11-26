/*
 * ─────────────────────────────────────────────────────────────────────────────
 * Models.kt — LES DONNÉES de l'application (couche « domain »)
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   Décrit toutes les informations manipulées par Express Travel :
 *   - les listes de choix fixes (énumérations : type de véhicule, option A/B/C, TVA…) ;
 *   - les réglages permanents de l'entreprise (Reglages, Vehicule) ;
 *   - la saisie d'un déplacement (Deplacement) ;
 *   - le résultat d'un calcul (Resultat, LigneCout).
 *
 * MÉTHODE
 *   Uniquement des « data class » et des « enum class » Kotlin : des boîtes à données
 *   IMMUABLES (val). Pour modifier une valeur, on crée une copie : `reglages.copy(prixRepas = 20.0)`.
 *   Ce fichier ne dépend pas d'Android : il est testable seul (voir app/src/test).
 *
 * DÉBOGAGE
 *   Une valeur par défaut étrange ? Elle est déclarée ici (ex. `kmAnnuels = 15_000.0`).
 *   Un forfait URSSAF à mettre à jour ? → objet BaremeUrssaf.
 * ─────────────────────────────────────────────────────────────────────────────
 */
package com.perso.expresstravel.domain

/**
 * Type de véhicule du barème fiscal.
 * Une `enum class` = une liste FERMÉE de valeurs possibles ; chacune porte ici un libellé.
 */
enum class TypeVehicule(val libelle: String) {
    VOITURE("Voiture"),
    MOTO("Moto"),
    CYCLOMOTEUR("Cyclo"),
    ; // le « ; » sépare la liste des valeurs du code qui suit (obligatoire quand il y a du code après)

    /**
     * Puissances proposées (une seule valeur pour les cyclomoteurs ≤ 50 cm³).
     * `get() =` : propriété CALCULÉE à chaque lecture (rien n'est stocké).
     * `when (this)` : l'équivalent Kotlin d'un « switch », qui oblige à traiter tous les cas.
     */
    val choixCv: List<Int>
        get() = when (this) {
            VOITURE -> listOf(3, 4, 5, 6, 7) // 3 = « 3 CV et moins », 7 = « 7 CV et plus »
            MOTO -> listOf(2, 5, 6)          // 2 = « 1 ou 2 CV », 5 = « 3, 4 ou 5 CV », 6 = « plus de 5 CV »
            CYCLOMOTEUR -> listOf(1)         // pas de CV : une seule ligne au barème
        }
}

/** Énergie : le barème ne distingue que thermique (essence, diesel, GPL, hybride) et électrique (+20 %). */
enum class Energie(val libelle: String) { THERMIQUE("Thermique"), ELECTRIQUE("Électrique") }

/** Les 3 options de calcul : `court` = lettre affichée, `onglet` = texte de la touche, `libelle` = nom complet. */
enum class ModeCalcul(val court: String, val onglet: String, val libelle: String) {
    ALLER_RETOUR("A", "A/R", "Forfait aller/retour"),
    KILOMETRIQUE("B", "Km", "Forfait kilométrique"),
    CHANTIER("C", "Chantier", "Lissage chantier long"),
}

/** Option C : rythme des retours au domicile pendant un chantier long. */
enum class Frequence(val libelle: String) {
    QUOTIDIEN("Retour chaque soir"),
    HEBDOMADAIRE("Retour chaque week-end"),
    UNIQUE("Un seul aller/retour"),
}

/** Arrondi du total HT au pas supérieur (`pas` en euros ; 0 = pas d'arrondi). */
enum class Arrondi(val pas: Double, val libelle: String) {
    AUCUN(0.0, "Aucun"),
    EURO(1.0, "1 €"),
    CINQ(5.0, "5 €"),
    DIX(10.0, "10 €"),
}

/** Taux de TVA courants pour un artisan / auto-entrepreneur (`detail` = explication affichée sous le tambour). */
enum class TauxTva(val taux: Double, val libelle: String, val detail: String) {
    FRANCHISE(0.0, "0 % FRANCHISE", "Franchise en base – TVA non applicable, art. 293 B du CGI"),
    REDUIT(5.5, "5,5 % ÉNERGIE", "Rénovation énergétique (logement de plus de 2 ans)"),
    DOM(8.5, "8,5 % DOM", "Taux normal Guadeloupe, Martinique, La Réunion"),
    INTERMEDIAIRE(10.0, "10 % RÉNOVATION", "Rénovation / amélioration (logement de plus de 2 ans)"),
    NORMAL(20.0, "20 % NEUF", "Neuf, locaux professionnels, autres prestations"),
}

/**
 * Forfaits URSSAF « grand déplacement » (3 premiers mois), utilisés comme valeurs par défaut.
 * Les impôts ne fixent pas de montant pour les repas et l'hébergement d'un déplacement.
 *
 * `object` = un objet UNIQUE (singleton) : pas besoin de le créer, on écrit directement BaremeUrssaf.REPAS.
 * `const val` = constante connue dès la compilation.
 */
object BaremeUrssaf {
    const val LIBELLE = "Barème URSSAF 2026 – grand déplacement"
    const val REPAS = 21.40
    const val NUIT_PROVINCE = 56.80
    const val NUIT_PARIS = 76.60
}

/** Zone d'hébergement (forfait URSSAF logement + petit-déjeuner) proposée sur le tambour « Forfait nuit ». */
enum class ZoneHebergement(val prix: Double, val libelle: String) {
    PROVINCE(BaremeUrssaf.NUIT_PROVINCE, "PROVINCE · 56,80"),
    PARIS(BaremeUrssaf.NUIT_PARIS, "PARIS 92-93-94 · 76,60"),
}

/**
 * Le véhicule de l'entreprise, avec son propre coût de revient.
 *
 * `data class` : Kotlin génère automatiquement equals(), toString() et copy().
 * Chaque paramètre a une valeur par défaut : `Vehicule()` crée une voiture 5 CV thermique, 15 000 km/an.
 */
data class Vehicule(
    val type: TypeVehicule = TypeVehicule.VOITURE,
    val cv: Int = 5,
    val energie: Energie = Energie.THERMIQUE,
    val kmAnnuels: Double = 15_000.0, // le « _ » ne sert qu'à la lisibilité (15 000)
    /** Coût au km personnel ; null = barème fiscal. Le « ? » de `Double?` autorise la valeur null. */
    val coutKmPerso: Double? = null,
    /** Surcoût utilitaire chargé / remorque, en %. */
    val surcoutPct: Double = 0.0,
) {
    /** Coût au km selon le barème des impôts (calculé à chaque lecture). */
    val coutKmBareme: Double
        get() = BaremeKilometrique.coutParKm(type, cv, kmAnnuels, energie)

    /**
     * Coût au km réellement utilisé dans les calculs.
     * `a ?: b` (opérateur « Elvis ») : prend `a` s'il n'est pas null, sinon `b`.
     * → coût personnel s'il existe, sinon barème ; puis majoration du surcoût (ex. 10 % → × 1,10).
     */
    val coutKmEffectif: Double
        get() = (coutKmPerso ?: coutKmBareme) * (1 + surcoutPct / 100)

    /** Texte court pour le listing, ex. « Voiture 5 CV » ou « Moto plus de 5 CV électrique ». */
    val resume: String
        get() = "${type.libelle} ${BaremeKilometrique.libelleCv(type, cv)}" + // "${…}" insère une valeur dans le texte
            if (energie == Energie.ELECTRIQUE) " électrique" else ""         // en Kotlin, `if` renvoie une valeur
}

/**
 * Paramètres permanents de l'entreprise (onglet Réglages), enregistrés sur le téléphone.
 * L'application n'utilise que le véhicule n° 1 ; la liste est conservée pour la compatibilité des données.
 */
data class Reglages(
    /** Liste des véhicules : le n° 1 (index 0) est le véhicule utilisé. Jamais vide. */
    val vehicules: List<Vehicule> = listOf(Vehicule()),
    val tauxHoraireConducteur: Double = 35.0, // €/h facturé pour votre temps de route
    val tauxHoraireSalarie: Double = 30.0,    // €/h facturé pour un salarié
    val prixRepas: Double = BaremeUrssaf.REPAS,          // valeur proposée à chaque nouvelle estimation
    val prixNuit: Double = BaremeUrssaf.NUIT_PROVINCE,   // idem
    val imprevusPct: Double = 0.0,
    val margePct: Double = 0.0,               // « frais de gestion » dans l'interface
    val arrondi: Arrondi = Arrondi.EURO,
    val tvaPct: Double = 0.0,                 // TVA proposée par défaut
) {
    /**
     * Véhicule n° i (à partir de 0) ; au-delà de la liste, copie du dernier.
     * `getOrElse(i) { … }` : élément i s'il existe, sinon le résultat du bloc { … }.
     */
    fun vehicule(i: Int): Vehicule = vehicules.getOrElse(i) { vehicules.lastOrNull() ?: Vehicule() }

    /** Renvoie de NOUVEAUX réglages où le véhicule n° i est remplacé par `v` (l'original n'est pas modifié). */
    fun avecVehicule(i: Int, v: Vehicule): Reglages {
        val liste = completerParc(i + 1).vehicules.toMutableList() // copie modifiable de la liste
        liste[i] = v
        return copy(vehicules = liste)
    }

    /** Garantit au moins n véhicules (les nouveaux copient le dernier). */
    fun completerParc(n: Int): Reglages =
        if (vehicules.size >= n) this else copy(vehicules = vehicules + List(n - vehicules.size) { vehicule(vehicules.size - 1) })
}

/**
 * Données d'un déplacement saisi dans l'onglet Estimation.
 * Chaque tambour de l'écran modifie un de ces champs (via copy()).
 */
data class Deplacement(
    val mode: ModeCalcul = ModeCalcul.ALLER_RETOUR,
    val libelle: String = "",            // nom du client / chantier (ruban Dymo)
    val distanceAllerKm: Double = 0.0,
    val dureeAllerMin: Double = 0.0,     // temps de trajet aller, en minutes
    /** Péage aller (liste conservée pour la compatibilité ; l'application utilise le premier). */
    val peagesAller: List<Double> = listOf(0.0),
    val parkingParJour: Double = 0.0,
    val nbSalaries: Int = 0,
    val nbVehicules: Int = 1,            // toujours 1 dans l'application actuelle
    val majorationTempsPct: Double = 0.0,
    /** Jours sur place (A, B) ou durée du chantier en jours ouvrés (C). */
    val jours: Int = 1,
    val repasParJour: Int = 0,
    val prixRepas: Double = BaremeUrssaf.REPAS,
    /** Nuitées saisies (A, B). En mode C elles sont calculées. */
    val nuits: Int = 0,
    val prixNuit: Double = BaremeUrssaf.NUIT_PROVINCE,
    val frequence: Frequence = Frequence.HEBDOMADAIRE,
    /** Mode B : intègre le temps de route dans le prix au km. */
    val tempsDansPrixKm: Boolean = true,
    val tvaPct: Double = 0.0,
) {
    /** Péage aller du véhicule n° i (le dernier connu si la liste est plus courte). */
    fun peage(i: Int): Double = peagesAller.getOrElse(i) { peagesAller.lastOrNull() ?: 0.0 }

    /** Copie du déplacement avec le péage n° i remplacé par `v`. */
    fun avecPeage(i: Int, v: Double): Deplacement {
        // MutableList(taille) { index -> valeur } : crée une liste en calculant chaque élément
        val liste = MutableList(maxOf(peagesAller.size, i + 1)) { peage(it) } // `it` = l'index courant
        liste[i] = v
        return copy(peagesAller = liste)
    }
}

/** Une ligne du détail : ex. libelle = « Péages », detail = « 2 passage(s) × 10,00 € », montant = 20.0. */
data class LigneCout(val libelle: String, val detail: String, val montant: Double)

/** Tout ce que produit Calculateur.calculer() : affiché dans le listing et le compteur TOTAL. */
data class Resultat(
    val lignes: List<LigneCout>,   // détail ligne par ligne
    val sousTotal: Double,         // somme des lignes
    val imprevus: Double,
    val marge: Double,             // frais de gestion
    val arrondi: Double,           // écart ajouté par l'arrondi au pas supérieur
    val totalHt: Double,
    val tva: Double,
    val totalTtc: Double,
    val kmTotal: Double,
    val heuresRoute: Double,
    val nbAllersRetours: Int,
    val nuits: Int,
    val coutKm: Double,            // coût moyen du véhicule au km
    /** Mode B : prix au km HT à porter sur le devis (null dans les autres modes). */
    val prixKmHt: Double?,
    /** Mode C : coût HT lissé par jour de chantier (null dans les autres modes). */
    val parJourHt: Double?,
)
