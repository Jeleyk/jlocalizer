package io.jlocalizer.plugin.inspections

import com.intellij.codeInspection.*
import com.intellij.openapi.project.Project
import com.intellij.psi.JavaElementVisitor
import com.intellij.psi.PsiElementVisitor
import com.intellij.psi.PsiLiteralExpression
import com.intellij.psi.PsiMethodCallExpression
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.util.indexing.FileBasedIndex
import io.jlocalizer.plugin.index.LKeyIndex

class MissingKeyInspection : AbstractBaseJavaLocalInspectionTool() {

    override fun getDisplayName(): String = "Missing localization key"

    override fun buildVisitor(holder: ProblemsHolder, isOnTheFly: Boolean, session: LocalInspectionToolSession): PsiElementVisitor {
        return object : JavaElementVisitor() {
            override fun visitMethodCallExpression(expression: PsiMethodCallExpression) {
                super.visitMethodCallExpression(expression)

                val resolved = expression.resolveMethod() ?: return
                if (resolved.name != "l" || resolved.containingClass?.qualifiedName != "io.jlocalizer.api.L") return

                val firstArg = expression.argumentList.expressions.firstOrNull() as? PsiLiteralExpression ?: return
                val key = firstArg.value as? String ?: return

                val project: Project = expression.project
                val hasKey = FileBasedIndex.getInstance()
                    .getContainingFiles(LKeyIndex.NAME, key, GlobalSearchScope.projectScope(project))
                    .isNotEmpty()

                if (!hasKey) {
                    holder.registerProblem(
                        firstArg,
                        "Key '$key' is not present in localization bundles",
                        ProblemHighlightType.GENERIC_ERROR_OR_WARNING,
                        CreateKeyQuickFix()
                    )
                }
            }
        }
    }
} 