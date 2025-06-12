package io.jlocalizer.plugin.completion

import com.intellij.codeInsight.AutoPopupController
import com.intellij.codeInsight.completion.*
import com.intellij.codeInsight.lookup.LookupElementBuilder
import com.intellij.patterns.PlatformPatterns
import com.intellij.psi.PsiElement
import com.intellij.util.ProcessingContext
import com.intellij.openapi.diagnostic.Logger
import com.intellij.lang.java.JavaLanguage
import com.intellij.psi.PsiMethodCallExpression
import com.intellij.psi.PsiExpression
import com.intellij.codeInsight.lookup.LookupElement
import com.intellij.psi.PsiDocumentManager
import com.intellij.codeInsight.completion.CodeCompletionHandlerBase
import com.intellij.codeInsight.completion.CompletionType
import com.intellij.openapi.application.ApplicationManager
import com.intellij.codeInsight.completion.InsertHandler

/**
 * Сниппет для параметра .p("name", value)
 */
class LParamSnippetContributor : CompletionContributor() {
    private val LOG = Logger.getInstance("io.jlocalizer.plugin.completion.paramSnippet")

    init {
        extend(
            CompletionType.BASIC,
            PlatformPatterns.psiElement().withLanguage(JavaLanguage.INSTANCE),
            object : CompletionProvider<CompletionParameters>() {
                override fun addCompletions(
                    parameters: CompletionParameters,
                    context: ProcessingContext,
                    result: CompletionResultSet
                ) {
                    val prefix = result.prefixMatcher.prefix
                    if (prefix.isNotEmpty() && !"p".startsWith(prefix)) return

                    val position = parameters.position
                    if (!isAfterLCall(position)) return

                    val lookup = LookupElementBuilder.create("p")
                        .withPresentableText("p")
                        .withInsertHandler(PInsertHandler)
                        .withTailText("  →  .p(\"…\", …)", true)
                    result.addElement(lookup)
                }
            }
        )
    }

    private fun isAfterLCall(elem: PsiElement): Boolean {
        // Ищем ближайший PsiMethodCallExpression слева от текущего места ввода
        var current: PsiElement? = elem.prevSibling
        while (current != null) {
            if (current is PsiMethodCallExpression) {
                val m = current.resolveMethod()
                if (m?.name == "l" && m.containingClass?.qualifiedName == "io.jlocalizer.api.L") {
                    return true
                }
            }
            current = current.prevSibling
        }
        return false
    }

    private object PInsertHandler : InsertHandler<LookupElement> {
        override fun handleInsert(context: InsertionContext, item: LookupElement) {
            val doc = context.document
            val start = context.startOffset
            val tail = context.tailOffset

            // Проверяем, есть ли уже точка перед вставкой
            val needsDot = if (start > 0) doc.charsSequence[start - 1] != '.' else true
            val textToInsert = (if (needsDot) "." else "") + "p(\"\", )"

            doc.replaceString(start, tail, textToInsert)
            val caretOffset = start + (if (needsDot) 4 else 3) // после первой кавычки
            context.editor.caretModel.moveToOffset(caretOffset)

            PsiDocumentManager.getInstance(context.project).commitDocument(doc)
            com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater {
                CodeCompletionHandlerBase(CompletionType.BASIC).invokeCompletion(context.project, context.editor)
            }
        }
    }
} 