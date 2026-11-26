package com.perso.expresstravel.domain

enum class TypeVehicule(val libelle: String) {
    VOITURE("Voiture"),
    MOTO("Moto"),
    CYCLOMOTEUR("Cyclo"),
    ;

    /** Puissances proposées (une seule valeur pour les cyclomoteurs ≤ 50 cm³). */
    val choixCv: List<Int>
        get() = when (this) {
            VOITURE -> listOf(3, 4, 5, 6, 7)
            MOTO -> listOf(2, 5, 6)
            CYCLOMOTEUR -> listOf(1)
        }
}

enum class Energie(val libelle: String) { THERMIQUE("Thermique"), ELECTRIQUE("Électrique") }

enum class ModeCalcul(val court: String, val onglet: String, val libelle: String) {
    ALLER_RETOUR("A", "A/R", "Forfait aller/retour"),
    KILOMETRIQUE("B", "Km", "Forfait kilométrique"),
    CHANTIER("C", "Chantier", "Lissage chantier long"),
}

enum class Frequence(val libelle: String) {
    QUOTIDIEN("Retour chaque soir"),
    HEBDOMADAIRE("Retour chaque week-end"),
    UNIQUE("Un seul aller/retour"),
}

enum class Arrondi(val pas: Double, val libelle: String) {
    AUCUN(0.0, "Aucun"),
    EURO(1.0, "1 €"),
    CINQ(5.0, "5 €"),
    DIX(10.0, "10 €"),
}

/** Taux de TVA courants pour un artisan / auto-entrepreneur. */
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
 */
object BaremeUrssaf {
    const val LIBELLE = "Barème URSSAF 2026 – grand déplacement"
    const val REPAS = 21.40
    const val NUIT_PROVINCE = 56.80
    const val NUIT_PARIS = 76.60
}

/** Zone d'hébergement (forfait URSSAF logement + petit-déjeuner). */
enum class ZoneHebergement(val prix: Double, val libelle: String) {
    PROVINCE(BaremeUrssaf.NUIT_PROVINCE, "PROVINCE · 56,80"),
    PARIS(BaremeUrssaf.NUIT_PARIS, "PARIS 92-93-94 · 76,60"),
}

/** Un véhicule du parc, avec son propre coût de revient. */
data class Vehicule(
    val type: TypeVehicule = TypeVehicule.VOITURE,
    val cv: Int = 5,
    val energie: Energie = Energie.THERMIQUE,
    val kmAnnuels: Double = 15_000.0,
    /** Coût au km personnel ; null = barème fiscal. */
    val coutKmPerso: Double? = null,
    /** Surcoût utilitaire chargé / remorque, en %. */
    val surcoutPct: Double = 0.0,
) {
    val coutKmBareme: Double
        get() = BaremeKilometrique.coutParKm(type, cv, kmAnnuels, energie)

    val coutKmEffectif: Double
        get() = (coutKmPerso ?: coutKmBareme) * (1 + surcoutPct / 100)

    val resume: String
        get() = "${type.libelle} ${BaremeKilometrique.libelleCv(type, cv)}" +
            if (energie == Energie.ELECTRIQUE) " électrique" else ""
}

/** Paramètres permanents de l'entreprise (onglet Réglages). */
data class Reglages(
    /** Parc de véhicules : le n° 1 est le véhicule principal. Jamais vide. */
    val vehicules: List<Vehicule> = listOf(Vehicule()),
    val tauxHoraireConducteur: Double = 35.0,
    val tauxHoraireSalarie: Double = 30.0,
    val prixRepas: Double = BaremeUrssaf.REPAS,
    val prixNuit: Double = BaremeUrssaf.NUIT_PROVINCE,
    val imprevusPct: Double = 0.0,
    val margePct: Double = 0.0,
    val arrondi: Arrondi = Arrondi.EURO,
    val tvaPct: Double = 0.0,
) {
    /** Véhicule n° i (à partir de 0) ; au-delà du parc, copie du dernier. */
    fun vehicule(i: Int): Vehicule = vehicules.getOrElse(i) { vehicules.lastOrNull() ?: Vehicule() }

    /** Remplace le véhicule n° i, en agrandissant le parc si besoin. */
    fun avecVehicule(i: Int, v: Vehicule): Reglages {
        val liste = completerParc(i + 1).vehicules.toMutableList()
        liste[i] = v
        return copy(vehicules = liste)
    }

    /** Garantit au moins n véhicules (les nouveaux copient le dernier). */
    fun completerParc(n: Int): Reglages =
        if (vehicules.size >= n) this else copy(vehicules = vehicules + List(n - vehicules.size) { vehicule(vehicules.size - 1) })
}

/** Données d'un déplacement saisi (onglet Estimation). */
data class Deplacement(
    val mode: ModeCalcul = ModeCalcul.ALLER_RETOUR,
    val libelle: String = "",
    val distanceAllerKm: Double = 0.0,
    val dureeAllerMin: Double = 0.0,
    /** Péage aller de chaque véhicule (classe différente possible) ; au-delà, copie du dernier. */
    val peagesAller: List<Double> = listOf(0.0),
    val parkingParJour: Double = 0.0,
    val nbSalaries: Int = 0,
    val nbVehicules: Int = 1,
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
    fun peage(i: Int): Double = peagesAller.getOrElse(i) { peagesAller.lastOrNull() ?: 0.0 }

    fun avecPeage(i: Int, v: Double): Deplacement {
        val liste = MutableList(maxOf(peagesAller.size, i + 1)) { peage(it) }
        liste[i] = v
        return copy(peagesAller = liste)
    }
}

data class LigneCout(val libelle: String, val detail: String, val montant: Double)

data class Resultat(
    val lignes: List<LigneCout>,
    val sousTotal: Double,
    val imprevus: Double,
    val marge: Double,
    val arrondi: Double,
    val totalHt: Double,
    val tva: Double,
    val totalTtc: Double,
    val kmTotal: Double,
    val heuresRoute: Double,
    val nbAllersRetours: Int,
    val nuits: Int,
    val coutKm: Double,
    /** Mode B : prix au km HT à porter sur le devis. */
    val prixKmHt: Double?,
    /** Mode C : coût HT lissé par jour de chantier. */
    val parJourHt: Double?,
)
