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

private val HAUTEUR_CRAN = 30.dp
private const val TOURS = 400 // nombre de répétitions pour un tambour « sans fin »

/** Couleurs d'un tambour : fond du cylindre et chiffres. */
data class Peinture(val fond: Color, val chiffre: Color)

val TAMBOUR_NOIR = Peinture(Color(0xFF1B1C1F), Vintage.ivoire)
val TAMBOUR_IVOIRE = Peinture(Vintage.ivoire, Vintage.rouge)

/**
 * Tambour rotatif : on fait défiler verticalement, il s'aimante sur le cran central.
 * Toucher la moitié haute / basse recule / avance d'un cran.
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
    val total = if (sansFin) n * TOURS else n
    val base = if (sansFin) n * (TOURS / 2) else 0
    val indexSel = elements.indexOf(selection).coerceAtLeast(0)

    val etat = rememberLazyListState(initialFirstVisibleItemIndex = base + indexSel)
    val aimant = rememberSnapFlingBehavior(etat, SnapPosition.Center)
    val haptique = LocalHapticFeedback.current
    val portee = rememberCoroutineScope()
    val rappel by rememberUpdatedState(onSelection)
    val elementsCourants by rememberUpdatedState(elements)

    fun indexCentre(): Int {
        val info = etat.layoutInfo
        val centre = (info.viewportStartOffset + info.viewportEndOffset) / 2
        return info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - centre) }?.index
            ?: etat.firstVisibleItemIndex
    }

    // Cliquetis à chaque cran franchi
    LaunchedEffect(etat) {
        snapshotFlow { indexCentre() }.distinctUntilChanged().collect {
            if (etat.isScrollInProgress) haptique.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    // Valeur retenue quand le tambour s'immobilise
    LaunchedEffect(etat) {
        var aBouge = false
        snapshotFlow { etat.isScrollInProgress }.collect { enCours ->
            if (enCours) {
                aBouge = true
            } else if (aBouge) {
                aBouge = false
                rappel(elementsCourants[indexCentre().mod(elementsCourants.size)])
            }
        }
    }
    // Resynchronisation si la valeur change de l'extérieur
    LaunchedEffect(indexSel, n) {
        if (etat.isScrollInProgress) return@LaunchedEffect
        val courant = indexCentre()
        if (courant.mod(n) != indexSel) {
            val cible = if (sansFin) courant - courant.mod(n) + indexSel else indexSel
            etat.animateScrollToItem(cible)
        }
    }

    Box(
        modifier
            .width(largeur)
            .height(HAUTEUR_CRAN * 3)
            .clip(RoundedCornerShape(3.dp))
            .semantics { contentDescription = "$descriptionAccessible ${libelle(selection)}" }
            .pointerInput(total) {
                detectTapGestures { pos ->
                    val pas = if (pos.y < size.height / 3f) -1 else if (pos.y > size.height * 2 / 3f) 1 else 0
                    if (pas != 0) portee.launch {
                        val cible = (indexCentre() + pas).coerceIn(0, total - 1)
                        etat.animateScrollToItem(cible)
                    }
                }
            }
            .drawWithContent {
                drawRect(peinture.fond)
                drawContent()
                // Ombrage cylindrique + reflet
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
            contentPadding = PaddingValues(vertical = HAUTEUR_CRAN),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(total) { i ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(HAUTEUR_CRAN)
                        .graphicsLayer {
                            val info = etat.layoutInfo
                            val it = info.visibleItemsInfo.firstOrNull { v -> v.index == i } ?: return@graphicsLayer
                            val centre = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                            val d = ((it.offset + it.size / 2f - centre) / it.size).coerceIn(-2f, 2f)
                            rotationX = -d * 38f
                            cameraDistance = 6f * density
                            alpha = 1f - abs(d) * 0.35f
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

private val CHIFFRES = (0..9).toList()

/**
 * Bloc de tambours chiffrés façon compteur (ex. 0 1 2 5 , 5 0).
 * Les décimales sont sur tambours ivoire à chiffres rouges.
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
    var facteur = 1L
    repeat(decimales) { facteur *= 10 }
    var maxi = 1L
    repeat(entiers + decimales) { maxi *= 10 }
    val brut = (valeur * facteur).roundToInt().toLong().coerceIn(0, maxi - 1)
    val chiffres = remember(brut, entiers, decimales) {
        brut.toString().padStart(entiers + decimales, '0').map { it.digitToInt() }
    }
    val actuel by rememberUpdatedState(chiffres)

    Row(modifier.semantics { contentDescription = description }, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        for (pos in 0 until entiers + decimales) {
            if (pos == entiers && decimales > 0) {
                Text(",", style = Vintage.tambour.copy(fontSize = 24.sp), color = Vintage.ivoire, modifier = Modifier.padding(horizontal = 1.dp))
            }
            Rouleau(
                elements = CHIFFRES,
                selection = chiffres[pos],
                onSelection = { c ->
                    val nouv = actuel.toMutableList().also { it[pos] = c }
                    val v = nouv.fold(0L) { acc, x -> acc * 10 + x }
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

/** Tambour unique sur une plage d'entiers (compteurs : salariés, jours…). */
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
        selection = valeur.coerceIn(plage),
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
        style = Vintage.tambour.copy(fontSize = taillePolice.sp, letterSpacing = if (taillePolice < 15) 0.sp else 1.sp),
    )
}
