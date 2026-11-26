package com.perso.expresstravel.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.perso.expresstravel.R
import com.perso.expresstravel.domain.Calculateur
import com.perso.expresstravel.domain.texteResume
import com.perso.expresstravel.ui.vintage.CompteurMecanique
import com.perso.expresstravel.ui.vintage.Vintage
import com.perso.expresstravel.ui.vintage.Voyant
import com.perso.expresstravel.ui.vintage.acierBrosse
import com.perso.expresstravel.ui.vintage.chassis
import com.perso.expresstravel.ui.vintage.relief
import com.perso.expresstravel.ui.vintage.rivets
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Barres système transparentes à icônes sombres (posées sur l'acier clair)
        val clair = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = clair, navigationBarStyle = clair)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF1E5AA8))) { Application(vm) }
        }
    }
}

private enum class Onglet(val titre: String, val icone: Int) {
    ESTIMATION("Estimation", R.drawable.ic_car),
    HISTORIQUE("Archives", R.drawable.ic_list),
    REGLAGES("Réglages", R.drawable.ic_tune),
}

@Composable
private fun Application(vm: AppViewModel) {
    val context = LocalContext.current
    var onglet by rememberSaveable { mutableStateOf(Onglet.ESTIMATION) }

    Scaffold(
        containerColor = Vintage.fond,
        topBar = { PlaqueTitre() },
        bottomBar = {
            Column {
                if (onglet == Onglet.ESTIMATION) BandeauCompteur(vm)
                Commutateur(onglet) { onglet = it }
            }
        },
    ) { padding ->
        val mod = Modifier
            .fillMaxSize()
            .padding(padding)
        when (onglet) {
            Onglet.ESTIMATION -> EcranEstimation(
                reglages = vm.reglages,
                d = vm.deplacement,
                r = vm.resultat,
                maj = vm::majDeplacement,
                majReglages = vm::majReglages,
                onEnregistrer = { vm.enregistrer(); onglet = Onglet.HISTORIQUE },
                onPartager = { partager(context, texteResume(vm.deplacement, vm.resultat)) },
                onNouvelle = vm::nouvelleEstimation,
                modifier = mod,
            )
            Onglet.HISTORIQUE -> EcranHistorique(
                liste = vm.historique,
                onOuvrir = { vm.recharger(it); onglet = Onglet.ESTIMATION },
                onPartager = { partager(context, texteResume(it.deplacement, Calculateur.calculer(vm.reglages, it.deplacement))) },
                onSupprimer = vm::supprimer,
                modifier = mod,
            )
            Onglet.REGLAGES -> EcranReglages(vm.reglages, vm::majReglages, mod)
        }
    }
}

/** Plaque constructeur rivetée en haut de l'écran. */
@Composable
private fun PlaqueTitre() {
    Box(
        Modifier
            .fillMaxWidth()
            .acierBrosse(rayon = 0.dp, graine = 11)
            .rivets(marge = 12.dp)
            .windowInsetsPadding(WindowInsets.statusBars)
            .height(58.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("EXPRESS TRAVEL", style = Vintage.grave.copy(fontSize = 22.sp, letterSpacing = 5.sp))
            Text("CALCULATEUR DE FRAIS DE DÉPLACEMENT", style = Vintage.grave.copy(fontSize = 8.sp, letterSpacing = 2.sp))
        }
    }
}

/** Compteurs mécaniques du total, au-dessus du commutateur. */
@Composable
private fun BandeauCompteur(vm: AppViewModel) {
    val r = vm.resultat
    val ttc = vm.deplacement.tvaPct > 0
    fun cases(v: Double) = String.format(Locale.FRANCE, "%.2f", v).padStart(8, '0')
    Row(
        Modifier
            .fillMaxWidth()
            .chassis()
            // 4 rivets qui fixent la plaque TOTAL
            .rivets(marge = 10.dp, rayon = 4.5.dp)
            .padding(horizontal = 26.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("TOTAL HT  €", style = Vintage.grave.copy(color = Vintage.acierClair, shadow = null, fontSize = 10.sp))
            CompteurMecanique(cases(r.totalHt), taille = if (ttc) 16 else 22)
        }
        if (ttc) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("TOTAL TTC  €", style = Vintage.grave.copy(color = Vintage.ambre, shadow = null, fontSize = 10.sp))
                CompteurMecanique(cases(r.totalTtc), taille = 16)
            }
        }
    }
}

/** Commutateur d'onglets : trois boutons-poussoirs avec voyants. */
@Composable
private fun Commutateur(actif: Onglet, onChoix: (Onglet) -> Unit) {
    val haptique = LocalHapticFeedback.current
    Row(
        Modifier
            .fillMaxWidth()
            .acierBrosse(rayon = 0.dp, graine = 5)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Onglet.entries.forEach { o ->
            val sel = o == actif
            Column(
                Modifier
                    .weight(1f)
                    .offset(y = if (sel) 1.5.dp else 0.dp)
                    .relief(sel, if (sel) Vintage.acierSombre else Vintage.acierMoyen)
                    .clickable(role = Role.Tab) {
                        if (!sel) haptique.performHapticFeedback(HapticFeedbackType.LongPress)
                        onChoix(o)
                    }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Voyant(sel)
                    Icon(
                        painterResource(o.icone), null,
                        tint = if (sel) Vintage.ivoire else Vintage.gravure,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    o.titre.uppercase(),
                    style = if (sel) Vintage.grave.copy(color = Vintage.ivoire, shadow = null, fontSize = 10.sp)
                    else Vintage.grave.copy(fontSize = 10.sp),
                )
            }
        }
    }
}

private fun partager(context: Context, texte: String) {
    val envoi = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Estimation frais de déplacement")
        putExtra(Intent.EXTRA_TEXT, texte)
    }
    context.startActivity(Intent.createChooser(envoi, "Partager l'estimation"))
}
