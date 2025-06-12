package io.jlocalizer.plugin.completion

import com.intellij.codeInsight.AutoPopupController
import com.intellij.codeInsight.completion.*
import com.intellij.codeInsight.lookup.LookupElementBuilder
import com.intellij.codeInsight.template.TemplateManager
import com.intellij.codeInsight.template.impl.TemplateImpl
import com.intellij.patterns.PlatformPatterns
import com.intellij.util.ProcessingContext
import com.intellij.openapi.diagnostic.Logger
import com.intellij.lang.java.JavaLanguage
import com.intellij.psi.PsiElement
import com.intellij.codeInsight.lookup.LookupElement
import com.intellij.psi.PsiDocumentManager
import com.intellij.codeInsight.completion.CodeCompletionHandlerBase
import com.intellij.codeInsight.completion.CompletionType
import com.intellij.openapi.application.ApplicationManager

/**
 * Предлагает быстрый сниппет «l-string» – разворачивается в L.l("$KEY$")$PARAMS$.toString().
 */
class LStringSnippetContributor : CompletionContributor() {

    private val LOG = Logger.getInstance("io.jlocalizer.plugin.completion.snippet")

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
                    if (!"l".startsWith(prefix)) return

                    val element = parameters.position
                    if (!isAllowedContext(element)) return

                    val lookup = LookupElementBuilder.create("l-string")
                        .withPresentableText("l-string")
                        .withInsertHandler(LStringInsertHandler)
                        .withTailText("  →  L.l(\"…\").toString()", true)
                    result.addElement(lookup)
                }
            }
        )
    }

    private fun isAllowedContext(elem: PsiElement): Boolean {
        // Пока упрощённо: разрешаем в любом месте Java, где ожидается выражение.
        return true
    }

    private object LStringInsertHandler : InsertHandler<LookupElement> {
        override fun handleInsert(context: InsertionContext, item: LookupElement) {
            val doc = context.document
            val start = context.startOffset
            val tail = context.tailOffset
            // Заменяем выбранный lookup-текст на вызов L.l("")
            doc.replaceString(start, tail, "L.l(\"\").toString()")
            context.editor.caretModel.moveToOffset(start + 5) // внутри кавычек

            PsiDocumentManager.getInstance(context.project).commitDocument(doc)
            com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater {
                CodeCompletionHandlerBase(CompletionType.BASIC).invokeCompletion(context.project, context.editor)
            }
        }
    }
} 