package io.jlocalizer.plugin.search

import com.intellij.lang.properties.IProperty
import com.intellij.openapi.application.QueryExecutorBase
import com.intellij.psi.PsiLiteralExpression
import com.intellij.psi.PsiReference
import com.intellij.psi.search.UsageSearchContext
import com.intellij.psi.search.searches.ReferencesSearch
import com.intellij.util.Processor

class LKeyReferenceSearcher : QueryExecutorBase<PsiReference, ReferencesSearch.SearchParameters>(true) {
    override fun processQuery(queryParameters: ReferencesSearch.SearchParameters, consumer: Processor<in PsiReference>) {
        val elementToSearch = queryParameters.elementToSearch

        if (elementToSearch !is IProperty) {
            return
        }

        val key = elementToSearch.key
        if (key == null) {
            return
        }

        val project = elementToSearch.project
        val scope = queryParameters.effectiveSearchScope

        com.intellij.psi.search.PsiSearchHelper.getInstance(project).processElementsWithWord(
            { element, _ ->
                val literalExpression = if (element is PsiLiteralExpression) {
                    element
                } else {
                    element.parent as? PsiLiteralExpression
                }

                if (literalExpression != null) {
                    for (reference in literalExpression.references) {
                        if (reference.isReferenceTo(elementToSearch)) {
                            if (!consumer.process(reference)) return@processElementsWithWord false
                        }
                    }
                }
                true
            },
            scope,
            key,
            UsageSearchContext.IN_STRINGS,
            true
        )
    }
}