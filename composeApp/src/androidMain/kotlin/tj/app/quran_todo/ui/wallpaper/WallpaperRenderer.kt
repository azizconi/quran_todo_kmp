package tj.app.quran_todo.ui.wallpaper

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import tj.app.quran_todo.ui.ayah.annotatedTranslation
import tj.app.quran_todo.ui.share.ShareCardContent
import tj.app.quran_todo.ui.share.ShareTemplate

/** The colours of one look of the wallpaper (ported from iOS `WallpaperCard.Palette`). */
private class Palette(val arabic: Color, val secondary: Color, val tertiary: Color, val accent: Color)

private fun palette(template: ShareTemplate): Palette = when (template) {
    ShareTemplate.DARK -> Palette(Color.White, Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.42f), Color.White)
    ShareTemplate.PAPER -> Palette(Color(0xFF1B1A17), Color(0xFF3F3C36), Color(0xFF8A8478), Color(0xFF8C6A1E))
    ShareTemplate.EMERALD -> Palette(
        Color(0xFFE3C278), Color(0xFFE3C278).copy(alpha = 0.78f), Color(0xFFE3C278).copy(alpha = 0.6f), Color(0xFFD6B25E),
    )
    ShareTemplate.ARABIC_ONLY -> Palette(
        Color(0xFFF1EBDC), Color(0xFFF1EBDC).copy(alpha = 0.7f), Color(0xFFF1EBDC).copy(alpha = 0.45f), Color(0xFFE3C278),
    )
    ShareTemplate.BLUR -> Palette(Color.White, Color.White.copy(alpha = 0.92f), Color.White.copy(alpha = 0.7f), Color.White)
    ShareTemplate.MINIMAL -> Palette(Color(0xFF5C5C5C), Color(0xFF8C8C8C), Color(0xFFB0B0B0), Color(0xFFB0B0B0))
}

/**
 * The picture of a wallpaper, drawn straight onto an [ImageBitmap] (like the card of the share sheet, so no window and no main thread
 * are needed). The layout is that of iOS `WallpaperCard`, in points of a 430 pt wide screen scaled to [widthPx]: no logo, only the name
 * of the app small at the bottom, the top third empty (the clock of the lock screen sits there), a thin frame and soft colour fields
 * are the only ornaments (no stars, no number rings). A long text shrinks the type until it fits, the text itself is never cut.
 */
internal object WallpaperRenderer {
    const val CardWidthPt = 430f
    const val CardHeightPt = 932f

    /** 9:19.5 like the card of iOS; used for the preview and the thumbnails. */
    const val CardRatio = CardWidthPt / CardHeightPt

    private const val TopShare = 0.34f
    private const val BottomPt = 88f
    private const val SignatureBottomPt = 44f

    fun render(
        content: ShareCardContent,
        template: ShareTemplate,
        quranLabel: String,
        arabicFont: FontFamily,
        uiFont: FontFamily,
        measurer: TextMeasurer,
        widthPx: Int,
        heightPx: Int,
    ): ImageBitmap {
        val k = widthPx / CardWidthPt
        val density = Density(1f, 1f)
        val pal = palette(template)
        val w = widthPx.toFloat()
        val h = heightPx.toFloat()
        val padPx = (if (template == ShareTemplate.EMERALD) 52f else 40f) * k
        val colW = w - 2 * padPx
        val translationText = content.translationFor(template)?.takeIf { it.isNotEmpty() }
        val ref = content.reference("-")
        val arabicLength = content.arabic.length
        val minimal = template == ShareTemplate.MINIMAL

        fun layout(text: AnnotatedString, style: TextStyle): TextLayoutResult = measurer.measure(
            text = text,
            style = style,
            constraints = Constraints(minWidth = colW.toInt(), maxWidth = colW.toInt()),
            layoutDirection = LayoutDirection.Ltr,
            density = density,
        )

        fun ui(weight: FontWeight, pt: Float, color: Color, spacingPt: Float, align: TextAlign = TextAlign.Center) = TextStyle(
            fontFamily = uiFont, fontWeight = weight, fontSize = (pt * k).sp, letterSpacing = (spacingPt * k).sp, color = color, textAlign = align,
        )

        // The base sizes in points per look (iOS values).
        val arabicBase = when (template) {
            ShareTemplate.DARK -> 30f
            ShareTemplate.PAPER -> 42f
            ShareTemplate.EMERALD -> 38f
            ShareTemplate.ARABIC_ONLY -> 56f
            ShareTemplate.BLUR -> 38f
            ShareTemplate.MINIMAL -> 32f
        }
        val arabicFloor = if (template == ShareTemplate.ARABIC_ONLY) 0.4f else 0.45f
        val fitFactor = if (arabicLength <= 60) 1f else minOf(1f, maxOf(arabicFloor, 60f / arabicLength + 0.25f))
        val arabicGap = when (template) {
            ShareTemplate.DARK, ShareTemplate.MINIMAL -> 26f
            ShareTemplate.ARABIC_ONLY -> 0f
            else -> 24f
        }
        val translationPt = when (template) {
            ShareTemplate.DARK -> 12.5f
            ShareTemplate.PAPER -> 16f
            ShareTemplate.EMERALD -> 15f
            ShareTemplate.BLUR -> 16f
            ShareTemplate.MINIMAL -> 15f
            ShareTemplate.ARABIC_ONLY -> 0f
        }
        val translationWeight = if (template == ShareTemplate.DARK || template == ShareTemplate.BLUR) FontWeight.Medium else FontWeight.Normal
        val refText = when (template) {
            ShareTemplate.DARK -> "${quranLabel.uppercase()} $ref"
            ShareTemplate.PAPER, ShareTemplate.ARABIC_ONLY -> ref
            else -> "$quranLabel $ref"
        }
        val refPt = when (template) {
            ShareTemplate.DARK, ShareTemplate.ARABIC_ONLY, ShareTemplate.MINIMAL -> 11f
            else -> 12f
        }
        val refSpacing = when (template) {
            ShareTemplate.DARK -> 2.2f
            ShareTemplate.ARABIC_ONLY -> 2f
            ShareTemplate.MINIMAL -> 1.2f
            else -> 1.4f
        }
        val refGap = when (template) {
            ShareTemplate.DARK -> 26f
            ShareTemplate.ARABIC_ONLY -> 30f
            ShareTemplate.MINIMAL -> 18f
            else -> 22f
        }
        val refColor = when (template) {
            ShareTemplate.EMERALD -> pal.accent.copy(alpha = 0.85f)
            else -> pal.tertiary
        }

        val topPx = h * TopShare
        val availablePx = h - topPx - BottomPt * k

        class Built(val arabic: TextLayoutResult, val translation: TextLayoutResult?, val reference: TextLayoutResult, val height: Float)

        fun build(scale: Float): Built {
            val arabicPx = arabicBase * fitFactor * scale * k
            val arabic = layout(
                AnnotatedString(content.arabic.trim()),
                TextStyle(
                    fontFamily = arabicFont,
                    fontSize = arabicPx.sp,
                    lineHeight = (arabicPx * 1.9f).sp,
                    textAlign = if (minimal) TextAlign.Right else TextAlign.Center,
                    textDirection = TextDirection.Rtl,
                    color = pal.arabic,
                ),
            )
            val translation = translationText?.let {
                val px = translationPt * scale * k
                layout(
                    annotatedTranslation(content, px, pal.tertiary),
                    ui(translationWeight, translationPt * scale, pal.secondary, if (template == ShareTemplate.DARK) 0.6f else 0f, if (minimal) TextAlign.Left else TextAlign.Center)
                        .copy(lineHeight = (px * 1.45f).sp),
                )
            }
            val reference = layout(
                AnnotatedString(refText),
                ui(FontWeight.SemiBold, refPt, refColor, refSpacing, if (minimal) TextAlign.Left else TextAlign.Center),
            )
            var total = arabic.size.height.toFloat()
            if (translation != null) total += arabicGap * k + translation.size.height
            total += refGap * k + reference.size.height
            return Built(arabic, translation, reference, total)
        }

        // Shrink the type (never the text) until the column fits under the empty top third.
        var scale = 1f
        var built = build(scale)
        while (built.height > availablePx && scale > 0.3f) {
            scale -= 0.05f
            built = build(scale)
        }

        val signature = layout(
            AnnotatedString(ShareCardContent.SIGNATURE),
            ui(FontWeight.SemiBold, 11f, pal.tertiary, 1.6f),
        )

        val bitmap = ImageBitmap(widthPx, heightPx, ImageBitmapConfig.Argb8888)
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bitmap), Size(w, h)) {
            drawBackground(template, k)
            var y = if (template == ShareTemplate.ARABIC_ONLY) topPx + (availablePx - built.height) / 2f else topPx
            fun DrawScope.put(layoutResult: TextLayoutResult) {
                drawText(layoutResult, topLeft = Offset(padPx, y))
                y += layoutResult.size.height
            }
            put(built.arabic)
            if (built.translation != null) {
                y += arabicGap * k
                put(built.translation)
            }
            y += refGap * k
            put(built.reference)
            drawText(signature, topLeft = Offset(padPx, h - SignatureBottomPt * k - signature.size.height))
        }
        return bitmap
    }

    private fun DrawScope.drawBackground(template: ShareTemplate, k: Float) {
        val w = size.width
        val h = size.height
        when (template) {
            ShareTemplate.DARK -> drawRect(Color.Black)
            ShareTemplate.PAPER -> drawRect(Color(0xFFF6F3EC))
            ShareTemplate.MINIMAL -> drawRect(Color.White)
            ShareTemplate.EMERALD -> {
                val accent = Color(0xFFD6B25E)
                drawRect(Color(0xFF0E3B30))
                drawRoundRect(
                    accent.copy(alpha = 0.75f), topLeft = Offset(22f * k, 22f * k), size = Size(w - 44f * k, h - 44f * k),
                    cornerRadius = CornerRadius(44f * k), style = Stroke(1f * k),
                )
                drawRoundRect(
                    accent.copy(alpha = 0.28f), topLeft = Offset(30f * k, 30f * k), size = Size(w - 60f * k, h - 60f * k),
                    cornerRadius = CornerRadius(34f * k), style = Stroke(0.6f * k),
                )
            }
            ShareTemplate.ARABIC_ONLY -> drawRect(Brush.verticalGradient(listOf(Color(0xFF101714), Color(0xFF0A0F0D))))
            ShareTemplate.BLUR -> {
                drawRect(Brush.linearGradient(listOf(Color(0xFF14463F), Color(0xFF1D2F5E)), start = Offset.Zero, end = Offset(w, h)))
                // Soft round patches of colour (the blurred circles of iOS): a radial gradient that fades out.
                fun blob(color: Color, diameterPt: Float, blurPt: Float, dxPt: Float, dyPt: Float) {
                    val center = Offset(w / 2f + dxPt * k, h / 2f + dyPt * k)
                    val radius = (diameterPt / 2f + blurPt * 0.9f) * k
                    drawCircle(
                        Brush.radialGradient(
                            0f to color, 0.55f to color.copy(alpha = 0.55f), 1f to color.copy(alpha = 0f), center = center, radius = radius,
                        ),
                        radius = radius,
                        center = center,
                    )
                }
                blob(Color(0xFF38B48B), 380f, 90f, -150f, -260f)
                blob(Color(0xFFE3B866), 300f, 100f, 170f, 40f)
                blob(Color(0xFF5B7BE0), 420f, 110f, -90f, 330f)
                drawRect(Color.Black.copy(alpha = 0.18f))
            }
        }
    }
}
