/*
 * ─────────────────────────────────────────────────────────────────────────────
 * MainActivity.kt — LE POINT D'ENTRÉE ET LE CADRE DE L'ÉCRAN (couche « ui »)
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   - MainActivity : ce qu'Android lance quand on touche l'icône (déclarée dans AndroidManifest.xml).
 *   - Application() : le cadre commun à tous les onglets :
 *       en haut  → la plaque titre « EXPRESS TRAVEL » ;
 *       au centre → l'écran de l'onglet actif (Estimation, Archives ou Réglages) ;
 *       en bas   → le compteur TOTAL (onglet Estimation) et le commutateur des 3 onglets.
 *   - partager() : ouvre le menu de partage d'Android.
 *
 * MÉTHODE
 *   Interface écrite en Jetpack Compose : des fonctions @Composable qui DÉCRIVENT l'écran.
 *   Compose les rappelle (« recomposition ») dès qu'une valeur d'état qu'elles lisent change.
 *   Les actions de l'utilisateur sont transmises au ViewModel (vm::majDeplacement, etc.).
 *
 * DÉBOGAGE
 *   Un onglet ne s'affiche pas ? Voir le `when (onglet)` de Application().
 *   Total du bandeau faux ? Il ne fait qu'afficher vm.resultat (calculé par domain/Calculateur.kt).
 * ─────────────────────────────────────────────────────────────────────────────
 */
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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

/**
 * L'activité unique de l'application (un « écran » au sens Android).
 * `: ComponentActivity()` : hérite de la classe d'activité moderne d'AndroidX.
 */
class MainActivity : ComponentActivity() {

    /** `by viewModels()` : Android crée le ViewModel une fois et le conserve (même après rotation). */
    private val vm: AppViewModel by viewModels()

    /** Appelée par Android à la création de l'écran. `override` : on remplace la version héritée. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState) // toujours appeler la version d'origine d'abord
        // Barres système transparentes à icônes sombres (posées sur l'acier clair)
        val clair = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = clair, navigationBarStyle = clair) // dessin jusque sous les barres
        // setContent { } : à partir d'ici, l'écran est décrit en Compose
        setContent {
            // MaterialTheme fournit les couleurs par défaut des composants standard (ex. boîtes de dialogue)
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF1E5AA8))) { Application(vm) }
        }
    }
}

/** Les 3 onglets du commutateur du bas. `icone` = identifiant d'une image de res/drawable (R.drawable.…). */
private enum class Onglet(val titre: String, val icone: Int) {
    ESTIMATION("Estimation", R.drawable.ic_car),
    HISTORIQUE("Archives", R.drawable.ic_list),
    REGLAGES("Réglages", R.drawable.ic_tune),
}

/**
 * Le cadre de l'application.
 * `@Composable` : fonction qui décrit de l'interface ; elle ne renvoie rien, elle « émet » des éléments.
 */
@Composable
private fun Application(vm: AppViewModel) {
    val context = LocalContext.current // le contexte Android, nécessaire pour lancer le partage
    // Onglet actif. rememberSaveable : la valeur survit aux recompositions ET à la rotation de l'écran.
    var onglet by rememberSaveable { mutableStateOf(Onglet.ESTIMATION) }

    // Scaffold : gabarit d'écran standard avec une barre en haut, une en bas et le contenu au milieu
    Scaffold(
        containerColor = Vintage.fond,
        topBar = { PlaqueTitre() },
        bottomBar = {
            Column {
                if (onglet == Onglet.ESTIMATION) BandeauCompteur(vm)
                Commutateur(onglet) { onglet = it } // lambda appelée au choix d'un onglet
            }
        },
    ) { padding -> // `padding` = place occupée par les barres, à laisser libre pour le contenu
        val mod = Modifier
            .fillMaxSize()
            .padding(padding)
        when (onglet) {
            Onglet.ESTIMATION -> EcranEstimation(
                reglages = vm.reglages,
                d = vm.deplacement,
                r = vm.resultat,
                // `vm::majDeplacement` : RÉFÉRENCE de fonction (on passe la fonction sans l'appeler)
                maj = vm::majDeplacement,
                onEnregistrer = { vm.enregistrer(); onglet = Onglet.HISTORIQUE }, // enregistre puis va aux archives
                onPartager = { partager(context, texteResume(vm.deplacement, vm.resultat)) },
                onNouvelle = vm::nouvelleEstimation,
                modifier = mod,
            )
            Onglet.HISTORIQUE -> EcranHistorique(
                liste = vm.historique,
                onOuvrir = { vm.recharger(it); onglet = Onglet.ESTIMATION },
                // le résultat d'une archive est recalculé avec les réglages actuels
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
        // Un Modifier s'applique dans l'ordre d'écriture : largeur → fond acier → marge des barres → joint → rivets → hauteur.
        // L'acier remonte sous la barre d'état (icônes sombres lisibles), mais la plaque rivetée commence
        // SOUS la barre d'état / l'encoche : les rivets ne recouvrent plus l'heure ni la batterie.
        Modifier
            .fillMaxWidth()
            .acierBrosse(rayon = 0.dp, graine = 11)
            .windowInsetsPadding(WindowInsets.statusBars) // tout ce qui suit est sous la barre d'état
            .drawBehind {
                // joint en haut de la plaque : trait sombre + reflet clair d'1 px dessous
                drawLine(Vintage.acierSombre, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.6f), Offset(0f, 1.dp.toPx()), Offset(size.width, 1.dp.toPx()), 1.dp.toPx())
            }
            .rivets(marge = 12.dp)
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
    val ttc = vm.deplacement.tvaPct > 0 // le compteur TTC n'apparaît que si la TVA n'est pas à 0
    // Fonction LOCALE : « 198,5 » → « 00198,50 » (8 cases comme un compteur à rouleaux)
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
    val haptique = LocalHapticFeedback.current // accès au vibreur
    Row(
        Modifier
            .fillMaxWidth()
            .acierBrosse(rayon = 0.dp, graine = 5)
            .windowInsetsPadding(WindowInsets.navigationBars) // au-dessus de la barre de navigation Android
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Onglet.entries.forEach { o -> // `entries` = toutes les valeurs de l'énumération
            val sel = o == actif
            Column(
                Modifier
                    .weight(1f) // les 3 boutons se partagent la largeur à parts égales
                    .offset(y = if (sel) 1.5.dp else 0.dp) // bouton enfoncé : légèrement plus bas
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
                        painterResource(o.icone), null, // null = pas de description vocale (le texte suffit)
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

/**
 * Ouvre le menu de partage d'Android (mail, SMS, WhatsApp…) avec le texte du récapitulatif.
 * Un `Intent` est un « message » à Android : ici, ACTION_SEND = « envoyer ce texte à une autre application ».
 */
private fun partager(context: Context, texte: String) {
    val envoi = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Estimation frais de déplacement") // objet du mail
        putExtra(Intent.EXTRA_TEXT, texte)
    }
    context.startActivity(Intent.createChooser(envoi, "Partager l'estimation"))
}
