/*
 * ─────────────────────────────────────────────────────────────────────────────
 * Listing.kt — LE PAPIER LISTING (couche « ui/vintage »)
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   Dessine une feuille de listing informatique : papier zébré vert (2 lignes sur 4),
 *   trous d'entraînement sur les côtés, pré-découpe pointillée, bas déchiré,
 *   police d'imprimante et lignes « libellé ......... montant ».
 *
 * MÉTHODE
 *   PapierListing { … } fournit une « Imprimante » : à l'intérieur du bloc, on appelle
 *   ligne(), centre(), trait(), vide(), paragraphe(). Chaque ligne fait exactement 20 dp
 *   (un paragraphe : un multiple de 20 dp) ; la feuille dessine les bandes vertes tous les
 *   20 dp dans son fond, si bien que le texte tombe toujours dans les bandes.
 *   C'est un petit « langage » sur mesure (DSL) rendu possible par les lambdas
 *   avec récepteur de Kotlin : `contenu: @Composable Imprimante.() -> Unit`.
 *
 * DÉBOGAGE
 *   Ligne coupée par « … » ? Texte trop long pour la largeur (maxLines = 1).
 * ─────────────────────────────────────────────────────────────────────────────
 */
package com.perso.expresstravel.ui.vintage

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.perso.expresstravel.domain.fmtEuro

private val HAUTEUR_LIGNE = 20.dp  // hauteur d'une ligne imprimée
private val MARGE_PICOTS = 22.dp   // largeur des bandes perforées gauche et droite
private val PAS_PICOTS = 13.dp     // écart entre deux trous d'entraînement
private val MARGE_HAUT = 8.dp      // papier vierge au-dessus de la 1re ligne
private val MARGE_BAS = 22.dp      // papier vierge sous la dernière ligne (bas déchiré)

/**
 * Bas de feuille déchiré (dents de scie irrégulières).
 * GenericShape : FORME sur mesure décrite comme un tracé (moveTo = poser le crayon, lineTo = tracer).
 * Elle sert à découper (clip) le papier et à projeter son ombre.
 */
private val Dechirure = GenericShape { size, _ ->
    val dent = 7f * (size.width / 360f).coerceAtLeast(1f) // taille des dents, proportionnelle à la largeur
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height - dent)
    // on revient de droite à gauche en zigzag : une pointe en bas, un creux, etc.
    var x = size.width
    var haut = true
    var k = 0
    while (x > 0) {
        // largeur de dent variable (k % 3 → 0, 1, 2) pour un aspect déchiré à la main
        x -= dent * (0.8f + (k % 3) * 0.25f)
        lineTo(x.coerceAtLeast(0f), if (haut) size.height else size.height - dent)
        haut = !haut; k++
    }
    lineTo(0f, size.height - dent)
    close()
}

/**
 * Contexte d'impression : on y appelle ligne(), centre(), trait(), vide(), paragraphe().
 * Chaque ligne fait exactement HAUTEUR_LIGNE : les bandes vertes de la feuille tombent juste.
 * `internal constructor` : seul ce module peut créer une Imprimante (via PapierListing).
 */
class Imprimante internal constructor() {
    /**
     * Ligne « gauche ........ droite ».
     * pointilles : par défaut, seulement s'il y a un texte à droite.
     */
    @Composable
    fun ligne(gauche: String, droite: String = "", gras: Boolean = false, pointilles: Boolean = droite.isNotEmpty()) {
        LigneListing(gauche, droite, gras, pointilles)
    }

    /** Texte centré (titres, mention de TVA). */
    @Composable
    fun centre(texte: String, gras: Boolean = false) {
        LigneListing("", "", gras, false, centre = texte)
    }

    /** Trait pointillé de séparation (double : deux traits, avant les indicateurs finaux). */
    @Composable
    fun trait(double: Boolean = false) {
        LigneListing("", "", false, false, trait = if (double) 2 else 1)
    }

    /** Ligne blanche. */
    @Composable
    fun vide() = LigneListing("", "", false, false)

    /**
     * Texte libre sur autant de lignes que nécessaire (mode d'emploi).
     * La hauteur de ligne du texte vaut exactement HAUTEUR_LIGNE (convertie depuis des pixels entiers),
     * donc chaque ligne de texte reste calée sur une ligne du papier zébré.
     * @param retrait marge à gauche (dp) pour les sous-points
     */
    @Composable
    fun paragraphe(texte: String, gras: Boolean = false, retrait: Dp = 0.dp) {
        val densite = LocalDensity.current
        val hauteur = with(densite) { HAUTEUR_LIGNE.roundToPx().toSp() }
        Text(
            texte,
            style = Vintage.listing.copy(
                fontWeight = if (gras) FontWeight.Bold else FontWeight.Normal,
                lineHeight = hauteur,
                // texte centré verticalement dans chaque ligne, sans rognage en haut ni en bas
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            ),
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp + retrait, end = 8.dp),
        )
    }
}

/**
 * Feuille de listing informatique en continu : papier zébré vert,
 * bandes perforées à picots, police d'imprimante, bas de feuille déchiré.
 * @param fente   affiche la fente de sortie de l'imprimante au-dessus du papier
 * @param contenu bloc exécuté « dans » une Imprimante : on y appelle ligne(), centre()…
 */
@Composable
fun PapierListing(modifier: Modifier = Modifier, fente: Boolean = true, contenu: @Composable Imprimante.() -> Unit) {
    Column(modifier.fillMaxWidth()) {
        if (fente) FenteImprimante()
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .shadow(6.dp, Dechirure) // ombre portée qui suit la forme déchirée
                .clip(Dechirure)         // découpe le papier selon cette forme
                .drawWithCache {
                    val pas = PAS_PICOTS.toPx()
                    val m = MARGE_PICOTS.toPx()
                    val r = 3.4.dp.toPx()
                    // Bandes vertes dessinées par la FEUILLE (et non par chaque ligne) : un paragraphe sur
                    // plusieurs lignes garde ainsi le zébrage. roundToPx : même arrondi que Modifier.height,
                    // sinon un décalage d'une fraction de pixel par ligne s'accumulerait le long de la feuille.
                    val hLigne = HAUTEUR_LIGNE.roundToPx().toFloat()
                    val haut = MARGE_HAUT.roundToPx().toFloat()
                    val bas = size.height - MARGE_BAS.roundToPx()
                    onDrawBehind {
                        drawRect(Vintage.papier)
                        // lignes 2-3, 6-7, 10-11… sur fond vert ((k / 2) impair)
                        var k = 0
                        while (haut + k * hLigne < bas) {
                            if ((k / 2) % 2 == 1) {
                                val y = haut + k * hLigne
                                drawRect(Vintage.bandeVerte, Offset(m, y), Size(size.width - 2 * m, minOf(hLigne, bas - y)))
                            }
                            k++
                        }
                        // trous d'entraînement
                        var y = pas / 2
                        while (y < size.height) {
                            listOf(m / 2, size.width - m / 2).forEach { x ->
                                drawCircle(Vintage.fond, r, Offset(x, y))
                                drawCircle(Color.Black.copy(alpha = 0.35f), r, Offset(x, y - 0.8f), style = Stroke(1.2f))
                            }
                            y += pas
                        }
                        // pré-découpe des bandes latérales
                        val pointille = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                        drawLine(Color(0xFFB9B4A4), Offset(m, 0f), Offset(m, size.height), 1f, pathEffect = pointille)
                        drawLine(Color(0xFFB9B4A4), Offset(size.width - m, 0f), Offset(size.width - m, size.height), 1f, pathEffect = pointille)
                    }
                }
                .padding(horizontal = MARGE_PICOTS)
                .padding(top = MARGE_HAUT, bottom = MARGE_BAS),
        ) {
            // crée une imprimante neuve (rang = 0) et exécute le bloc avec elle comme « récepteur »
            Imprimante().contenu()
        }
    }
}

/** Fente de sortie de l'imprimante, d'où sort le papier. */
@Composable
fun FenteImprimante() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(14.dp)
            .encastre(7.dp, Color(0xFF070809)),
    )
}

/**
 * Dessine une ligne de listing (fonction interne, appelée par l'Imprimante).
 * Le zébrage vert est dessiné par la feuille (PapierListing), pas par la ligne.
 * @param trait 0 = pas de trait, 1 = trait simple, 2 = trait double
 */
@Composable
private fun LigneListing(
    gauche: String,
    droite: String,
    gras: Boolean,
    pointilles: Boolean,
    centre: String? = null,
    trait: Int = 0,
) {
    val style = Vintage.listing.copy(fontWeight = if (gras) FontWeight.Bold else FontWeight.Normal)
    Row(
        Modifier
            .fillMaxWidth()
            .height(HAUTEUR_LIGNE)
            .drawBehind {
                if (trait > 0) {
                    val effet = PathEffect.dashPathEffect(floatArrayOf(6f, 3f))
                    val y = size.height / 2
                    for (k in 0 until trait) {
                        val dy = if (trait == 2) (k * 2 - 1) * 1.6.dp.toPx() else 0f
                        drawLine(Vintage.encre.copy(alpha = 0.75f), Offset(4.dp.toPx(), y + dy), Offset(size.width - 4.dp.toPx(), y + dy), 1.2f, pathEffect = effet)
                    }
                }
            }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // trois cas : texte centré, trait seul (rien à écrire), ou « gauche ……… droite »
        when {
            centre != null -> Text(centre, style = style, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            trait > 0 -> Unit
            else -> {
                // weight(1f, fill = false) : le libellé prend la place nécessaire sans écraser le montant
                Text(gauche, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (pointilles) Pointilles(Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
                if (droite.isNotEmpty()) Text(droite, style = style, maxLines = 1)
            }
        }
    }
}

/** Points de conduite « ........ » qui remplissent l'espace entre libellé et montant. */
@Composable
private fun Pointilles(modifier: Modifier, ecart: Dp = 5.dp) {
    Box(
        modifier
            .height(HAUTEUR_LIGNE)
            .padding(horizontal = 3.dp)
            .drawBehind {
                val y = size.height * 0.68f
                var x = 0f
                while (x < size.width) {
                    drawCircle(Vintage.encre.copy(alpha = 0.55f), 0.9f, Offset(x, y)); x += ecart.toPx()
                }
            },
    )
}

/**
 * Montant aligné « imprimante » : 1 234,50 €
 * Remplace les espaces insécables du format français (invisibles dans le code) par des espaces normales.
 */
fun montantListing(v: Double): String = fmtEuro(v).replace(' ', ' ').replace(' ', ' ')
