package io.jlocalizer.plugin.lang.psi

import com.intellij.psi.tree.IElementType
import io.jlocalizer.plugin.lang.LStringLanguage
import org.jetbrains.annotations.NonNls
import org.jetbrains.annotations.NotNull

class LStringTokenType(@NonNls @NotNull debugName: String) :
    IElementType(debugName, LStringLanguage) {
    override fun toString(): String {
        return "LStringTokenType." + super.toString()
    }
} 