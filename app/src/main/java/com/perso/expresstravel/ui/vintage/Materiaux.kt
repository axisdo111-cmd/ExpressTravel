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

/** Palette « atelier » : acier, laiton, ivoire, encre et papier listing. */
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

    /** Texte gravé dans le métal (ombre claire en dessous). */
    val grave = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 11.sp,
        letterSpacing = 1.8.sp,
        color = gravure,
        shadow = Shadow(Color.White.copy(alpha = 0.55f), Offset(0f, 1.6f), 0f),
    )

    /** Chiffres des tambours. */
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

/** Plaque d'acier brossé (dégradé + stries horizontales aléatoires mais stables). */
fun Modifier.acierBrosse(
    clair: Color = Vintage.acierClair,
    sombre: Color = Vintage.acierMoyen,
    rayon: Dp = 6.dp,
    graine: Int = 7,
): Modifier = drawWithCache {
    val r = Random(graine)
    val stries = Path()
    var y = 0f
    while (y < size.height) {
        val x0 = r.nextFloat() * size.width * 0.3f
        val x1 = x0 + size.width * (0.4f + r.nextFloat() * 0.6f)
        stries.moveTo(x0, y)
        stries.lineTo(x1.coerceAtMost(size.width), y)
        y += 1.2f + r.nextFloat() * 2.2f
    }
    val fondBrush = Brush.linearGradient(
        listOf(clair, sombre, clair.copy(alpha = 1f), sombre),
        start = Offset.Zero, end = Offset(size.width, size.height),
    )
    val cr = CornerRadius(rayon.toPx())
    onDrawBehind {
        drawRoundRect(fondBrush, cornerRadius = cr)
        drawPath(stries, Color.White.copy(alpha = 0.10f), style = Stroke(width = 0.8f))
        // biseau : lumière en haut, ombre en bas
        drawRoundRect(Color.White.copy(alpha = 0.6f), cornerRadius = cr, style = Stroke(1.2.dp.toPx()), size = Size(size.width, size.height - 1.dp.toPx()))
        drawLine(Color.Black.copy(alpha = 0.45f), Offset(cr.x, size.height - 0.6f), Offset(size.width - cr.x, size.height - 0.6f), 1.5.dp.toPx())
    }
}

/** Fond de châssis : acier sombre micro-strié. */
fun Modifier.chassis(): Modifier = drawWithCache {
    val r = Random(3)
    val stries = Path()
    var y = 0f
    while (y < size.height) {
        stries.moveTo(0f, y); stries.lineTo(size.width, y)
        y += 1.5f + r.nextFloat() * 2.5f
    }
    val g = Brush.verticalGradient(listOf(Vintage.fondClair, Vintage.fond, Color(0xFF222428)))
    onDrawBehind {
        drawRect(g)
        drawPath(stries, Color.White.copy(alpha = 0.035f), style = Stroke(0.8f))
    }
}

/** Rivets aux quatre coins. */
fun Modifier.rivets(marge: Dp = 9.dp, rayon: Dp = 4.dp): Modifier = drawWithCache {
    val m = marge.toPx()
    val pts = listOf(Offset(m, m), Offset(size.width - m, m), Offset(m, size.height - m), Offset(size.width - m, size.height - m))
    onDrawWithContent {
        drawContent()
        pts.forEach { dessinerRivet(it, rayon.toPx()) }
    }
}

fun DrawScope.dessinerRivet(c: Offset, r: Float) {
    drawCircle(Color.Black.copy(alpha = 0.45f), r * 1.15f, c + Offset(r * 0.25f, r * 0.35f))
    drawCircle(
        Brush.radialGradient(
            listOf(Color.White, Vintage.acierClair, Vintage.acierSombre, Color(0xFF3B3F44)),
            center = c - Offset(r * 0.35f, r * 0.35f), radius = r * 1.5f,
        ),
        r, c,
    )
    drawCircle(Color.Black.copy(alpha = 0.25f), r, c, style = Stroke(0.8f))
}

/** Emplacement encastré dans la plaque (ombre portée intérieure). */
fun Modifier.encastre(rayon: Dp = 6.dp, couleur: Color = Vintage.creux): Modifier = drawWithCache {
    val cr = CornerRadius(rayon.toPx())
    val o = 7.dp.toPx()
    val haut = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent), 0f, o)
    val gauche = Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent), 0f, o * 0.7f)
    onDrawWithContent {
        drawRoundRect(couleur, cornerRadius = cr)
        drawContent()
        drawRoundRect(haut, cornerRadius = cr)
        drawRoundRect(gauche, cornerRadius = cr)
        // arête basse/droite éclairée : la plaque autour reçoit la lumière
        drawLine(Color.White.copy(alpha = 0.55f), Offset(cr.x, size.height), Offset(size.width - cr.x, size.height), 1.4.dp.toPx(), StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.3f), Offset(size.width, cr.y), Offset(size.width, size.height - cr.y), 1.dp.toPx(), StrokeCap.Round)
        drawRoundRect(Color.Black.copy(alpha = 0.7f), cornerRadius = cr, style = Stroke(1.dp.toPx()))
    }
}

/** Pièce en relief (bouton, touche) ; inversée si enfoncée. */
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

fun lerpCouleur(a: Color, b: Color, t: Float) = Color(
    a.red + (b.red - a.red) * t,
    a.green + (b.green - a.green) * t,
    a.blue + (b.blue - a.blue) * t,
    a.alpha + (b.alpha - a.alpha) * t,
)
