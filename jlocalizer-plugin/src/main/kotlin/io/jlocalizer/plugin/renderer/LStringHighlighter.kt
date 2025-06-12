package io.jlocalizer.plugin.renderer

import com.intellij.openapi.editor.DefaultLanguageHighlighterColors
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.editor.markup.TextAttributes
import com.intellij.ui.JBColor
import java.awt.Font

object LStringHighlighter {
    val L_STRING_FOLDING_KEY: TextAttributesKey = TextAttributesKey.createTextAttributesKey(
        "JLOCALIZER_L_STRING_FOLDING",
        TextAttributes(JBColor.GRAY, null, null, null, Font.ITALIC)
    )
} 