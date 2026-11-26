package com.perso.expresstravel.ui.vintage

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Module de rack : plaque d'acier rivetée avec plaque de titre en laiton. */
@Composable
fun ModuleRack(titre: String, graine: Int = titre.length, contenu: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .acierBrosse(graine = graine)
            .rivets()
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PlaqueLaiton(titre, Modifier.align(Alignment.CenterHorizontally))
        contenu()
    }
}

@Composable
fun PlaqueLaiton(texte: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .relief(false, Vintage.laiton, 3.dp)
            .padding(horizontal = 14.dp, vertical = 4.dp),
    ) {
        Text(
            texte.uppercase(),
            style = Vintage.grave.copy(fontSize = 12.sp, letterSpacing = 3.sp, color = Color(0xFF3A2C10),
                shadow = Shadow(Vintage.laitonClair, Offset(0f, 1.5f), 0f)),
        )
    }
}

/** Emplacement de saisie : étiquette gravée + logement encastré + unité. */
@Composable
fun Emplacement(
    etiquette: String,
    modifier: Modifier = Modifier,
    unite: String? = null,
    /** Le logement occupe toute la largeur de l'emplacement (tambour étiré). */
    remplir: Boolean = false,
    contenu: @Composable RowScope.() -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(etiquette.uppercase(), style = Vintage.grave)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                (if (remplir) Modifier.weight(1f) else Modifier)
                    .encastre()
                    .padding(horizontal = 7.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = contenu,
            )
            if (unite != null) {
                Spacer(Modifier.width(8.dp))
                Text(unite, style = Vintage.grave.copy(fontSize = 14.sp, letterSpacing = 0.5.sp))
            }
        }
    }
}

/** Rangée qui passe à la ligne sur les petits écrans. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Rangee(contenu: @Composable FlowRowScope.() -> Unit) =
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = contenu,
    )

/** Petit texte gravé explicatif. */
@Composable
fun Gravure(texte: String, modifier: Modifier = Modifier) =
    Text(texte, style = Vintage.grave.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 0.3.sp, color = Color(0xFF34383D)), modifier = modifier)

/** Bouton-poussoir en acier. */
@Composable
fun BoutonAcier(
    texte: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    actif: Boolean = true,
    base: Color = Vintage.acierMoyen,
) {
    val source = remember { MutableInteractionSource() }
    val presse by source.collectIsPressedAsState()
    val haptique = LocalHapticFeedback.current
    Box(
        modifier
            .height(48.dp)
            .offset(y = if (presse) 1.5.dp else 0.dp)
            .relief(presse, if (actif) base else Vintage.acierSombre)
            .clickable(source, null, enabled = actif, role = Role.Button) {
                haptique.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(texte.uppercase(), style = Vintage.grave.copy(fontSize = 13.sp, color = if (actif) Vintage.gravure else Color(0xFF55595E)), textAlign = TextAlign.Center)
    }
}

/** Voyant lumineux (ambre allumé / éteint). */
@Composable
fun Voyant(allume: Boolean, modifier: Modifier = Modifier, couleur: Color = Vintage.ambre) {
    Canvas(modifier.size(10.dp)) {
        val r = size.minDimension / 2
        if (allume) drawCircle(Brush.radialGradient(listOf(couleur.copy(alpha = 0.6f), Color.Transparent), radius = r * 2.2f), r * 2.2f)
        drawCircle(Color.Black.copy(alpha = 0.7f), r)
        drawCircle(
            Brush.radialGradient(
                if (allume) listOf(Color.White, couleur, lerpCouleur(couleur, Color.Black, 0.5f))
                else listOf(Color(0xFF6A5A3A), Color(0xFF3A3020), Color(0xFF1E1A12)),
                center = center - Offset(r * 0.3f, r * 0.3f), radius = r * 1.2f,
            ),
            r * 0.8f,
        )
    }
}

/** Rangée de touches « piano » : une seule enfoncée à la fois. */
@Composable
fun <T> Touches(options: List<T>, selection: T, libelle: (T) -> String, onChoix: (T) -> Unit, modifier: Modifier = Modifier) {
    val haptique = LocalHapticFeedback.current
    Row(
        modifier
            .fillMaxWidth()
            .encastre(4.dp)
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        options.forEach { o ->
            val sel = o == selection
            Column(
                Modifier
                    .weight(1f)
                    .height(58.dp)
                    .padding(top = if (sel) 3.dp else 0.dp)
                    .relief(sel, if (sel) Vintage.ivoire else Color(0xFFE4DDC8), 3.dp)
                    .clickable(role = Role.RadioButton) {
                        if (!sel) haptique.performHapticFeedback(HapticFeedbackType.LongPress)
                        onChoix(o)
                    }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Voyant(sel)
                Text(
                    libelle(o),
                    style = Vintage.grave.copy(fontSize = 12.sp, letterSpacing = 1.sp, color = Color(0xFF2A2418)),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Ruban d'étiqueteuse Dymo pour le texte libre (client / chantier). */
@Composable
fun RubanDymo(valeur: String, onValeur: (String) -> Unit, indication: String, modifier: Modifier = Modifier) {
    val style = androidx.compose.ui.text.TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        letterSpacing = 2.5.sp,
        color = Color(0xFFF3F3F3),
        shadow = Shadow(Color.Black, Offset(0f, -1.2f), 0f),
    )
    BasicTextField(
        value = valeur,
        onValueChange = { onValeur(it.uppercase()) },
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(Vintage.ambre),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val cr = CornerRadius(2.dp.toPx())
                drawRoundRect(Color.Black.copy(alpha = 0.5f), topLeft = Offset(0f, 2.dp.toPx()), size = size, cornerRadius = cr)
                drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF34343A), Vintage.dymo, Color(0xFF0E0E10))), cornerRadius = cr)
                // stries du ruban plastique
                var y = 3.dp.toPx()
                while (y < size.height) {
                    drawLine(Color.White.copy(alpha = 0.04f), Offset(0f, y), Offset(size.width, y), 1f)
                    y += 3.dp.toPx()
                }
                drawRoundRect(Color.White.copy(alpha = 0.12f), cornerRadius = cr, style = Stroke(1f))
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        decorationBox = { champ ->
            Box {
                if (valeur.isEmpty()) Text(indication.uppercase(), style = style.copy(color = Color(0xFF77777C), shadow = null))
                champ()
            }
        },
    )
}

/**
 * Compteur mécanique : chaque caractère est une case de tambour
 * qui « roule » quand la valeur change.
 */
@Composable
fun CompteurMecanique(texte: String, modifier: Modifier = Modifier, taille: Int = 22) {
    Row(
        modifier
            .encastre(4.dp)
            .padding(horizontal = 5.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        texte.forEachIndexed { i, ch ->
            val chiffre = ch.isDigit()
            Box(
                Modifier
                    .widthIn(min = if (chiffre) (taille * 0.72f).dp else 0.dp)
                    .height((taille * 1.45f).dp)
                    .drawBehind {
                        if (chiffre) {
                            drawRect(Color(0xFF1B1C1F))
                            drawRect(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.8f), 0.35f to Color.Transparent,
                                    0.65f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f),
                                )
                            )
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut())
                    },
                    label = "case$i",
                ) { c ->
                    Text(
                        c.toString(),
                        style = Vintage.tambour.copy(fontSize = taille.sp),
                        color = Vintage.ivoire,
                    )
                }
            }
        }
    }
}

@Composable
fun EspaceV(h: Int) = Spacer(Modifier.height(h.dp))

val VERT_LUMINEUX = Color(0xFF22B84A)
val ROUGE_LUMINEUX = Color(0xFFE0301E)

/**
 * Bouton-poussoir lumineux (voyant de pupitre) : lentille colorée dans une lunette noire,
 * halo autour, texte blanc éclairé. Enfoncé : il descend, s'assombrit, le texte change de teinte,
 * et prend `couleurEnfonce` tant que le doigt reste dessus.
 */
@Composable
fun BoutonLumineux(
    texte: String,
    couleur: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    couleurEnfonce: Color? = null,
    description: String = texte,
) {
    val source = remember { MutableInteractionSource() }
    val presse by source.collectIsPressedAsState()
    val haptique = LocalHapticFeedback.current
    val cible = if (presse && couleurEnfonce != null) couleurEnfonce else couleur
    val teinte by androidx.compose.animation.animateColorAsState(
        if (presse) lerpCouleur(cible, Color.Black, 0.18f) else cible, label = "teinte",
    )
    Box(
        modifier
            .size(width = 76.dp, height = 48.dp)
            .offset(y = if (presse) 2.dp else 0.dp)
            .drawBehind {
                val r = CornerRadius(8.dp.toPx())
                val halo = 9.dp.toPx()
                // halo lumineux autour du bouton
                drawRoundRect(
                    Brush.radialGradient(listOf(teinte.copy(alpha = if (presse) 0.35f else 0.55f), Color.Transparent), center, size.maxDimension * 0.75f),
                    topLeft = Offset(-halo, -halo),
                    size = androidx.compose.ui.geometry.Size(size.width + 2 * halo, size.height + 2 * halo),
                    cornerRadius = CornerRadius(14.dp.toPx()),
                )
                if (!presse) drawRoundRect(Color.Black.copy(alpha = 0.55f), topLeft = Offset(0f, 3.dp.toPx()), size = size, cornerRadius = r)
                // lunette métallique noire
                drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF4A4D52), Color(0xFF111214))), cornerRadius = r)
                // lentille colorée
                val i = 3.5.dp.toPx()
                val lentille = androidx.compose.ui.geometry.Size(size.width - 2 * i, size.height - 2 * i)
                drawRoundRect(
                    Brush.verticalGradient(
                        listOf(lerpCouleur(teinte, Color.White, if (presse) 0.12f else 0.38f), teinte, lerpCouleur(teinte, Color.Black, 0.4f)),
                        i, size.height - i,
                    ),
                    topLeft = Offset(i, i), size = lentille, cornerRadius = CornerRadius(5.dp.toPx()),
                )
                // reflet du verre
                drawRoundRect(
                    Color.White.copy(alpha = if (presse) 0.06f else 0.28f),
                    topLeft = Offset(i + 3.dp.toPx(), i + 2.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(lentille.width - 6.dp.toPx(), lentille.height * 0.36f),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
            }
            .clickable(source, null, role = Role.Button) {
                haptique.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            texte,
            style = androidx.compose.ui.text.TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                letterSpacing = 2.sp,
                color = if (presse) Color(0xFFFFF1C2) else Color.White,
                // lueur du texte
                shadow = Shadow(if (presse) cible else Color.White.copy(alpha = 0.85f), Offset.Zero, if (presse) 6f else 14f),
            ),
        )
    }
}

/** Bouton lumineux OUI (vert) / NON (rouge). */
@Composable
fun BoutonOuiNon(actif: Boolean, onChange: (Boolean) -> Unit, description: String) =
    BoutonLumineux(
        texte = if (actif) "OUI" else "NON",
        couleur = if (actif) VERT_LUMINEUX else ROUGE_LUMINEUX,
        onClick = { onChange(!actif) },
        description = "$description : ${if (actif) "oui" else "non"}",
    )

/** Hauteur du logement d'un tambour : 3 crans de 30 dp + 2 × 6 dp de marge. */
val HAUTEUR_LOGEMENT = 102.dp

/** Largeur de la colonne des boutons, calée à droite : tous les boutons sont à la même verticale. */
val LARGEUR_ZONE_BOUTON = 90.dp

/** Retrait à droite des modules pour s'aligner sur les boutons des sous-plaques (padding 12 dp). */
val RETRAIT_ZONE_BOUTON = 12.dp

/**
 * Zone de bouton à placer dans un `Row(verticalAlignment = Alignment.Bottom)` à droite d'un
 * Emplacement : colonne de largeur fixe calée à droite (même verticale pour RAZ et OUI/NON),
 * bouton aligné sur le milieu du tambour ; l'étiquette éventuelle est au niveau de celle du tambour.
 */
@Composable
fun RowScope.ZoneBouton(etiquette: String? = null, bouton: @Composable () -> Unit) {
    Spacer(Modifier.weight(1f))
    Column(
        Modifier.width(LARGEUR_ZONE_BOUTON),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (etiquette != null) Text(etiquette.uppercase(), style = Vintage.grave, textAlign = TextAlign.Center)
        Box(Modifier.fillMaxWidth().height(HAUTEUR_LOGEMENT), contentAlignment = Alignment.Center) { bouton() }
    }
}
