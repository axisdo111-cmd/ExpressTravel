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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.perso.expresstravel.domain.fmtEuro

private val HAUTEUR_LIGNE = 20.dp
private val MARGE_PICOTS = 22.dp
private val PAS_PICOTS = 13.dp

/** Bas de feuille déchiré (dents de scie irrégulières). */
private val Dechirure = GenericShape { size, _ ->
    val dent = 7f * (size.width / 360f).coerceAtLeast(1f)
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height - dent)
    var x = size.width
    var haut = true
    var k = 0
    while (x > 0) {
        x -= dent * (0.8f + (k % 3) * 0.25f)
        lineTo(x.coerceAtLeast(0f), if (haut) size.height else size.height - dent)
        haut = !haut; k++
    }
    lineTo(0f, size.height - dent)
    close()
}

/** Contexte d'impression : chaque ligne connaît son rang pour les bandes vertes. */
class Imprimante internal constructor() {
    internal var rang = 0

    @Composable
    fun ligne(gauche: String, droite: String = "", gras: Boolean = false, pointilles: Boolean = droite.isNotEmpty()) {
        LigneListing(rang++, gauche, droite, gras, pointilles)
    }

    @Composable
    fun centre(texte: String, gras: Boolean = false) {
        LigneListing(rang++, "", "", gras, false, centre = texte)
    }

    @Composable
    fun trait(double: Boolean = false) {
        LigneListing(rang++, "", "", false, false, trait = if (double) 2 else 1)
    }

    @Composable
    fun vide() = LigneListing(rang++, "", "", false, false)
}

/**
 * Feuille de listing informatique en continu : papier zébré vert,
 * bandes perforées à picots, police d'imprimante, bas de feuille déchiré.
 */
@Composable
fun PapierListing(modifier: Modifier = Modifier, fente: Boolean = true, contenu: @Composable Imprimante.() -> Unit) {
    Column(modifier.fillMaxWidth()) {
        if (fente) FenteImprimante()
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .shadow(6.dp, Dechirure)
                .clip(Dechirure)
                .drawWithCache {
                    val pas = PAS_PICOTS.toPx()
                    val m = MARGE_PICOTS.toPx()
                    val r = 3.4.dp.toPx()
                    onDrawBehind {
                        drawRect(Vintage.papier)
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
                .padding(top = 8.dp, bottom = 22.dp),
        ) {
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

@Composable
private fun LigneListing(
    rang: Int,
    gauche: String,
    droite: String,
    gras: Boolean,
    pointilles: Boolean,
    centre: String? = null,
    trait: Int = 0,
) {
    val zebre = (rang / 2) % 2 == 1
    val style = Vintage.listing.copy(fontWeight = if (gras) FontWeight.Bold else FontWeight.Normal)
    Row(
        Modifier
            .fillMaxWidth()
            .height(HAUTEUR_LIGNE)
            .drawBehind {
                if (zebre) drawRect(Vintage.bandeVerte)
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
        when {
            centre != null -> Text(centre, style = style, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            trait > 0 -> Unit
            else -> {
                Text(gauche, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (pointilles) Pointilles(Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
                if (droite.isNotEmpty()) Text(droite, style = style, maxLines = 1)
            }
        }
    }
}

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

/** Montant aligné « imprimante » : 1 234,50 */
fun montantListing(v: Double): String = fmtEuro(v).replace(' ', ' ').replace(' ', ' ')
