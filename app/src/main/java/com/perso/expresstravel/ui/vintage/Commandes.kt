/*
 * ─────────────────────────────────────────────────────────────────────────────
 * Commandes.kt — LES COMPOSANTS DU PUPITRE (couche « ui/vintage »)
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   Les « pièces » réutilisables des écrans :
 *   - ModuleRack / PlaqueLaiton : plaque d'acier rivetée avec titre en laiton ;
 *   - Emplacement / Rangee / Gravure : logement encastré étiqueté, rangée, texte gravé ;
 *   - BoutonAcier, Touches (A/B/C), Voyant : boutons mécaniques ;
 *   - BoutonLumineux, BoutonOuiNon, ZoneBouton : boutons de pupitre éclairés (RAZ, OUI/NON) ;
 *   - RubanDymo : saisie de texte façon étiqueteuse ;
 *   - CompteurMecanique : le total à cases qui roulent.
 *
 * MÉTHODE
 *   Chaque pièce est une fonction @Composable paramétrée. Les paramètres « contenu »
 *   de type `@Composable ColumnScope.() -> Unit` reçoivent un BLOC d'interface :
 *     ModuleRack("Trajet") { …ce qui est écrit ici s'affiche dans la plaque… }
 *   L'état « bouton enfoncé » vient d'un MutableInteractionSource (collectIsPressedAsState).
 *
 * DÉBOGAGE
 *   Une pièce mal alignée ? Ses tailles fixes (dp) sont en tête de fonction ou en constantes
 *   (HAUTEUR_LOGEMENT, LARGEUR_ZONE_BOUTON, RETRAIT_ZONE_BOUTON).
 * ─────────────────────────────────────────────────────────────────────────────
 */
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Module de rack : plaque d'acier rivetée avec plaque de titre en laiton.
 * @param graine   motif des stries (par défaut : longueur du titre, pour varier d'un module à l'autre)
 * @param contenu  bloc d'interface affiché dans la plaque ; `ColumnScope.` permet d'y utiliser
 *                 les réglages propres aux colonnes (ex. Modifier.align(…))
 */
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
        contenu() // on « appelle » le bloc reçu : son contenu s'affiche ici
    }
}

/** Plaquette de titre en laiton, texte gravé (ombre dorée en dessous). */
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
    unite: String? = null, // null = pas d'unité affichée
    /** Le logement occupe toute la largeur de l'emplacement (tambour étiré). */
    remplir: Boolean = false,
    contenu: @Composable RowScope.() -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(etiquette.uppercase(), style = Vintage.grave)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                // Modifier choisi par un `if` : étiré (weight) ou à sa taille naturelle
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

/**
 * Rangée qui passe à la ligne sur les petits écrans.
 * FlowRow place les éléments côte à côte et passe à la ligne suivante quand la place manque.
 * @OptIn : FlowRow était marqué « expérimental » ; on accepte explicitement de l'utiliser.
 */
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

/**
 * Bouton-poussoir en acier (Enregistrer, Partager, Ouvrir…).
 * @param actif faux : bouton grisé, ne réagit pas
 * @param base  couleur du métal (acier, laiton…)
 */
@Composable
fun BoutonAcier(
    texte: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    actif: Boolean = true,
    base: Color = Vintage.acierMoyen,
) {
    // Source d'interactions : permet de savoir si le doigt est posé sur le bouton (presse = true)
    val source = remember { MutableInteractionSource() }
    val presse by source.collectIsPressedAsState()
    val haptique = LocalHapticFeedback.current
    Box(
        modifier
            .height(48.dp) // 48 dp : taille minimale recommandée pour un doigt
            .offset(y = if (presse) 1.5.dp else 0.dp)
            .relief(presse, if (actif) base else Vintage.acierSombre)
            // clickable(source, null, …) : null = pas d'effet d'onde standard, on dessine notre propre effet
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

/**
 * Voyant lumineux (ambre allumé / éteint).
 * Canvas : zone de dessin libre de 10 × 10 dp ; `center` = son centre, `size` = sa taille.
 */
@Composable
fun Voyant(allume: Boolean, modifier: Modifier = Modifier, couleur: Color = Vintage.ambre) {
    Canvas(modifier.size(10.dp)) {
        val r = size.minDimension / 2
        // halo autour du voyant allumé
        if (allume) drawCircle(Brush.radialGradient(listOf(couleur.copy(alpha = 0.6f), Color.Transparent), radius = r * 2.2f), r * 2.2f)
        drawCircle(Color.Black.copy(alpha = 0.7f), r) // sertissage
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

/** Rangée de touches « piano » : une seule enfoncée à la fois (sélecteur d'option A/B/C). */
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
                    .padding(top = if (sel) 3.dp else 0.dp) // touche enfoncée = plus basse
                    .relief(sel, if (sel) Vintage.ivoire else Color(0xFFE4DDC8), 3.dp)
                    .clickable(role = Role.RadioButton) {
                        if (!sel) haptique.performHapticFeedback(HapticFeedbackType.LongPress)
                        onChoix(o)
                    }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween, // voyant en haut, texte en bas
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

/**
 * Ruban d'étiqueteuse Dymo pour le texte libre (client / chantier).
 * BasicTextField : champ de saisie « nu » (sans le décor Material), dont on dessine nous-mêmes le fond.
 */
@Composable
fun RubanDymo(valeur: String, onValeur: (String) -> Unit, indication: String, modifier: Modifier = Modifier) {
    // lettres blanches « en relief » : ombre noire décalée vers le HAUT (inverse de la gravure)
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
        onValueChange = { onValeur(it.uppercase()) }, // tout est mis en majuscules, comme une Dymo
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
        // decorationBox : ce qui entoure le texte saisi ; ici, l'indication grise quand le champ est vide
        decorationBox = { champ ->
            Box {
                if (valeur.isEmpty()) Text(indication.uppercase(), style = style.copy(color = Color(0xFF77777C), shadow = null))
                champ() // le texte saisi lui-même
            }
        },
    )
}

/**
 * Compteur mécanique : chaque caractère est une case de tambour
 * qui « roule » quand la valeur change.
 * AnimatedContent : quand `ch` change, l'ancien caractère sort par le haut et le nouveau entre par le bas.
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
        texte.forEachIndexed { i, ch -> // pour chaque caractère du texte (ex. "00198,50")
            val chiffre = ch.isDigit() // la virgule n'a pas de case de tambour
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
                        // entrée : glisse depuis le bas (+hauteur) ; sortie : part vers le haut (-hauteur)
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

/** Espace vertical de h dp (utilitaire). */
@Composable
fun EspaceV(h: Int) = Spacer(Modifier.height(h.dp))

/** Couleurs des boutons lumineux. */
val VERT_LUMINEUX = Color(0xFF22B84A)
val ROUGE_LUMINEUX = Color(0xFFE0301E)

/**
 * Bouton-poussoir lumineux (voyant de pupitre) : lentille colorée dans une lunette noire,
 * halo autour, texte blanc éclairé. Enfoncé : il descend, s'assombrit, le texte change de teinte,
 * et prend `couleurEnfonce` tant que le doigt reste dessus.
 * @param couleurEnfonce couleur pendant l'appui (RAZ : rouge → vert) ; null = même couleur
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
    // animateColorAsState : la couleur glisse en douceur vers la cible au lieu de changer d'un coup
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
                // halo lumineux autour du bouton (dessiné en dehors de ses bords : topLeft négatif)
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
                val i = 3.5.dp.toPx() // épaisseur de la lunette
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
                // lueur du texte : ombre floue (rayon 14) centrée sur les lettres
                shadow = Shadow(if (presse) cible else Color.White.copy(alpha = 0.85f), Offset.Zero, if (presse) 6f else 14f),
            ),
        )
    }
}

/**
 * Bouton lumineux OUI (vert) / NON (rouge).
 * Chaque appui inverse la valeur : onChange(!actif) (« ! » = contraire d'un booléen).
 */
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
 * Écart ajouté entre l'étiquette et la zone du bouton. La zone (90 dp) laisse déjà 7 dp de chaque
 * côté du bouton (76 dp) ; à droite s'ajoute le retrait de 12 dp jusqu'à la bordure du cadre.
 * Avec 12 dp ici, l'étiquette est à 7 + 12 = 19 dp du bouton, juste au-delà de son halo (9 dp) :
 * la même distance qu'entre le bouton et la bordure à sa droite.
 */
val ECART_ETIQUETTE_BOUTON = RETRAIT_ZONE_BOUTON

/**
 * Zone de bouton à placer dans un `Row(verticalAlignment = Alignment.Bottom)` à droite d'un
 * Emplacement : colonne de largeur fixe calée à droite (même verticale pour RAZ et OUI/NON),
 * bouton aligné sur le milieu du tambour. L'étiquette éventuelle est À GAUCHE du bouton,
 * centrée sur sa hauteur et calée à droite, à la limite du halo (voir ECART_ETIQUETTE_BOUTON).
 *
 * `centre = true` : bouton au milieu de la zone (Réglages › Véhicule), étiquette toujours à sa gauche.
 *
 * `RowScope.ZoneBouton` : utilisable seulement DANS un Row (car elle utilise Modifier.weight).
 */
@Composable
fun RowScope.ZoneBouton(etiquette: String? = null, centre: Boolean = false, bouton: @Composable () -> Unit) {
    // Toujours deux lignes : le 1er mot au-dessus, le reste dessous (« PROPRE » / « COÛT »,
    // « TEMPS » / « / KM »).
    val lignes = etiquette?.uppercase()?.let { t ->
        if (' ' in t) t.substringBefore(' ') + "\n" + t.substringAfter(' ') else t
    }
    // Layout « fait main » : on décide nous-mêmes de la mesure et de la place de chaque élément.
    // weight(1f) : la zone prend toute la place libre de la rangée, le bouton est poussé à droite.
    Layout(
        modifier = Modifier.weight(1f),
        content = {
            // boîte de la hauteur d'un logement de tambour, bouton centré dedans (1er élément)
            Box(Modifier.width(LARGEUR_ZONE_BOUTON).height(HAUTEUR_LOGEMENT), contentAlignment = Alignment.Center) { bouton() }
            // étiquette éventuelle (2e élément) ; softWrap = false : pas de retour à la ligne automatique
            if (lignes != null) Text(lignes, style = Vintage.grave, textAlign = TextAlign.Center, softWrap = false)
        },
    ) { elements, contraintes ->
        val bouton = elements[0].measure(contraintes.copy(minWidth = 0, minHeight = 0))
        // Constraints() = aucune limite : le texte prend TOUJOURS sa largeur naturelle, il ne peut
        // donc jamais être écrit lettre par lettre, quelle que soit la place laissée par la rangée.
        val texte = elements.getOrNull(1)?.measure(Constraints())
        val ecart = ECART_ETIQUETTE_BOUTON.roundToPx()
        val largeur = if (contraintes.hasBoundedWidth) contraintes.maxWidth
                      else bouton.width + (texte?.let { it.width + ecart } ?: 0)
        val hauteur = maxOf(bouton.height, texte?.height ?: 0).coerceAtLeast(contraintes.minHeight)
        layout(largeur, hauteur) {
            // centre = true : bouton au milieu de la zone ; sinon calé à droite (verticale de RAZ)
            val xBouton = if (centre) (largeur - bouton.width) / 2 else largeur - bouton.width
            bouton.place(xBouton, (hauteur - bouton.height) / 2)
            // à gauche du bouton, centré sur sa hauteur ; s'il manque de place, il déborde à gauche
            texte?.place(xBouton - ecart - texte.width, (hauteur - texte.height) / 2)
        }
    }
}
