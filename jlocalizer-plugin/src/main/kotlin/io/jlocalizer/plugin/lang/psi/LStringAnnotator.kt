package io.jlocalizer.plugin.lang.psi

import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.Annotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.psi.PsiElement
import com.intellij.psi.util.elementType

class LStringAnnotator : Annotator {
    override fun annotate(element: PsiElement, holder: AnnotationHolder) {
        if (element.elementType != LStringTypes.SEPARATOR) return

        val prevLeaf = element.prevSibling
        val nextLeaf = element.nextSibling

        // Ошибка: строка начинается с точки, или идут две точки подряд
        if (prevLeaf == null || prevLeaf.elementType != LStringTypes.KEY_PART) {
            holder.newAnnotation(HighlightSeverity.ERROR, "Unexpected token '${element.text}'")
                .range(element.textRange)
                .create()
            return // Выходим, чтобы не создавать дублирующую ошибку
        }

        // Ошибка: строка заканчивается на точку, или после точки нет идентификатора
        if (nextLeaf == null || nextLeaf.elementType != LStringTypes.KEY_PART) {
            holder.newAnnotation(HighlightSeverity.ERROR, "Identifier expected after '${element.text}'")
                .range(element.textRange)
                .create()
        }
    }
} 