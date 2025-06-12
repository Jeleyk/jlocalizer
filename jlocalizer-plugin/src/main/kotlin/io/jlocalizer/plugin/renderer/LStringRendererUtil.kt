package io.jlocalizer.plugin.renderer

import com.intellij.psi.PsiElement
import com.intellij.psi.PsiExpression
import com.intellij.psi.PsiLiteralExpression
import com.intellij.psi.PsiMethodCallExpression
import com.intellij.psi.PsiReferenceExpression
import io.jlocalizer.api.L
import io.jlocalizer.api.LocalizationContext
import io.jlocalizer.api.exceptions.LocalizationException

data class LChainInfo(val lCall: PsiMethodCallExpression, val foldEnd: PsiElement)

object LStringRendererUtil {

    fun getLChainInfo(element: PsiExpression): LChainInfo? {
        val lCall = findLCallChainRoot(element) ?: return null

        var chainEnd: PsiElement = lCall
        while (chainEnd.parent is PsiReferenceExpression && chainEnd.parent.parent is PsiMethodCallExpression) {
            chainEnd = chainEnd.parent.parent
        }

        return LChainInfo(lCall, chainEnd)
    }

    private fun findLCallChainRoot(expression: PsiExpression?): PsiMethodCallExpression? {
        var current: PsiExpression? = expression
        while (current is PsiMethodCallExpression) {
            val resolvedMethod = current.resolveMethod()
            /* debug removed */

            if (resolvedMethod?.name == "l" && resolvedMethod.containingClass?.qualifiedName == "io.jlocalizer.api.L") {
                /* debug removed */
                return current
            }
            current = current.methodExpression.qualifierExpression
        }
        /* debug removed */
        return null
    }

    fun getKeyFromLCall(lCall: PsiMethodCallExpression): String? {
        val key = (lCall.argumentList.expressions.firstOrNull() as? PsiLiteralExpression)?.value as? String
        /* debug removed */
        return key
    }

    fun getTranslation(key: String): String {
        /* debug removed */
        return try {
            val builder = L.l(key).ctx(LocalizationContext.global())
            val translation = builder.toString()
            
            /* debug removed */
            
            if (translation == key) {
                "l\"$key\""
            } else {
                translation
            }
        } catch (e: LocalizationException) {
            /* debug removed */
            "l\"$key\""
        }
    }
} 