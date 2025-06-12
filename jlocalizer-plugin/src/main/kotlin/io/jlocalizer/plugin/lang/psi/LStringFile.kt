package io.jlocalizer.plugin.lang.psi

import com.intellij.extapi.psi.PsiFileBase
import com.intellij.openapi.fileTypes.FileType
import com.intellij.psi.FileViewProvider
import io.jlocalizer.plugin.lang.LStringFileType
import io.jlocalizer.plugin.lang.LStringLanguage

class LStringFile(viewProvider: FileViewProvider) : PsiFileBase(viewProvider, LStringLanguage) {
    override fun getFileType(): FileType = LStringFileType

    override fun toString(): String = "LString File"
} 