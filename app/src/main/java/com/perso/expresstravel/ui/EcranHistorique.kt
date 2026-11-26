package com.perso.expresstravel.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.perso.expresstravel.data.Estimation
import com.perso.expresstravel.domain.fmtNb
import com.perso.expresstravel.ui.vintage.BoutonAcier
import com.perso.expresstravel.ui.vintage.Gravure
import com.perso.expresstravel.ui.vintage.ModuleRack
import com.perso.expresstravel.ui.vintage.PapierListing
import com.perso.expresstravel.ui.vintage.Vintage
import com.perso.expresstravel.ui.vintage.chassis
import com.perso.expresstravel.ui.vintage.montantListing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EcranHistorique(
    liste: List<Estimation>,
    onOuvrir: (Estimation) -> Unit,
    onPartager: (Estimation) -> Unit,
    onSupprimer: (Estimation) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (liste.isEmpty()) {
        Box(modifier.chassis().fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            ModuleRack("Archives vides") {
                Gravure("Aucune estimation enregistrée. Utilisez « Enregistrer » sous le listing de l'onglet Estimation.")
            }
        }
        return
    }
    val format = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE) }
    var aSupprimer by remember { mutableStateOf<Estimation?>(null) }

    LazyColumn(
        modifier.chassis(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        items(liste, key = { it.id }) { e ->
            val d = e.deplacement
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PapierListing(fente = false) {
                    ligne(format.format(Date(e.id)), "OPTION ${d.mode.court}", pointilles = false)
                    ligne(d.libelle.ifBlank { "SANS TITRE" }.uppercase(), gras = true, pointilles = false)
                    ligne("DISTANCE ALLER", "${fmtNb(d.distanceAllerKm, 1)} KM")
                    ligne("TOTAL HT", montantListing(e.totalHt), gras = true)
                    if (d.tvaPct > 0) ligne("TOTAL TTC", montantListing(e.totalTtc))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BoutonAcier("Ouvrir", { onOuvrir(e) }, Modifier.weight(1f), base = Vintage.laiton)
                    BoutonAcier("Partager", { onPartager(e) }, Modifier.weight(1f))
                    BoutonAcier("Suppr.", { aSupprimer = e }, Modifier.weight(1f), base = Color(0xFFB9837A))
                }
            }
        }
    }

    aSupprimer?.let { e ->
        AlertDialog(
            onDismissRequest = { aSupprimer = null },
            title = { Text("Supprimer l'estimation ?") },
            text = { Text(e.deplacement.libelle.ifBlank { "Sans titre" }) },
            confirmButton = { TextButton(onClick = { onSupprimer(e); aSupprimer = null }) { Text("Supprimer") } },
            dismissButton = { TextButton(onClick = { aSupprimer = null }) { Text("Annuler") } },
        )
    }
}
