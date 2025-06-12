package io.jlocalizer.plugin.inspections

import com.intellij.codeInspection.*
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.*
import io.jlocalizer.plugin.renderer.LStringRendererUtil
import com.intellij.openapi.project.Project

class ParameterMismatchInspection : AbstractBaseJavaLocalInspectionTool() {

    override fun getDisplayName(): String = "Missing parameters for localization template"

    override fun buildVisitor(
        holder: ProblemsHolder,
        isOnTheFly: Boolean,
        session: LocalInspectionToolSession
    ): PsiElementVisitor {
        return object : JavaElementVisitor() {
            override fun visitMethodCallExpression(expression: PsiMethodCallExpression) {
                super.visitMethodCallExpression(expression)

                val resolved = expression.resolveMethod() ?: return
                if (resolved.name != "l" || resolved.containingClass?.qualifiedName != "io.jlocalizer.api.L") return

                val keyLiteral = expression.argumentList.expressions.firstOrNull() as? PsiLiteralExpression ?: return
                val key = keyLiteral.value as? String ?: return

                val template = LStringRendererUtil.getTranslation(key)
                val placeholders = PLACEHOLDER_REGEX.findAll(template).map { it.groupValues[1] }.toSet()

                // Собираем список p("name", ...) в цепочке
                val paramNames = mutableSetOf<String>()
                var parent: PsiElement? = expression.parent
                while (parent is PsiReferenceExpression && parent.parent is PsiMethodCallExpression) {
                    val call = parent.parent as PsiMethodCallExpression
                    val m = call.resolveMethod() ?: break
                    if (m.name == "p") {
                        val arg0 = call.argumentList.expressions.firstOrNull() as? PsiLiteralExpression
                        val name = arg0?.value as? String
                        if (name != null) paramNames.add(name)
                    }
                    parent = call.parent
                }

                val missing = placeholders - paramNames
                if (missing.isNotEmpty()) {
                    holder.registerProblem(
                        keyLiteral,
                        "Missing parameters: ${'$'}missing",
                        ProblemHighlightType.GENERIC_ERROR_OR_WARNING,
                        AddMissingParamsQuickFix(missing.toList())
                    )
                }
            }
        }
    }

    companion object {
        private val PLACEHOLDER_REGEX = Regex("\\$\\{([^}]+)}")
    }
}

class AddMissingParamsQuickFix(private val missing: List<String>) : LocalQuickFix {
    override fun getFamilyName(): String = "Add missing parameter(s)"

    override fun applyFix(project: Project, descriptor: ProblemDescriptor) {
        val keyLiteral = descriptor.psiElement as? PsiLiteralExpression ?: return
        val lCall = keyLiteral.parent.parent as? PsiMethodCallExpression ?: return

        // Определяем узел, содержащий toString() или последний вызов
        var chainEnd: PsiElement = lCall
        var p: PsiElement? = lCall.parent
        while (p is PsiReferenceExpression && p.parent is PsiMethodCallExpression) {
            chainEnd = p.parent as PsiMethodCallExpression
            p = chainEnd.parent
        }

        val origText = chainEnd.text
        val beforeToStringIdx = origText.lastIndexOf(".toString()")

        val insertionCalls = missing.joinToString("") { ".p(\"$it\", )" }

        val newText = if (beforeToStringIdx != -1) {
            origText.substring(0, beforeToStringIdx) + insertionCalls + origText.substring(beforeToStringIdx)
        } else {
            origText + insertionCalls
        }

        val factory = JavaPsiFacade.getElementFactory(project)
        val newExpression = factory.createExpressionFromText(newText, chainEnd)

        WriteCommandAction.runWriteCommandAction(project) {
            val replaced = chainEnd.replace(newExpression) as PsiElement
            // Попытка переместить курсор внутрь первого добавленного параметра
            val editor = com.intellij.openapi.fileEditor.FileEditorManager.getInstance(project).selectedTextEditor
            if (editor != null) {
                val firstInsert = newText.indexOf(".p(\"")
                val commaIdx = newText.indexOf(", )", firstInsert)
                val caretOffsetInNew = if (commaIdx != -1) commaIdx + 2 else newText.length - 1
                val offsetBase = replaced.textRange.startOffset + caretOffsetInNew
                com.intellij.psi.PsiDocumentManager.getInstance(project).doPostponedOperationsAndUnblockDocument(editor.document)
                editor.caretModel.moveToOffset(offsetBase)
            }
        }
    }
} 