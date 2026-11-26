/*
 * ─────────────────────────────────────────────────────────────────────────────
 * Materiaux.kt — LES MATIÈRES DU DESIGN VINTAGE (couche « ui/vintage »)
 * ─────────────────────────────────────────────────────────────────────────────
 * RÔLE
 *   - Vintage : la palette de couleurs et les styles de texte (gravé, tambour, listing).
 *   - Des « Modifier » maison qui PEIGNENT une matière derrière un élément :
 *       acierBrosse() plaque d'acier, chassis() fond sombre, rivets() 4 rivets,
 *       encastre() logement en creux, relief() bouton bombé ou enfoncé.
 *
 * MÉTHODE
 *   Un Modifier se chaîne sur n'importe quel élément Compose : Modifier.acierBrosse().rivets().
 *   drawWithCache { … onDrawBehind { … } } : on PRÉPARE une fois les objets coûteux
 *   (tracés, dégradés) puis on DESSINE à chaque affichage avec l'API Canvas :
 *   drawRect, drawRoundRect, drawCircle, drawLine, drawPath.
 *   Coordonnées en pixels : (0,0) = coin haut-gauche ; x vers la droite, y vers le bas.
 *   x.dp.toPx() convertit une taille en dp (indépendante de l'écran) en pixels réels.
 *
 * DÉBOGAGE
 *   Une couleur à changer partout ? → objet Vintage. Un effet trop marqué ? → les valeurs
 *   alpha (opacité de 0 = transparent à 1 = opaque) dans la fonction concernée.
 * ─────────────────────────────────────────────────────────────────────────────
 */
package com.perso.expresstravel.ui.vintage

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

/**
 * Palette « atelier » : acier, laiton, ivoire, encre et papier listing.
 * Color(0xFFD3D7DC) : couleur en hexadécimal 0xAARRGGBB (AA = opacité FF, puis rouge, vert, bleu).
 */
object Vintage {
    val acierClair = Color(0xFFD3D7DC)
    val acierMoyen = Color(0xFFA3A9B0)
    val acierSombre = Color(0xFF6B7178)
    val fond = Color(0xFF2B2E33)
    val fondClair = Color(0xFF3A3E44)
    val creux = Color(0xFF131518)
    val ivoire = Color(0xFFEFE6CF)
    val rouge = Color(0xFFB0281F)
    val ambre = Color(0xFFFFB12B)
    val laiton = Color(0xFFB8964F)
    val laitonClair = Color(0xFFE2C98A)
    val gravure = Color(0xFF2A2D31)
    val papier = Color(0xFFF7F4EA)
    val bandeVerte = Color(0xFFDCEBD5)
    val encre = Color(0xFF2B3140)
    val dymo = Color(0xFF1C1C1E)

    /**
     * Texte gravé dans le métal (ombre claire en dessous).
     * L'illusion du creux vient de l'ombre BLANCHE décalée de 1,6 px vers le bas.
     */
    val grave = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 11.sp, // sp : unité de texte qui suit le réglage « taille de police » du téléphone
        letterSpacing = 1.8.sp,
        color = gravure,
        shadow = Shadow(Color.White.copy(alpha = 0.55f), Offset(0f, 1.6f), 0f),
    )

    /** Chiffres des tambours (police à chasse fixe : tous les chiffres ont la même largeur). */
    val tambour = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
    )

    /** Impression matricielle du listing. */
    val listing = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 12.5.sp,
        letterSpacing = 0.2.sp,
        color = encre,
    )
}

/**
 * Plaque d'acier brossé (dégradé + stries horizontales aléatoires mais stables).
 * `fun Modifier.acierBrosse(…)` : fonction d'EXTENSION, elle s'ajoute aux Modifier existants.
 * `graine` : point de départ du hasard ; même graine = mêmes stries à chaque affichage (pas de scintillement).
 */
fun Modifier.acierBrosse(
    clair: Color = Vintage.acierClair,
    sombre: Color = Vintage.acierMoyen,
    rayon: Dp = 6.dp,
    graine: Int = 7,
): Modifier = drawWithCache {
    // ── Préparation (refaite seulement si la taille change) ──
    val r = Random(graine)
    val stries = Path() // un tracé regroupant toutes les rayures
    var y = 0f
    while (y < size.height) {
        // rayure de longueur et de position aléatoires, sur la ligne y
        val x0 = r.nextFloat() * size.width * 0.3f
        val x1 = x0 + size.width * (0.4f + r.nextFloat() * 0.6f)
        stries.moveTo(x0, y)
        stries.lineTo(x1.coerceAtMost(size.width), y)
        y += 1.2f + r.nextFloat() * 2.2f // écart irrégulier entre les rayures
    }
    // dégradé en diagonale (coin haut-gauche → coin bas-droit) qui imite les reflets du métal
    val fondBrush = Brush.linearGradient(
        listOf(clair, sombre, clair.copy(alpha = 1f), sombre),
        start = Offset.Zero, end = Offset(size.width, size.height),
    )
    val cr = CornerRadius(rayon.toPx())
    // ── Dessin (derrière le contenu de l'élément) ──
    onDrawBehind {
        drawRoundRect(fondBrush, cornerRadius = cr)
        drawPath(stries, Color.White.copy(alpha = 0.10f), style = Stroke(width = 0.8f))
        // biseau : lumière en haut, ombre en bas
        drawRoundRect(Color.White.copy(alpha = 0.6f), cornerRadius = cr, style = Stroke(1.2.dp.toPx()), size = Size(size.width, size.height - 1.dp.toPx()))
        drawLine(Color.Black.copy(alpha = 0.45f), Offset(cr.x, size.height - 0.6f), Offset(size.width - cr.x, size.height - 0.6f), 1.5.dp.toPx())
    }
}

/** Fond de châssis : acier sombre micro-strié (fond des écrans et de la plaque TOTAL). */
fun Modifier.chassis(): Modifier = drawWithCache {
    val r = Random(3)
    val stries = Path()
    var y = 0f
    while (y < size.height) {
        stries.moveTo(0f, y); stries.lineTo(size.width, y) // « ; » permet deux instructions sur une ligne
        y += 1.5f + r.nextFloat() * 2.5f
    }
    val g = Brush.verticalGradient(listOf(Vintage.fondClair, Vintage.fond, Color(0xFF222428)))
    onDrawBehind {
        drawRect(g)
        drawPath(stries, Color.White.copy(alpha = 0.035f), style = Stroke(0.8f))
    }
}

/**
 * Rivets aux quatre coins.
 * onDrawWithContent : on dessine d'abord le contenu (drawContent), puis les rivets PAR-DESSUS.
 */
fun Modifier.rivets(marge: Dp = 9.dp, rayon: Dp = 4.dp): Modifier = drawWithCache {
    val m = marge.toPx()
    // positions des 4 centres : haut-gauche, haut-droite, bas-gauche, bas-droite
    val pts = listOf(Offset(m, m), Offset(size.width - m, m), Offset(m, size.height - m), Offset(size.width - m, size.height - m))
    onDrawWithContent {
        drawContent()
        pts.forEach { dessinerRivet(it, rayon.toPx()) }
    }
}

/**
 * Dessine un rivet bombé de centre `c` et de rayon `r` (en pixels).
 * `DrawScope.` : fonction utilisable seulement à l'intérieur d'un bloc de dessin.
 */
fun DrawScope.dessinerRivet(c: Offset, r: Float) {
    // 1. ombre portée, décalée vers le bas-droite
    drawCircle(Color.Black.copy(alpha = 0.45f), r * 1.15f, c + Offset(r * 0.25f, r * 0.35f))
    // 2. tête bombée : dégradé circulaire dont le point lumineux est en haut à gauche
    drawCircle(
        Brush.radialGradient(
            listOf(Color.White, Vintage.acierClair, Vintage.acierSombre, Color(0xFF3B3F44)),
            center = c - Offset(r * 0.35f, r * 0.35f), radius = r * 1.5f,
        ),
        r, c,
    )
    // 3. fin contour sombre
    drawCircle(Color.Black.copy(alpha = 0.25f), r, c, style = Stroke(0.8f))
}

/**
 * Emplacement encastré dans la plaque (ombre portée intérieure).
 * Principe du creux : fond sombre + ombre en haut et à gauche + arêtes claires en bas et à droite
 * (la lumière vient du haut-gauche, comme partout dans l'application).
 */
fun Modifier.encastre(rayon: Dp = 6.dp, couleur: Color = Vintage.creux): Modifier = drawWithCache {
    val cr = CornerRadius(rayon.toPx())
    val o = 7.dp.toPx() // profondeur de l'ombre intérieure
    val haut = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent), 0f, o)
    val gauche = Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent), 0f, o * 0.7f)
    onDrawWithContent {
        drawRoundRect(couleur, cornerRadius = cr) // fond du logement
        drawContent()                             // le contenu (tambours…)
        drawRoundRect(haut, cornerRadius = cr)    // ombres PAR-DESSUS le contenu → effet de profondeur
        drawRoundRect(gauche, cornerRadius = cr)
        // arête basse/droite éclairée : la plaque autour reçoit la lumière
        drawLine(Color.White.copy(alpha = 0.55f), Offset(cr.x, size.height), Offset(size.width - cr.x, size.height), 1.4.dp.toPx(), StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.3f), Offset(size.width, cr.y), Offset(size.width, size.height - cr.y), 1.dp.toPx(), StrokeCap.Round)
        drawRoundRect(Color.Black.copy(alpha = 0.7f), cornerRadius = cr, style = Stroke(1.dp.toPx()))
    }
}

/**
 * Pièce en relief (bouton, touche) ; inversée si enfoncée.
 * Relevée : clair en haut, sombre en bas + ombre portée. Enfoncée : dégradé inversé, sans ombre.
 */
fun Modifier.relief(enfonce: Boolean, base: Color = Vintage.acierMoyen, rayon: Dp = 6.dp): Modifier = drawWithCache {
    val cr = CornerRadius(rayon.toPx())
    val clair = lerpCouleur(base, Color.White, 0.45f)
    val sombre = lerpCouleur(base, Color.Black, 0.35f)
    val g = Brush.verticalGradient(if (enfonce) listOf(sombre, base, clair) else listOf(clair, base, sombre))
    onDrawBehind {
        if (!enfonce) drawRoundRect(Color.Black.copy(alpha = 0.5f), topLeft = Offset(0f, 2.dp.toPx()), size = size, cornerRadius = cr)
        drawRoundRect(g, cornerRadius = cr)
        drawRoundRect(
            if (enfonce) Color.Black.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.6f),
            cornerRadius = cr, style = Stroke(1.dp.toPx()),
        )
    }
}

/**
 * Mélange deux couleurs : t = 0 → a, t = 1 → b, t = 0,5 → moitié-moitié.
 * Sert à éclaircir (vers le blanc) ou assombrir (vers le noir) une couleur de base.
 */
fun lerpCouleur(a: Color, b: Color, t: Float) = Color(
    a.red + (b.red - a.red) * t,
    a.green + (b.green - a.green) * t,
    a.blue + (b.blue - a.blue) * t,
    a.alpha + (b.alpha - a.alpha) * t,
)
