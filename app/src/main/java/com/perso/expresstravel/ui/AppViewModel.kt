/*
 * ─────────────────────────────────────────────────────────────────────────────
 * AppViewModel.kt — L'ÉTAT DE L'APPLICATION (couche « ui », patron MVVM)
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   Garde en mémoire ce que l'écran affiche (réglages, saisie, archives, résultat)
 *   et regroupe toutes les ACTIONS possibles (modifier, enregistrer, recharger, supprimer).
 *   Les écrans ne modifient jamais les données eux-mêmes : ils appellent ces fonctions.
 *
 * MÉTHODE
 *   - ViewModel : objet Android qui SURVIT à la rotation de l'écran (l'activité, elle, est recréée).
 *   - mutableStateOf : valeur « observée » par Compose ; quand elle change, les écrans qui
 *     la lisent sont automatiquement redessinés (« recomposition »).
 *   - derivedStateOf : le résultat est recalculé seulement quand reglages ou deplacement changent.
 *   - Chaque modification est aussitôt enregistrée par Stockage (rien n'est perdu si l'app est fermée).
 *
 *   Flux : tambour tourné → majDeplacement { copy(…) } → deplacement change → resultat recalculé
 *          → listing et compteur TOTAL redessinés.
 *
 * DÉBOGAGE
 *   Une action qui « ne fait rien » ? Vérifier qu'elle passe bien par une de ces fonctions.
 * ─────────────────────────────────────────────────────────────────────────────
 */
package com.perso.expresstravel.ui

import android.app.Application
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.perso.expresstravel.data.Estimation
import com.perso.expresstravel.data.Stockage
import com.perso.expresstravel.domain.Calculateur
import com.perso.expresstravel.domain.Deplacement
import com.perso.expresstravel.domain.Reglages

/** `: AndroidViewModel(app)` : hérite du ViewModel Android (qui donne accès à l'application, donc au stockage). */
class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val stockage = Stockage(app)

    /*
     * `var x by mutableStateOf(…)` : propriété observable ; « by » délègue la lecture/écriture à l'état Compose.
     * `private set` : l'écran peut LIRE la valeur mais seule cette classe peut la MODIFIER.
     */

    // Un seul véhicule dans l'application
    var reglages by mutableStateOf(stockage.lireReglages().let { it.copy(vehicules = it.vehicules.take(1)) })
        private set

    /** Saisie en cours : le brouillon enregistré, sinon une saisie neuve ; ramenée à 1 véhicule et 1 péage. */
    var deplacement by mutableStateOf(
        (stockage.lireBrouillon() ?: nouveauDeplacement(stockage.lireReglages())).let { it.copy(nbVehicules = 1, peagesAller = listOf(it.peage(0))) }
    )
        private set

    /** Estimations archivées (la plus récente en premier). */
    var historique by mutableStateOf(stockage.lireHistorique())
        private set

    /** Résultat du calcul, recalculé automatiquement dès que reglages ou deplacement changent. */
    val resultat by derivedStateOf { Calculateur.calculer(reglages, deplacement) }

    /**
     * Modifie les réglages. `transform` est une FONCTION passée en paramètre (lambda) :
     * l'écran appelle par ex. majReglages { it.copy(margePct = 10.0) }.
     * Type `(Reglages) -> Reglages` : reçoit les réglages actuels, renvoie les nouveaux.
     */
    fun majReglages(transform: (Reglages) -> Reglages) {
        reglages = transform(reglages)
        stockage.ecrireReglages(reglages)
    }

    /** Modifie la saisie en cours (même principe) et l'enregistre comme brouillon. */
    fun majDeplacement(transform: (Deplacement) -> Deplacement) {
        deplacement = transform(deplacement)
        stockage.ecrireBrouillon(deplacement)
    }

    /** Bouton RAZ / Nouvelle estimation : saisie remise à zéro, en gardant l'option A/B/C choisie. */
    fun nouvelleEstimation() {
        deplacement = nouveauDeplacement(reglages).copy(mode = deplacement.mode)
        stockage.ecrireBrouillon(deplacement)
    }

    /** Bouton ENREGISTRER : ajoute l'estimation en tête des archives. */
    fun enregistrer() {
        val r = resultat
        // listOf(nouvelle) + historique : nouvelle liste avec l'estimation en premier
        historique = listOf(Estimation(System.currentTimeMillis(), deplacement, r.totalHt, r.totalTtc)) + historique
        stockage.ecrireHistorique(historique)
    }

    /** Bouton OUVRIR des archives : la saisie archivée redevient la saisie en cours. */
    fun recharger(e: Estimation) {
        deplacement = e.deplacement
        stockage.ecrireBrouillon(deplacement)
    }

    /** Bouton SUPPR. des archives. filterNot { } garde tout SAUF les éléments qui vérifient la condition. */
    fun supprimer(e: Estimation) {
        historique = historique.filterNot { it.id == e.id }
        stockage.ecrireHistorique(historique)
    }

    /** Saisie neuve, préremplie avec les valeurs par défaut des réglages (prix repas/nuit, TVA). */
    private fun nouveauDeplacement(r: Reglages) = Deplacement(
        prixRepas = r.prixRepas,
        prixNuit = r.prixNuit,
        tvaPct = r.tvaPct,
    )
}
