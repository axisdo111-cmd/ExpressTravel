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

data class Estimation(
    val id: Long,
    val deplacement: Deplacement,
    val totalHt: Double,
    val totalTtc: Double,
)

/** Persistance locale simple (SharedPreferences + JSON), 100 % hors ligne. */
class Stockage(context: Context) {

    private val prefs = context.getSharedPreferences("express_travel", Context.MODE_PRIVATE)

    fun lireReglages(): Reglages =
        prefs.getString(K_REGLAGES, null)?.let { runCatching { reglagesDepuis(JSONObject(it)) }.getOrNull() } ?: Reglages()

    fun ecrireReglages(r: Reglages) = prefs.edit().putString(K_REGLAGES, versJson(r).toString()).apply()

    fun lireBrouillon(): Deplacement? =
        prefs.getString(K_BROUILLON, null)?.let { runCatching { deplacementDepuis(JSONObject(it)) }.getOrNull() }

    fun ecrireBrouillon(d: Deplacement) = prefs.edit().putString(K_BROUILLON, versJson(d).toString()).apply()

    fun lireHistorique(): List<Estimation> {
        val brut = prefs.getString(K_HISTORIQUE, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(brut)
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

    private companion object {
        const val K_REGLAGES = "reglages"
        const val K_BROUILLON = "brouillon"
        const val K_HISTORIQUE = "historique"

        inline fun <reified E : Enum<E>> JSONObject.enum(key: String, def: E): E =
            runCatching { enumValueOf<E>(getString(key)) }.getOrDefault(def)

        // Anciennes valeurs par défaut de la v1 (15 € / 80 €) → barème URSSAF
        fun migrerRepas(v: Double) = if (v == 15.0) BaremeUrssaf.REPAS else v
        fun migrerNuit(v: Double) = if (v == 80.0) BaremeUrssaf.NUIT_PROVINCE else v

        fun versJson(v: Vehicule) = JSONObject()
            .put("type", v.type.name)
            .put("cv", v.cv)
            .put("energie", v.energie.name)
            .put("kmAnnuels", v.kmAnnuels)
            .put("coutKmPerso", v.coutKmPerso ?: JSONObject.NULL)
            .put("surcoutPct", v.surcoutPct)

        /** Lit un véhicule ; accepte aussi l'ancien format (champs à plat dans les réglages). */
        fun vehiculeDepuis(o: JSONObject): Vehicule {
            val d = Vehicule()
            return Vehicule(
                type = o.enum(if (o.has("type")) "type" else "typeVehicule", d.type),
                cv = o.optInt("cv", d.cv),
                energie = o.enum("energie", d.energie),
                kmAnnuels = o.optDouble("kmAnnuels", d.kmAnnuels),
                coutKmPerso = if (!o.has("coutKmPerso") || o.isNull("coutKmPerso")) null else o.optDouble("coutKmPerso"),
                surcoutPct = o.optDouble("surcoutPct", o.optDouble("surcoutVehiculePct", d.surcoutPct)),
            )
        }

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
                peagesAller = o.optJSONArray("peagesAller")?.let { a -> List(a.length()) { a.getDouble(it) } }
                    ?.takeIf { it.isNotEmpty() } ?: listOf(o.optDouble("peageAller", 0.0)),
                parkingParJour = o.optDouble("parkingParJour", 0.0),
                nbSalaries = o.optInt("nbSalaries", 0),
                nbVehicules = o.optInt("nbVehicules", 1),
                majorationTempsPct = o.optDouble("majorationTempsPct", 0.0),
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
