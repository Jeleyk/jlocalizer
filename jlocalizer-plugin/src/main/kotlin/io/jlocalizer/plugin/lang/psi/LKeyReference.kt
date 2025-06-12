package io.jlocalizer.plugin.lang.psi

import com.intellij.lang.properties.IProperty
import com.intellij.lang.properties.psi.PropertiesFile
import com.intellij.openapi.util.TextRange
import com.intellij.psi.*
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.util.indexing.FileBasedIndex
import io.jlocalizer.plugin.index.LKeyIndex

class LKeyReference(element: PsiElement, private val key: String) :
    PsiReferenceBase<PsiElement>(element), PsiPolyVariantReference {

    override fun resolve(): PsiElement? {
        val resolveResults = multiResolve(false)
        return if (resolveResults.size == 1) resolveResults[0].element else null
    }

    override fun multiResolve(incompleteCode: Boolean): Array<ResolveResult> {
        val project = myElement.project
        val results = mutableListOf<ResolveResult>()

        FileBasedIndex.getInstance().getContainingFiles(
            LKeyIndex.NAME,
            key,
            GlobalSearchScope.projectScope(project)
        ).forEach { virtualFile ->
            val psiFile = PsiManager.getInstance(project).findFile(virtualFile)
            if (psiFile is PropertiesFile) {
                val property: IProperty? = psiFile.findPropertyByKey(key)
                if (property != null) {
                    results.add(PsiElementResolveResult(property.psiElement))
                }
            }
        }
        return results.toTypedArray()
    }

    override fun getRangeInElement(): TextRange {
        // Range inside the string literal, excluding the quotes
        return TextRange(1, key.length + 1)
    }

    override fun isReferenceTo(element: PsiElement): Boolean {
        return multiResolve(false).any { it.element == element }
    }
} 