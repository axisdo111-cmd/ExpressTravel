/*
 * ─────────────────────────────────────────────────────────────────────────────
 * Rouleau.kt — LES TAMBOURS ROTATIFS (couche « ui/vintage »)
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   Toute la saisie de l'application se fait par tambours :
 *   - Rouleau()       le tambour générique (n'importe quelle liste de valeurs) ;
 *   - RouleauNombre() un bloc de tambours chiffrés (ex. 0125,50) façon compteur ;
 *   - RouleauEntier() un tambour sur une plage d'entiers (ex. salariés 0 à 20) ;
 *   - RouleauListe()  un tambour de texte (ex. TVA, énergie).
 *
 * MÉTHODE
 *   Un tambour = une LazyColumn (liste qui défile) haute de 3 crans, dont le cran du milieu
 *   est la valeur choisie :
 *   - rememberSnapFlingBehavior : en fin de geste, la liste « s'aimante » sur un cran ;
 *   - graphicsLayer { rotationX } : chaque cran pivote selon sa distance au centre → effet 3D ;
 *   - un dégradé noir en haut et en bas simule l'ombre d'un cylindre ;
 *   - « sans fin » : la liste est répétée 400 fois et démarre au milieu (9 → 0 → 1 sans butée) ;
 *   - LaunchedEffect + snapshotFlow surveillent le défilement en tâche de fond (coroutines)
 *     pour la vibration à chaque cran et la valeur retenue à l'arrêt.
 *
 * DÉBOGAGE
 *   Valeur non prise en compte ? Elle n'est transmise (onSelection) qu'à l'ARRÊT du tambour.
 *   Tambour trop étroit / texte coupé ? → paramètre `largeur` à l'appel.
 * ─────────────────────────────────────────────────────────────────────────────
 */
package com.perso.expresstravel.ui.vintage

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** Hauteur d'un cran ; un tambour affiche 3 crans (précédent, choisi, suivant). */
private val HAUTEUR_CRAN = 30.dp
private const val TOURS = 400 // nombre de répétitions pour un tambour « sans fin »

/** Couleurs d'un tambour : fond du cylindre et chiffres. */
data class Peinture(val fond: Color, val chiffre: Color)

/** Tambour noir à chiffres ivoire (partie entière). */
val TAMBOUR_NOIR = Peinture(Color(0xFF1B1C1F), Vintage.ivoire)
/** Tambour ivoire à chiffres rouges (décimales), comme sur les vieux compteurs. */
val TAMBOUR_IVOIRE = Peinture(Vintage.ivoire, Vintage.rouge)

/**
 * Tambour rotatif : on fait défiler verticalement, il s'aimante sur le cran central.
 * Toucher la moitié haute / basse recule / avance d'un cran.
 *
 * `<T>` : fonction GÉNÉRIQUE ; T peut être Int, String, TauxTva… (le même code pour tous les types).
 * @param elements    valeurs possibles, dans l'ordre du tambour
 * @param selection   valeur actuellement choisie (au centre)
 * @param onSelection appelée avec la nouvelle valeur quand le tambour s'arrête
 * @param libelle     comment afficher une valeur (T → texte)
 * @param sansFin     vrai : le tambour tourne à l'infini (chiffres, minutes)
 */
@Composable
fun <T> Rouleau(
    elements: List<T>,
    selection: T,
    onSelection: (T) -> Unit,
    libelle: (T) -> String,
    modifier: Modifier = Modifier,
    largeur: Dp = 28.dp,
    sansFin: Boolean = false,
    peinture: Peinture = TAMBOUR_NOIR,
    style: TextStyle = Vintage.tambour,
    descriptionAccessible: String = "",
) {
    val n = elements.size
    val total = if (sansFin) n * TOURS else n          // nombre de crans réellement créés
    val base = if (sansFin) n * (TOURS / 2) else 0      // on démarre au milieu pour pouvoir tourner dans les deux sens
    val indexSel = elements.indexOf(selection).coerceAtLeast(0)

    // État de défilement de la liste, mémorisé entre deux recompositions
    val etat = rememberLazyListState(initialFirstVisibleItemIndex = base + indexSel)
    val aimant = rememberSnapFlingBehavior(etat, SnapPosition.Center) // arrêt pile sur un cran centré
    val haptique = LocalHapticFeedback.current
    val portee = rememberCoroutineScope() // pour lancer des animations depuis un geste
    // rememberUpdatedState : les tâches de fond liront toujours la DERNIÈRE version de ces valeurs
    val rappel by rememberUpdatedState(onSelection)
    val elementsCourants by rememberUpdatedState(elements)

    /** Index du cran le plus proche du centre de la fenêtre (fonction locale). */
    fun indexCentre(): Int {
        val info = etat.layoutInfo
        val centre = (info.viewportStartOffset + info.viewportEndOffset) / 2
        // minByOrNull : l'élément visible dont le milieu est le plus proche du centre
        return info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - centre) }?.index
            ?: etat.firstVisibleItemIndex
    }

    /*
     * LaunchedEffect(clé) { … } : lance une tâche de fond (coroutine) liée à l'affichage du tambour,
     * arrêtée automatiquement quand le tambour disparaît.
     * snapshotFlow { … } : transforme une valeur observée en un FLUX d'événements qu'on « collecte ».
     */

    // Cliquetis à chaque cran franchi
    LaunchedEffect(etat) {
        snapshotFlow { indexCentre() }.distinctUntilChanged().collect { // un événement par changement de cran
            if (etat.isScrollInProgress) haptique.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    // Valeur retenue quand le tambour s'immobilise
    LaunchedEffect(etat) {
        var aBouge = false // évite de renvoyer la valeur au tout premier affichage
        snapshotFlow { etat.isScrollInProgress }.collect { enCours ->
            if (enCours) {
                aBouge = true
            } else if (aBouge) {
                aBouge = false
                // mod(taille) : ramène l'index d'un tambour sans fin dans la liste réelle (ex. 4127 → 7)
                rappel(elementsCourants[indexCentre().mod(elementsCourants.size)])
            }
        }
    }
    // Resynchronisation si la valeur change de l'extérieur (RAZ, rechargement d'une archive…)
    LaunchedEffect(indexSel, n) {
        if (etat.isScrollInProgress) return@LaunchedEffect // ne pas contrarier le doigt de l'utilisateur
        val courant = indexCentre()
        if (courant.mod(n) != indexSel) {
            // tambour sans fin : on vise la bonne valeur dans le même « tour », pour un trajet court
            val cible = if (sansFin) courant - courant.mod(n) + indexSel else indexSel
            etat.animateScrollToItem(cible)
        }
    }

    Box(
        modifier
            .width(largeur)
            .height(HAUTEUR_CRAN * 3)
            .clip(RoundedCornerShape(3.dp)) // découpe tout ce qui dépasse
            // accessibilité : texte lu par TalkBack (lecteur d'écran)
            .semantics { contentDescription = "$descriptionAccessible ${libelle(selection)}" }
            // gestion du toucher : tiers haut → cran précédent, tiers bas → cran suivant
            .pointerInput(total) {
                detectTapGestures { pos ->
                    val pas = if (pos.y < size.height / 3f) -1 else if (pos.y > size.height * 2 / 3f) 1 else 0
                    if (pas != 0) portee.launch { // animation = tâche de fond (coroutine)
                        val cible = (indexCentre() + pas).coerceIn(0, total - 1)
                        etat.animateScrollToItem(cible)
                    }
                }
            }
            // drawWithContent : fond du cylindre, puis le contenu, puis les ombres par-dessus
            .drawWithContent {
                drawRect(peinture.fond)
                drawContent()
                // Ombrage cylindrique + reflet (dégradé vertical à « paliers » : position 0..1 to couleur)
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.85f),
                        0.28f to Color.Black.copy(alpha = 0.15f),
                        0.42f to Color.White.copy(alpha = 0.12f),
                        0.5f to Color.Transparent,
                        0.72f to Color.Black.copy(alpha = 0.15f),
                        1f to Color.Black.copy(alpha = 0.9f),
                    )
                )
                // Arêtes latérales du tambour
                drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.45f))))
            },
    ) {
        LazyColumn(
            state = etat,
            flingBehavior = aimant,
            // un cran vide en haut et en bas : le premier et le dernier élément peuvent venir au centre
            contentPadding = PaddingValues(vertical = HAUTEUR_CRAN),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(total) { i -> // i = numéro du cran (0 … total-1)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(HAUTEUR_CRAN)
                        // graphicsLayer : transformations appliquées au dessin (rotation, transparence…)
                        .graphicsLayer {
                            val info = etat.layoutInfo
                            val it = info.visibleItemsInfo.firstOrNull { v -> v.index == i } ?: return@graphicsLayer
                            val centre = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                            // d = distance au centre, en nombre de crans (0 = au centre, ±1 = cran voisin)
                            val d = ((it.offset + it.size / 2f - centre) / it.size).coerceIn(-2f, 2f)
                            rotationX = -d * 38f          // pivote autour de l'axe horizontal → effet cylindre
                            cameraDistance = 6f * density // perspective
                            alpha = 1f - abs(d) * 0.35f   // les crans éloignés s'estompent
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        libelle(elements[i.mod(n)]),
                        style = style,
                        color = peinture.chiffre,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }
}

/** Les 10 chiffres d'un tambour de compteur. */
private val CHIFFRES = (0..9).toList()

/**
 * Bloc de tambours chiffrés façon compteur (ex. 0 1 2 5 , 5 0).
 * Les décimales sont sur tambours ivoire à chiffres rouges.
 *
 * Principe : la valeur 125,50 avec entiers = 4 et decimales = 2 devient l'entier 12550,
 * écrit sur 6 chiffres « 012550 » ; chaque chiffre est un tambour. Quand un tambour change,
 * on recompose l'entier puis on redivise par 100.
 */
@Composable
fun RouleauNombre(
    valeur: Double,
    onValeur: (Double) -> Unit,
    entiers: Int,
    decimales: Int = 0,
    modifier: Modifier = Modifier,
    description: String = "",
    /** Largeur d'une roue ; la hauteur des tambours ne change pas. */
    largeurRoue: Dp = 26.dp,
) {
    var facteur = 1L                          // 10 puissance « decimales » (ex. 100 pour 2 décimales)
    repeat(decimales) { facteur *= 10 }
    var maxi = 1L                             // 10 puissance « nombre total de tambours »
    repeat(entiers + decimales) { maxi *= 10 }
    // valeur → entier sans virgule, borné à ce que les tambours peuvent afficher (ex. 0 … 999999)
    val brut = (valeur * facteur).roundToInt().toLong().coerceIn(0, maxi - 1)
    // remember(clés) : recalculé seulement si une clé change ; "12550" → [0,1,2,5,5,0]
    val chiffres = remember(brut, entiers, decimales) {
        brut.toString().padStart(entiers + decimales, '0').map { it.digitToInt() }
    }
    val actuel by rememberUpdatedState(chiffres)

    Row(modifier.semantics { contentDescription = description }, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        for (pos in 0 until entiers + decimales) {
            // virgule entre la partie entière et les décimales
            if (pos == entiers && decimales > 0) {
                Text(",", style = Vintage.tambour.copy(fontSize = 24.sp), color = Vintage.ivoire, modifier = Modifier.padding(horizontal = 1.dp))
            }
            Rouleau(
                elements = CHIFFRES,
                selection = chiffres[pos],
                onSelection = { c ->
                    // remplace le chiffre n° pos, puis recompose l'entier : [0,1,2,5,5,0] → 12550
                    val nouv = actuel.toMutableList().also { it[pos] = c }
                    val v = nouv.fold(0L) { acc, x -> acc * 10 + x } // fold : cumule de gauche à droite
                    if (v != brut) onValeur(v.toDouble() / facteur)
                },
                libelle = { it.toString() },
                sansFin = true,
                peinture = if (pos >= entiers) TAMBOUR_IVOIRE else TAMBOUR_NOIR,
                largeur = largeurRoue,
            )
        }
    }
}

/** Tambour unique sur une plage d'entiers (compteurs : salariés, jours…). `IntRange` = ex. 0..20. */
@Composable
fun RouleauEntier(
    valeur: Int,
    onValeur: (Int) -> Unit,
    plage: IntRange,
    modifier: Modifier = Modifier,
    largeur: Dp = 46.dp,
    format: (Int) -> String = { it.toString() },
    sansFin: Boolean = false,
) {
    val elements = remember(plage) { plage.toList() }
    Rouleau(
        elements = elements,
        selection = valeur.coerceIn(plage), // une valeur hors plage est ramenée dans la plage
        onSelection = onValeur,
        libelle = format,
        modifier = modifier,
        largeur = largeur,
        sansFin = sansFin,
    )
}

/** Tambour de choix dans une liste (texte), sur toute la largeur disponible. */
@Composable
fun <T> RouleauListe(
    elements: List<T>,
    selection: T,
    onSelection: (T) -> Unit,
    libelle: (T) -> String,
    modifier: Modifier = Modifier,
    largeur: Dp = 220.dp,
    taillePolice: Int = 15,
) {
    Rouleau(
        elements = elements,
        selection = selection,
        onSelection = onSelection,
        libelle = libelle,
        modifier = modifier,
        largeur = largeur,
        peinture = TAMBOUR_NOIR,
        // police réduite (< 15) : on supprime aussi l'espacement des lettres pour gagner de la place
        style = Vintage.tambour.copy(fontSize = taillePolice.sp, letterSpacing = if (taillePolice < 15) 0.sp else 1.sp),
    )
}
