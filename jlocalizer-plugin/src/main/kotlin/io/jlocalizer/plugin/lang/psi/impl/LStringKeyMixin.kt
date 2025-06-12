package io.jlocalizer.plugin.lang.psi.impl

import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.lang.ASTNode
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiNamedElement
import com.intellij.util.IncorrectOperationException

abstract class LStringKeyMixin(node: ASTNode) : ASTWrapperPsiElement(node), PsiNamedElement {
    override fun getName(): String? {
        return text
    }

    override fun setName(name: String): PsiElement {
        throw IncorrectOperationException("Not implemented")
    }
} 