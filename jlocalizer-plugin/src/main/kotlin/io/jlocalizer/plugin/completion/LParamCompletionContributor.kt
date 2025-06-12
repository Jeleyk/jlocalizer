package io.jlocalizer.plugin.completion

import com.intellij.codeInsight.completion.*
import com.intellij.codeInsight.lookup.LookupElementBuilder
import com.intellij.patterns.PlatformPatterns
import com.intellij.psi.PsiLiteralExpression
import com.intellij.psi.PsiMethodCallExpression
import com.intellij.psi.PsiReferenceExpression
import com.intellij.util.ProcessingContext
import io.jlocalizer.plugin.renderer.LStringRendererUtil
import java.util.regex.Pattern
import com.intellij.psi.PsiExpression
import com.intellij.psi.PsiDocumentManager
import com.intellij.codeInsight.lookup.LookupElement
import com.intellij.codeInsight.completion.InsertHandler

/**
 * Предлагает имена параметров внутри первого аргумента вызова .p("…", ...).
 */
class LParamCompletionContributor : CompletionContributor() {

    init {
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

                    // Убедимся, что родительский метод — .p("name", ...)
                    val pCall = literal.parent.parent as? PsiMethodCallExpression ?: return
                    val resolvedP = pCall.resolveMethod() ?: return
                    if (resolvedP.name != "p") return

                    // Найдём корневой вызов l("key") в цепочке.
                    var expr = pCall.methodExpression.qualifierExpression
                    while (expr is PsiExpression) {
                        val possibleCall = expr as? PsiMethodCallExpression
                        if (possibleCall != null) {
                            val resolved = possibleCall.resolveMethod()
                            if (resolved != null && resolved.name == "l" && resolved.containingClass?.qualifiedName == "io.jlocalizer.api.L") {
                                // Получили ключ
                                val key = LStringRendererUtil.getKeyFromLCall(possibleCall) ?: break

                                val template = LStringRendererUtil.getTranslation(key)

                                val pattern = Pattern.compile("\\$\\{([^}]+)}")
                                val m = pattern.matcher(template)
                                var added = 0

                                val handler = InsertHandler<LookupElement> { ctx, _ ->
                                    val doc = ctx.document
                                    PsiDocumentManager.getInstance(ctx.project).commitDocument(doc)

                                    val quotePos = ctx.tailOffset // позиция закрывающей кавычки
                                    val seq = doc.charsSequence

                                    // Найдём саму кавычку, если курсор пока перед ней
                                    var q = quotePos
                                    while (q < seq.length && seq[q] != '"') q++
                                    if (q >= seq.length) return@InsertHandler  // страховка

                                    // Проверяем, есть ли запятая после кавычки
                                    var next = q + 1
                                    while (next < seq.length && seq[next].isWhitespace()) next++

                                    if (next >= seq.length || seq[next] != ',') {
                                        // Вставляем ", " прямо после кавычки
                                        doc.insertString(q + 1, ", ")
                                        ctx.editor.caretModel.moveToOffset(q + 3) // после пробела
                                    } else {
                                        // Запятая уже есть → курсор после неё и пробела, если он есть
                                        var caret = next + 1
                                        if (caret < seq.length && seq[caret] == ' ') caret++
                                        ctx.editor.caretModel.moveToOffset(caret)
                                    }
                                }

                                while (m.find()) {
                                    val name = m.group(1)
                                    result.addElement(LookupElementBuilder.create(name).withInsertHandler(handler))
                                    added++
                                }
                                result.stopHere()
                                break
                            }
                        }
                        expr = (expr as? PsiMethodCallExpression)?.methodExpression?.qualifierExpression
                    }
                }
            }
        )
    }
} 