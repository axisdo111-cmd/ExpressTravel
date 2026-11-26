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

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val stockage = Stockage(app)

    // Un seul véhicule dans l'application
    var reglages by mutableStateOf(stockage.lireReglages().let { it.copy(vehicules = it.vehicules.take(1)) })
        private set

    var deplacement by mutableStateOf(
        (stockage.lireBrouillon() ?: nouveauDeplacement(stockage.lireReglages())).let { it.copy(nbVehicules = 1, peagesAller = listOf(it.peage(0))) }
    )
        private set

    var historique by mutableStateOf(stockage.lireHistorique())
        private set

    val resultat by derivedStateOf { Calculateur.calculer(reglages, deplacement) }

    fun majReglages(transform: (Reglages) -> Reglages) {
        reglages = transform(reglages)
        stockage.ecrireReglages(reglages)
    }

    fun majDeplacement(transform: (Deplacement) -> Deplacement) {
        deplacement = transform(deplacement)
        stockage.ecrireBrouillon(deplacement)
    }

    fun nouvelleEstimation() {
        deplacement = nouveauDeplacement(reglages).copy(mode = deplacement.mode)
        stockage.ecrireBrouillon(deplacement)
    }

    fun enregistrer() {
        val r = resultat
        historique = listOf(Estimation(System.currentTimeMillis(), deplacement, r.totalHt, r.totalTtc)) + historique
        stockage.ecrireHistorique(historique)
    }

    fun recharger(e: Estimation) {
        deplacement = e.deplacement
        stockage.ecrireBrouillon(deplacement)
    }

    fun supprimer(e: Estimation) {
        historique = historique.filterNot { it.id == e.id }
        stockage.ecrireHistorique(historique)
    }

    private fun nouveauDeplacement(r: Reglages) = Deplacement(
        prixRepas = r.prixRepas,
        prixNuit = r.prixNuit,
        tvaPct = r.tvaPct,
    )
}
