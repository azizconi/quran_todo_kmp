package tj.app.quran_todo.ui.ayah

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tj.app.quran_todo.ui.i18n.ShareCardCopy
import tj.app.quran_todo.ui.settings.TransferIo
import tj.app.quran_todo.ui.share.ShareCardContent
import tj.app.quran_todo.ui.share.ShareTemplate

/** A soft round patch of colour behind the text (the look "Blur"); [x], [y] and [radius] are shares of the width of the card. */
@Immutable
internal class ShareBlob(val x: Float, val y: Float, val radius: Float, val color: Color)

/** The colours of one look of the card. Plain data: the drawing is [ShareCardImage]. */
@Immutable
internal class ShareLook(
    val top: Color,
    val bottom: Color,
    val arabic: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val blobs: List<ShareBlob> = emptyList(),
    /** Arabic only: the Arabic is drawn larger, there is no translation to share the space with. */
    val bigArabic: Boolean = false,
)

internal object ShareLooks {
    fun of(template: ShareTemplate): ShareLook = when (template) {
        ShareTemplate.DARK -> ShareLook(
            top = Color(0xFF0E1916), bottom = Color(0xFF17251F),
            arabic = Color(0xFFF4EFE3), text = Color(0xFFD9D4C6), muted = Color(0xFF9FA79F), accent = Color(0xFFC9A55C),
        )
        ShareTemplate.PAPER -> ShareLook(
            top = Color(0xFFF7F1E2), bottom = Color(0xFFEDE3CC),
            arabic = Color(0xFF1E2A25), text = Color(0xFF3A463F), muted = Color(0xFF7B8178), accent = Color(0xFFA27B35),
        )
        ShareTemplate.EMERALD -> ShareLook(
            top = Color(0xFF0F5A44), bottom = Color(0xFF0A3E31),
            arabic = Color(0xFFFFFFFF), text = Color(0xFFDDEFE6), muted = Color(0xFFA6CBBB), accent = Color(0xFFE6C77A),
        )
        ShareTemplate.ARABIC_ONLY -> ShareLook(
            top = Color(0xFFFBF8F0), bottom = Color(0xFFFBF8F0),
            arabic = Color(0xFF14201B), text = Color(0xFF14201B), muted = Color(0xFF7B8178), accent = Color(0xFFA27B35),
            bigArabic = true,
        )
        ShareTemplate.BLUR -> ShareLook(
            top = Color(0xFF1A2A3A), bottom = Color(0xFF14202B),
            arabic = Color(0xFFFFFFFF), text = Color(0xFFE6EAEE), muted = Color(0xFFB4BEC8), accent = Color(0xFFE0BC73),
            blobs = listOf(
                ShareBlob(0.15f, 0.12f, 0.55f, Color(0x992E7D6B)),
                ShareBlob(0.9f, 0.45f, 0.5f, Color(0x80B9893A)),
                ShareBlob(0.3f, 0.95f, 0.6f, Color(0x803D5A80)),
            ),
        )
        ShareTemplate.MINIMAL -> ShareLook(
            top = Color(0xFFFFFFFF), bottom = Color(0xFFFFFFFF),
            arabic = Color(0xFF111111), text = Color(0xFF444444), muted = Color(0xFF8A8A8A), accent = Color(0xFF8A8A8A),
        )
    }
}

/** The sizes of the card in pixels at the width [ShareCardImage.WidthPx]: smaller text for longer ayahs, so a range of eight still fits. */
internal object ShareCardSizes {
    fun arabicPx(chars: Int, big: Boolean): Float {
        val base = when {
            chars <= 60 -> 88f
            chars <= 140 -> 76f
            chars <= 300 -> 64f
            chars <= 600 -> 52f
            else -> 44f
        }
        return if (big) base * 1.15f else base
    }

    fun translationPx(chars: Int): Float = when {
        chars <= 200 -> 40f
        chars <= 500 -> 34f
        else -> 30f
    }

    /** The line of the source ("Translation: ...") at the width of 1080 px; with a 12 sp floor it is far above (2.6 % of a square card is 28 px). */
    const val SOURCE_PX = 32f

    /** The mark `[n]` is drawn at this share of the size of the words around it. */
    const val MARK_SCALE = 0.62f
}

/**
 * The translation as a styled text: the words as they are stored and the footnote marks `[n]` smaller, paler and raised. Not one
 * character is added or dropped (the rule of QuranEnc), so [AnnotatedString.text] is the stored translation.
 */
internal fun annotatedTranslation(content: ShareCardContent, textSizePx: Float, markColor: Color): AnnotatedString = buildAnnotatedString {
    content.translationPieces().forEach { piece ->
        if (piece.isFootnoteMark) {
            withStyle(SpanStyle(fontSize = (textSizePx * ShareCardSizes.MARK_SCALE).sp, color = markColor, baselineShift = BaselineShift.Superscript)) {
                append(piece.text)
            }
        } else {
            append(piece.text)
        }
    }
}

/**
 * Draws a card straight onto an [ImageBitmap] with a software canvas and a [TextMeasurer] (the same way as the picture of the report),
 * so it needs no window, no composition and no main thread. Everything is in pixels at the width [render]'s `widthPx`; [WidthPx] is the real size.
 */
internal object ShareCardImage {
    const val WidthPx = 1080
    private const val Pad = 96f
    private const val MinHeight = 1080f

    fun render(
        content: ShareCardContent,
        template: ShareTemplate,
        copy: ShareCardCopy,
        arabicFont: FontFamily,
        uiFont: FontFamily,
        measurer: TextMeasurer,
        widthPx: Int = WidthPx,
    ): ImageBitmap {
        val k = widthPx / WidthPx.toFloat()
        val look = ShareLooks.of(template)
        val density = Density(density = 1f, fontScale = 1f)
        val contentWidth = (WidthPx - 2 * Pad) * k

        fun layout(text: AnnotatedString, style: TextStyle): TextLayoutResult = measurer.measure(
            text = text,
            style = style,
            constraints = Constraints(maxWidth = contentWidth.toInt()),
            layoutDirection = LayoutDirection.Ltr,
            density = density,
        )

        val arabicPx = ShareCardSizes.arabicPx(content.arabic.length, look.bigArabic) * k
        val arabic = layout(
            AnnotatedString(content.arabic.trim()),
            TextStyle(
                fontFamily = arabicFont,
                fontSize = arabicPx.sp,
                lineHeight = (arabicPx * 1.9f).sp,
                textAlign = TextAlign.Center,
                textDirection = TextDirection.Rtl,
                color = look.arabic,
            ),
        )
        val translationText = content.translationFor(template)
        val translationPx = ShareCardSizes.translationPx(translationText?.length ?: 0) * k
        val translation = translationText?.let {
            layout(
                annotatedTranslation(content, translationPx, look.muted),
                TextStyle(
                    fontFamily = uiFont,
                    fontSize = translationPx.sp,
                    lineHeight = (translationPx * 1.42f).sp,
                    textAlign = TextAlign.Center,
                    color = look.text,
                ),
            )
        }
        // Readable on every look: 32 px of 1080 (about 3 % of a square card) in the colour of the text, not the pale one of the brand line.
        val sourcePx = ShareCardSizes.SOURCE_PX * k
        val source = content.source?.takeIf { translation != null && it.isNotBlank() }?.let {
            layout(
                AnnotatedString(copy.source(it)),
                TextStyle(fontFamily = uiFont, fontSize = sourcePx.sp, lineHeight = (sourcePx * 1.35f).sp, textAlign = TextAlign.Center, color = look.text),
            )
        }
        val referencePx = 38f * k
        val reference = layout(
            AnnotatedString(content.label("-")),
            TextStyle(fontFamily = uiFont, fontSize = referencePx.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = look.accent),
        )
        // The modest signature at the bottom of every look: the name of the app, in the case of its logo, no ornament.
        val brandPx = 28f * k
        val brand = layout(
            AnnotatedString(ShareCardContent.SIGNATURE),
            TextStyle(
                fontFamily = uiFont,
                fontSize = brandPx.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (1f * k).sp,
                textAlign = TextAlign.Center,
                color = look.muted,
            ),
        )

        val gap = 56f * k
        val small = 24f * k
        val rule = 3f * k
        var blockHeight = arabic.size.height.toFloat()
        if (translation != null) blockHeight += gap + rule + gap + translation.size.height
        if (source != null) blockHeight += small + source.size.height
        blockHeight += gap + reference.size.height + small + brand.size.height
        val totalHeight = maxOf(blockHeight + 2 * Pad * k, MinHeight * k).toInt()

        val bitmap = ImageBitmap(widthPx, totalHeight, ImageBitmapConfig.Argb8888)
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bitmap), Size(widthPx.toFloat(), totalHeight.toFloat())) {
            drawRect(Brush.verticalGradient(listOf(look.top, look.bottom)))
            look.blobs.forEach { blob ->
                val radius = blob.radius * widthPx
                val center = Offset(blob.x * widthPx, blob.y * totalHeight)
                drawCircle(
                    Brush.radialGradient(listOf(blob.color, blob.color.copy(alpha = 0f)), center = center, radius = radius),
                    radius = radius,
                    center = center,
                )
            }
            val left = Pad * k
            // The text block is centred in the card when the card is taller than the text (the minimum height).
            var y = (totalHeight - blockHeight) / 2f
            fun DrawScope.centered(l: TextLayoutResult) {
                drawText(l, topLeft = Offset(left + (contentWidth - l.size.width) / 2f, y))
                y += l.size.height
            }
            centered(arabic)
            if (translation != null) {
                y += gap
                // A short hairline, the only ornament: no stars, no number rings.
                drawRect(look.accent.copy(alpha = 0.7f), topLeft = Offset((widthPx - 120f * k) / 2f, y), size = Size(120f * k, rule))
                y += rule + gap
                centered(translation)
            }
            if (source != null) {
                y += small
                centered(source)
            }
            y += gap
            centered(reference)
            y += small
            centered(brand)
        }
        return bitmap
    }
}

/** Writes the card to the cache and hands it to another app. The folder is `cache/share_card/` (see `res/xml/transfer_file_paths.xml`). */
internal object ShareCardShare {
    const val DIR = "share_card"
    const val MIME_PNG = "image/png"

    /** `quran-hifz-2-255.png`, `quran-hifz-94-5-6.png`. */
    fun fileName(content: ShareCardContent): String = "quran-hifz-${content.reference("-").replace(':', '-')}.png"

    /**
     * Makes the card and writes it as PNG, all off the main thread, and returns the uri for the other app. The earlier cards are deleted
     * first, so the cache holds one. Throws when the picture cannot be made.
     */
    suspend fun create(
        context: Context,
        content: ShareCardContent,
        template: ShareTemplate,
        copy: ShareCardCopy,
        arabicFont: FontFamily,
        uiFont: FontFamily,
    ): Uri = withContext(Dispatchers.Default) {
        val measurer = TextMeasurer(createFontFamilyResolver(context), Density(1f, 1f), LayoutDirection.Ltr)
        val image = ShareCardImage.render(content, template, copy, arabicFont, uiFont, measurer)
        val dir = File(context.cacheDir, DIR).apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, fileName(content))
        file.outputStream().use { out ->
            if (!image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, out)) throw IOException("png was not written")
        }
        FileProvider.getUriForFile(context, TransferIo.authority(context), file)
    }

    /** A small picture for the picker (the same drawing, [widthPx] wide). Off the main thread. */
    suspend fun preview(
        context: Context,
        content: ShareCardContent,
        template: ShareTemplate,
        copy: ShareCardCopy,
        arabicFont: FontFamily,
        uiFont: FontFamily,
        widthPx: Int,
    ): ImageBitmap = withContext(Dispatchers.Default) {
        val measurer = TextMeasurer(createFontFamilyResolver(context), Density(1f, 1f), LayoutDirection.Ltr)
        ShareCardImage.render(content, template, copy, arabicFont, uiFont, measurer, widthPx)
    }

    /** One `ACTION_SEND` with the PNG only (Telegram, WhatsApp and the others read the stream; the receiver may read this file and nothing else). */
    fun intent(image: Uri, chooserTitle: String): Intent {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = MIME_PNG
            putExtra(Intent.EXTRA_STREAM, image)
            clipData = ClipData.newRawUri("", image)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, chooserTitle)
    }
}
