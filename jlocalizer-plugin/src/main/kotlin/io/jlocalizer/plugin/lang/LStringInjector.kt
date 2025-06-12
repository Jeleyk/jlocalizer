package io.jlocalizer.plugin.lang

import com.intellij.lang.injection.MultiHostInjector
import com.intellij.lang.injection.MultiHostRegistrar
import com.intellij.psi.ElementManipulators
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiLanguageInjectionHost
import com.intellij.psi.PsiLiteralExpression
import com.intellij.psi.PsiMethodCallExpression
import com.intellij.psi.util.PsiTreeUtil

class LStringInjector : MultiHostInjector {
    override fun getLanguagesToInject(registrar: MultiHostRegistrar, context: PsiElement) {
        if (context !is PsiLiteralExpression) return

        val methodCall = PsiTreeUtil.getParentOfType(context, PsiMethodCallExpression::class.java)
            ?: return

        val method = methodCall.resolveMethod()
            ?: return

        val qualifiedName = method.containingClass?.qualifiedName

        if (method.name == "l" && qualifiedName == "io.jlocalizer.api.L") {
            val range = ElementManipulators.getManipulator(context).getRangeInElement(context)
            registrar.startInjecting(LStringLanguage)
                .addPlace(null, null, context as PsiLanguageInjectionHost, range)
                .doneInjecting()
        }
    }

    override fun elementsToInjectIn(): List<Class<out PsiElement>> {
        return listOf(PsiLiteralExpression::class.java)
    }
} 