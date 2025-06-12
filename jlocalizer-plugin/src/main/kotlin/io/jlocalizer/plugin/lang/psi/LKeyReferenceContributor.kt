package io.jlocalizer.plugin.lang.psi

import com.intellij.lang.java.JavaLanguage
import com.intellij.patterns.PlatformPatterns
import com.intellij.psi.*
import com.intellij.util.ProcessingContext

class LKeyReferenceContributor : PsiReferenceContributor() {

    override fun registerReferenceProviders(registrar: PsiReferenceRegistrar) {
        registrar.registerReferenceProvider(
            PlatformPatterns.psiElement(PsiLiteralExpression::class.java).withLanguage(JavaLanguage.INSTANCE),
            object : PsiReferenceProvider() {
                override fun getReferencesByElement(
                    element: PsiElement,
                    context: ProcessingContext
                ): Array<PsiReference> {
                    if (element !is PsiLiteralExpression) {
                        return PsiReference.EMPTY_ARRAY
                    }

                    val literalValue = element.value
                    if (literalValue !is String) {
                        return PsiReference.EMPTY_ARRAY
                    }

                    val methodCall = element.parent?.parent as? PsiMethodCallExpression
                        ?: return PsiReference.EMPTY_ARRAY

                    val method = methodCall.resolveMethod()
                        ?: return PsiReference.EMPTY_ARRAY
                    
                    val containingClass = method.containingClass
                        ?: return PsiReference.EMPTY_ARRAY

                    if (method.name == "l" && containingClass.qualifiedName == "io.jlocalizer.api.L") {
                        return arrayOf(LKeyReference(element, literalValue))
                    }

                    return PsiReference.EMPTY_ARRAY
                }
            }
        )
    }
} 