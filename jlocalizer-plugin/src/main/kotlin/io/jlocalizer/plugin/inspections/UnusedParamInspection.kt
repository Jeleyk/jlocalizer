package io.jlocalizer.plugin.inspections

import com.intellij.codeInspection.*
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.project.Project
import com.intellij.psi.JavaElementVisitor
import com.intellij.psi.PsiElementVisitor
import com.intellij.psi.PsiLiteralExpression
import com.intellij.psi.PsiMethodCallExpression
import io.jlocalizer.plugin.renderer.LStringRendererUtil

class UnusedParamInspection : AbstractBaseJavaLocalInspectionTool() {

    override fun getDisplayName(): String = "Unused parameter in .p() call"

    override fun buildVisitor(
        holder: ProblemsHolder,
        isOnTheFly: Boolean,
        session: LocalInspectionToolSession
    ): PsiElementVisitor {
        return object : JavaElementVisitor() {
            override fun visitMethodCallExpression(expression: PsiMethodCallExpression) {
                super.visitMethodCallExpression(expression)

                val method = expression.resolveMethod() ?: return
                if (method.name != "p") return

                // First arg must be string literal
                val args = expression.argumentList.expressions
                if (args.isEmpty()) return
                val nameLiteral = args[0] as? PsiLiteralExpression ?: return
                val paramName = nameLiteral.value as? String ?: return

                // Найти корневой l("key") вызов
                val chainInfo = LStringRendererUtil.getLChainInfo(expression) ?: return
                val lCall = chainInfo.lCall
                val key = LStringRendererUtil.getKeyFromLCall(lCall) ?: return

                val template = LStringRendererUtil.getTranslation(key)
                // Если перевод не найден (вернулся исходный ключ), пропускаем проверку — параметры ещё могут быть любыми.
                if (template == "l\"$key\"" || template == key) return
                val placeholders = PLACEHOLDER_REGEX.findAll(template).map { it.groupValues[1] }.toSet()
                if (paramName !in placeholders) {
                    holder.registerProblem(
                        nameLiteral,
                        "Parameter '$paramName' not used in translation template",
                        ProblemHighlightType.LIKE_UNUSED_SYMBOL,
                        RemoveParamQuickFix()
                    )
                }
            }
        }
    }

    companion object {
        private val PLACEHOLDER_REGEX = Regex("\\$\\{([^}]+)}")
    }
}

class RemoveParamQuickFix : LocalQuickFix {
    override fun getFamilyName(): String = "Remove unused parameter"

    override fun applyFix(project: Project, descriptor: ProblemDescriptor) {
        val literal = descriptor.psiElement as? PsiLiteralExpression ?: return
        val pCall = literal.parent.parent as? PsiMethodCallExpression ?: return
        val qualifier = pCall.methodExpression.qualifierExpression ?: return
        WriteCommandAction.runWriteCommandAction(project) {
            pCall.replace(qualifier)
        }
    }
} 