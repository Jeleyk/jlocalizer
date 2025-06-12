package io.jlocalizer.plugin.completion

import com.intellij.codeInsight.completion.*
import com.intellij.codeInsight.lookup.LookupElementBuilder
import com.intellij.patterns.PlatformPatterns
import com.intellij.util.ProcessingContext
import io.jlocalizer.plugin.index.LKeyIndexUtil
import com.intellij.psi.PsiLiteralExpression
import com.intellij.psi.PsiMethodCallExpression
import com.intellij.lang.injection.InjectedLanguageManager
import com.intellij.psi.PsiDocumentManager
import com.intellij.codeInsight.lookup.LookupElement
import com.intellij.codeInsight.completion.InsertHandler

/**
 * Предлагает автодополнение ключей внутри первого аргумента вызова l("…").
 */
class LKeyCompletionContributor : CompletionContributor() {

    init {
        // Предлагаем ключи, когда курсор находится внутри строкового литерала,
        // являющегося первым аргументом метода L.l(String).
        extend(
            CompletionType.BASIC,
            PlatformPatterns.psiElement().inside(PsiLiteralExpression::class.java),
            object : CompletionProvider<CompletionParameters>() {
                override fun addCompletions(
                    parameters: CompletionParameters,
                    context: ProcessingContext,
                    result: CompletionResultSet
                ) {
                    val literal = parameters.position.parent as? PsiLiteralExpression ?: return
                    // Находим ближайший PsiMethodCallExpression
                    val callExpr = literal.parent.parent as? PsiMethodCallExpression ?: return

                    val m = callExpr.resolveMethod()
                    if (m?.name != "l" || m.containingClass?.qualifiedName != "io.jlocalizer.api.L") {
                        return
                    }

                    // Вычисляем фактический введённый префикс (вся часть внутри кавычек до курсора)
                    val fileText = parameters.originalFile.text
                    val prefixStart = literal.textRange.startOffset + 1 // после открывающей кавычки
                    val caretOffset = parameters.offset
                    val typedPrefix = if (caretOffset >= prefixStart) fileText.substring(prefixStart, caretOffset) else ""

                    val prefixed = result.withPrefixMatcher(typedPrefix)
                    val keys = LKeyIndexUtil.getAllKeys(parameters.position.project)
                    val handler = InsertHandler<LookupElement> { ctx, _ ->
                        val doc = ctx.document
                        PsiDocumentManager.getInstance(ctx.project).commitDocument(doc)
                        var pos = ctx.tailOffset
                        if (pos < doc.textLength && doc.charsSequence[pos] == '"') {
                            pos += 1
                        }
                        if (pos < doc.textLength && doc.charsSequence[pos] == ')') {
                            pos += 1
                        }
                        ctx.editor.caretModel.moveToOffset(pos)
                    }

                    keys.filter { it.startsWith(typedPrefix) || typedPrefix.isEmpty() }
                        .forEach { prefixed.addElement(LookupElementBuilder.create(it).withInsertHandler(handler)) }

                    prefixed.restartCompletionOnPrefixChange(typedPrefix)
                    prefixed.stopHere()
                }
            }
        )

        // Provider для внутриинъекционного языка LString
        extend(
            CompletionType.BASIC,
            PlatformPatterns.psiElement().withLanguage(io.jlocalizer.plugin.lang.LStringLanguage),
            object : CompletionProvider<CompletionParameters>() {
                override fun addCompletions(
                    parameters: CompletionParameters,
                    context: ProcessingContext,
                    result: CompletionResultSet
                ) {
                    // Пытаемся получить исходный Java-литерал-хост.
                    val project = parameters.position.project
                    val host = InjectedLanguageManager.getInstance(project)
                        .getInjectionHost(parameters.position) as? PsiLiteralExpression ?: return

                    // Повторно используем логику из первого провайдера.
                    val callExpr = host.parent.parent as? PsiMethodCallExpression ?: return
                    val m = callExpr.resolveMethod()
                    if (m?.name != "l" || m.containingClass?.qualifiedName != "io.jlocalizer.api.L") {
                        return
                    }
                    // вычисляем префикс внутри кавычек хоста
                    val caretOffset = parameters.offset
                    val injectedText = parameters.originalFile.text
                    val typedPrefix = if (caretOffset <= injectedText.length) injectedText.substring(0, caretOffset) else ""

                    val prefixed = result.withPrefixMatcher(typedPrefix)
                    val keys = LKeyIndexUtil.getAllKeys(project)
                    val handler = InsertHandler<LookupElement> { ctx, _ ->
                        val doc = ctx.document
                        PsiDocumentManager.getInstance(ctx.project).commitDocument(doc)
                        var pos = ctx.tailOffset
                        if (pos < doc.textLength && doc.charsSequence[pos] == '"') {
                            pos += 1
                        }
                        if (pos < doc.textLength && doc.charsSequence[pos] == ')') {
                            pos += 1
                        }
                        ctx.editor.caretModel.moveToOffset(pos)
                    }

                    keys.filter { it.startsWith(typedPrefix) || typedPrefix.isEmpty() }
                        .forEach { prefixed.addElement(LookupElementBuilder.create(it).withInsertHandler(handler)) }

                    prefixed.restartCompletionOnPrefixChange(typedPrefix)
                    prefixed.stopHere()
                }
            }
        )
    }
} 