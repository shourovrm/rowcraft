package io.github.shourovrm.rowcraft.grid

import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import io.github.shourovrm.rowcraft.engine.CellView
import io.github.shourovrm.rowcraft.engine.FitText

/** Sheet units in a point: the engine measures at 96 to the inch. */
const val UNITS_PER_POINT = 96f / 72f

/** Without the last two, letters move to whole pixels, or whole points in a PDF. */
const val TEXT_FLAGS = Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG

/** How a text in the file's font looks. */
data class TextLook(val font: String, val size: Float, val bold: Boolean, val italic: Boolean)

val CellView.look: TextLook get() = TextLook(font, size, bold, italic)

/** [scale] is the pixels for a sheet unit. */
fun TextLook.paint(scale: Float): TextPaint {
    val style = when {
        bold && italic -> Typeface.BOLD_ITALIC
        bold -> Typeface.BOLD
        italic -> Typeface.ITALIC
        else -> Typeface.NORMAL
    }
    return TextPaint(TEXT_FLAGS).also {
        it.typeface = Typeface.create(font, style)
        it.textSize = size * UNITS_PER_POINT * scale
    }
}

/** Measures for autofit as the grid draws. */
class PaintedWidth : TextWidth {
    override fun of(text: FitText): Float =
        TextLook(text.font, text.size, text.bold, text.italic).paint(1f).measureText(text.text)
}
