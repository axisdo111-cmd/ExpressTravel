/*
 * ─────────────────────────────────────────────────────────────────────────────
 * Stockage.kt — LA MÉMOIRE DU TÉLÉPHONE (couche « data »)
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   Enregistre et relit sur le téléphone :
 *   - les réglages (véhicule, taux horaires, valeurs par défaut…) ;
 *   - le « brouillon » : la saisie en cours, retrouvée à la réouverture de l'app ;
 *   - l'historique : les estimations enregistrées (onglet ARCHIVES).
 *
 * MÉTHODE
 *   SharedPreferences = petit fichier clé → texte, privé à l'application (outil standard d'Android).
 *   Chaque objet Kotlin est converti en JSON (format texte structuré : {"cle": valeur, …})
 *   avec org.json, fourni par Android. Aucune donnée ne quitte le téléphone.
 *
 *   Lecture tolérante : runCatching { … } attrape toute erreur (fichier abîmé, ancien format)
 *   et renvoie une valeur par défaut au lieu de faire planter l'application.
 *
 * DÉBOGAGE
 *   Un nouveau champ dans Reglages ou Deplacement ? L'ajouter ICI dans versJson(…) ET dans
 *   …Depuis(…), sinon il ne sera pas sauvegardé. Données visibles dans Android Studio :
 *   Device Explorer → /data/data/com.perso.expresstravel/shared_prefs/express_travel.xml
 * ─────────────────────────────────────────────────────────────────────────────
 */
package com.perso.expresstravel.data

import android.content.Context
import com.perso.expresstravel.domain.BaremeUrssaf
import com.perso.expresstravel.domain.Deplacement
import com.perso.expresstravel.domain.Frequence
import com.perso.expresstravel.domain.ModeCalcul
import com.perso.expresstravel.domain.Reglages
import com.perso.expresstravel.domain.Vehicule
import org.json.JSONArray
import org.json.JSONObject

/**
 * Une estimation archivée.
 * `id` = date et heure d'enregistrement en millisecondes (sert aussi d'identifiant unique).
 */
data class Estimation(
    val id: Long,
    val deplacement: Deplacement,
    val totalHt: Double,
    val totalTtc: Double,
)

/**
 * Persistance locale simple (SharedPreferences + JSON), 100 % hors ligne.
 * `context` : accès aux services d'Android (ici, au stockage privé de l'application).
 */
class Stockage(context: Context) {

    /** Le fichier de préférences « express_travel », lisible uniquement par cette application. */
    private val prefs = context.getSharedPreferences("express_travel", Context.MODE_PRIVATE)

    /**
     * Relit les réglages. Lecture en chaîne :
     *  getString(…)  → texte JSON ou null s'il n'existe pas encore ;
     *  ?.let { … }   → ne continue que si le texte existe ;
     *  runCatching   → en cas d'erreur, getOrNull() donne null ;
     *  ?: Reglages() → dans tous les cas d'échec : réglages par défaut.
     */
    fun lireReglages(): Reglages =
        prefs.getString(K_REGLAGES, null)?.let { runCatching { reglagesDepuis(JSONObject(it)) }.getOrNull() } ?: Reglages()

    /** Enregistre les réglages. edit() … apply() = écriture en arrière-plan, sans bloquer l'écran. */
    fun ecrireReglages(r: Reglages) = prefs.edit().putString(K_REGLAGES, versJson(r).toString()).apply()

    /** Relit la saisie en cours (null s'il n'y en a pas : le type de retour `Deplacement?` l'autorise). */
    fun lireBrouillon(): Deplacement? =
        prefs.getString(K_BROUILLON, null)?.let { runCatching {
            val o = JSONObject(it)
            val d = deplacementDepuis(o)
            // Migration : le surcoût charge / remorque était autrefois réglé sur le véhicule (réglages).
            // Un brouillon de cette époque n'a pas de "surcoutPct" : il reprend celui de l'ancien véhicule.
            if (o.has("surcoutPct")) d else d.copy(surcoutPct = ancienSurcoutVehicule())
        }.getOrNull() }

    /** Surcoût de l'ancien format (dans le véhicule n° 1 des réglages enregistrés) ; 0 s'il n'existe pas. */
    private fun ancienSurcoutVehicule(): Double = runCatching {
        val o = JSONObject(prefs.getString(K_REGLAGES, null) ?: return 0.0)
        val v = o.optJSONArray("vehicules")?.optJSONObject(0) ?: o // ancien format : champs à plat
        v.optDouble("surcoutPct", v.optDouble("surcoutVehiculePct", 0.0))
    }.getOrDefault(0.0)

    fun ecrireBrouillon(d: Deplacement) = prefs.edit().putString(K_BROUILLON, versJson(d).toString()).apply()

    /** Relit les archives. Une estimation illisible est ignorée sans faire perdre les autres. */
    fun lireHistorique(): List<Estimation> {
        // `?: return emptyList()` : sortie immédiate si rien n'est enregistré
        val brut = prefs.getString(K_HISTORIQUE, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(brut) // un tableau JSON : [ {…}, {…} ]
            // mapNotNull : transforme chaque élément et jette ceux qui donnent null (illisibles)
            (0 until arr.length()).mapNotNull { i ->
                runCatching {
                    val o = arr.getJSONObject(i)
                    Estimation(
                        id = o.getLong("id"),
                        deplacement = deplacementDepuis(o.getJSONObject("deplacement")),
                        totalHt = o.getDouble("totalHt"),
                        totalTtc = o.getDouble("totalTtc"),
                    )
                }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }

    /** Réécrit toute la liste des archives. */
    fun ecrireHistorique(liste: List<Estimation>) {
        val arr = JSONArray()
        liste.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("deplacement", versJson(it.deplacement))
                    .put("totalHt", it.totalHt)
                    .put("totalTtc", it.totalTtc)
            )
        }
        prefs.edit().putString(K_HISTORIQUE, arr.toString()).apply()
    }

    /**
     * `companion object` : ce qui appartient à la CLASSE et non à un objet précis
     * (équivalent des « static » en Java). Ici : les clés et les conversions JSON.
     */
    private companion object {
        // Noms des entrées dans le fichier de préférences
        const val K_REGLAGES = "reglages"
        const val K_BROUILLON = "brouillon"
        const val K_HISTORIQUE = "historique"

        /**
         * Lit une valeur d'énumération enregistrée sous forme de texte (ex. "VOITURE").
         * Fonction d'EXTENSION : on l'appelle comme si elle faisait partie de JSONObject → o.enum("type", …).
         * `inline` + `reified E` : le type E (TypeVehicule, Energie…) reste connu à l'exécution,
         * ce qui permet enumValueOf<E>(…). Valeur inconnue → `def` (valeur par défaut).
         */
        inline fun <reified E : Enum<E>> JSONObject.enum(key: String, def: E): E =
            runCatching { enumValueOf<E>(getString(key)) }.getOrDefault(def)

        // ── Migrations : adapter les données des anciennes versions de l'application ──
        // Anciennes valeurs par défaut de la v1 (15 € / 80 €) → barème URSSAF
        fun migrerRepas(v: Double) = if (v == 15.0) BaremeUrssaf.REPAS else v
        fun migrerNuit(v: Double) = if (v == 80.0) BaremeUrssaf.NUIT_PROVINCE else v

        // ── Véhicule ↔ JSON ──
        // `.name` d'une énumération = son nom en texte (ex. "THERMIQUE")
        fun versJson(v: Vehicule) = JSONObject()
            .put("type", v.type.name)
            .put("cv", v.cv)
            .put("energie", v.energie.name)
            .put("kmAnnuels", v.kmAnnuels)
            .put("coutKmPerso", v.coutKmPerso ?: JSONObject.NULL) // null Kotlin → null JSON

        /** Lit un véhicule ; accepte aussi l'ancien format (champs à plat dans les réglages). */
        fun vehiculeDepuis(o: JSONObject): Vehicule {
            val d = Vehicule() // valeurs par défaut, utilisées pour tout champ absent
            return Vehicule(
                type = o.enum(if (o.has("type")) "type" else "typeVehicule", d.type),
                cv = o.optInt("cv", d.cv), // optInt(clé, défaut) : ne plante pas si la clé manque
                energie = o.enum("energie", d.energie),
                kmAnnuels = o.optDouble("kmAnnuels", d.kmAnnuels),
                coutKmPerso = if (!o.has("coutKmPerso") || o.isNull("coutKmPerso")) null else o.optDouble("coutKmPerso"),
                // (l'ancien "surcoutPct" du véhicule est repris dans le brouillon : voir lireBrouillon)
            )
        }

        // ── Réglages ↔ JSON ──
        fun versJson(r: Reglages) = JSONObject()
            .put("vehicules", JSONArray().apply { r.vehicules.forEach { put(versJson(it)) } })
            .put("tauxHoraireConducteur", r.tauxHoraireConducteur)
            .put("tauxHoraireSalarie", r.tauxHoraireSalarie)
            .put("prixRepas", r.prixRepas)
            .put("prixNuit", r.prixNuit)
            .put("imprevusPct", r.imprevusPct)
            .put("margePct", r.margePct)
            .put("arrondi", r.arrondi.name)
            .put("tvaPct", r.tvaPct)

        fun reglagesDepuis(o: JSONObject): Reglages {
            val d = Reglages()
            val arr = o.optJSONArray("vehicules")
            val parc = if (arr != null && arr.length() > 0) {
                (0 until arr.length()).map { vehiculeDepuis(arr.getJSONObject(it)) }
            } else {
                listOf(vehiculeDepuis(o)) // ancien format : un seul véhicule
            }
            return Reglages(
                vehicules = parc,
                tauxHoraireConducteur = o.optDouble("tauxHoraireConducteur", d.tauxHoraireConducteur),
                tauxHoraireSalarie = o.optDouble("tauxHoraireSalarie", d.tauxHoraireSalarie),
                prixRepas = migrerRepas(o.optDouble("prixRepas", d.prixRepas)),
                prixNuit = migrerNuit(o.optDouble("prixNuit", d.prixNuit)),
                imprevusPct = o.optDouble("imprevusPct", d.imprevusPct),
                margePct = o.optDouble("margePct", d.margePct),
                arrondi = o.enum("arrondi", d.arrondi),
                tvaPct = o.optDouble("tvaPct", d.tvaPct),
            )
        }

        // ── Déplacement ↔ JSON ──
        fun versJson(d: Deplacement) = JSONObject()
            .put("mode", d.mode.name)
            .put("libelle", d.libelle)
            .put("distanceAllerKm", d.distanceAllerKm)
            .put("dureeAllerMin", d.dureeAllerMin)
            .put("peagesAller", JSONArray().apply { d.peagesAller.forEach { put(it) } })
            .put("parkingParJour", d.parkingParJour)
            .put("nbSalaries", d.nbSalaries)
            .put("nbVehicules", d.nbVehicules)
            .put("majorationTempsPct", d.majorationTempsPct)
            .put("surcoutPct", d.surcoutPct)
            .put("jours", d.jours)
            .put("repasParJour", d.repasParJour)
            .put("prixRepas", d.prixRepas)
            .put("nuits", d.nuits)
            .put("prixNuit", d.prixNuit)
            .put("frequence", d.frequence.name)
            .put("tempsDansPrixKm", d.tempsDansPrixKm)
            .put("tvaPct", d.tvaPct)

        fun deplacementDepuis(o: JSONObject): Deplacement {
            val d = Deplacement()
            return Deplacement(
                mode = o.enum("mode", ModeCalcul.ALLER_RETOUR),
                libelle = o.optString("libelle", ""),
                distanceAllerKm = o.optDouble("distanceAllerKm", 0.0),
                dureeAllerMin = o.optDouble("dureeAllerMin", 0.0),
                // nouveau format : tableau "peagesAller" ; ancien format : nombre "peageAller"
                peagesAller = o.optJSONArray("peagesAller")?.let { a -> List(a.length()) { a.getDouble(it) } }
                    ?.takeIf { it.isNotEmpty() } ?: listOf(o.optDouble("peageAller", 0.0)),
                parkingParJour = o.optDouble("parkingParJour", 0.0),
                nbSalaries = o.optInt("nbSalaries", 0),
                nbVehicules = o.optInt("nbVehicules", 1),
                majorationTempsPct = o.optDouble("majorationTempsPct", 0.0),
                surcoutPct = o.optDouble("surcoutPct", 0.0),
                jours = o.optInt("jours", 1),
                repasParJour = o.optInt("repasParJour", 0),
                prixRepas = migrerRepas(o.optDouble("prixRepas", d.prixRepas)),
                nuits = o.optInt("nuits", 0),
                prixNuit = migrerNuit(o.optDouble("prixNuit", d.prixNuit)),
                frequence = o.enum("frequence", Frequence.HEBDOMADAIRE),
                tempsDansPrixKm = o.optBoolean("tempsDansPrixKm", true),
                tvaPct = o.optDouble("tvaPct", 0.0),
            )
        }
    }
}
