package io.jlocalizer.plugin.lang

import com.intellij.openapi.fileTypes.LanguageFileType
import javax.swing.Icon

object LStringFileType : LanguageFileType(LStringLanguage) {
    override fun getName(): String = "LString File"

    override fun getDescription(): String = "LString language file"

    override fun getDefaultExtension(): String = "lstring"

    override fun getIcon(): Icon? = null
} 