package io.jlocalizer.plugin.inspections

import com.intellij.codeInspection.LocalQuickFix
import com.intellij.codeInspection.ProblemDescriptor
import com.intellij.lang.properties.psi.PropertiesElementFactory
import com.intellij.lang.properties.psi.PropertiesFile
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VfsUtil
import com.intellij.psi.PsiLiteralExpression
import com.intellij.psi.PsiManager
import com.intellij.psi.PsiMethodCallExpression
import com.intellij.psi.PsiReferenceExpression
import com.intellij.psi.search.FilenameIndex
import com.intellij.psi.search.GlobalSearchScope

class CreateKeyQuickFix : LocalQuickFix {

    override fun getFamilyName(): String = "Create localization key"

    override fun applyFix(project: Project, descriptor: ProblemDescriptor) {
        val keyLiteral = descriptor.psiElement as? PsiLiteralExpression ?: return
        val key = keyLiteral.value as? String ?: return

        // Собираем список параметров из цепочки .p("name", ...)
        val paramNames = mutableListOf<String>()
        var parent: com.intellij.psi.PsiElement? = keyLiteral.parent
        // Найдём l("...") вызов
        val lCall = keyLiteral.parent.parent as? PsiMethodCallExpression ?: return

        var p: com.intellij.psi.PsiElement? = lCall.parent
        while (p is PsiReferenceExpression && p.parent is PsiMethodCallExpression) {
            val call = p.parent as PsiMethodCallExpression
            val m = call.resolveMethod() ?: break
            if (m.name == "p") {
                val nameLit = call.argumentList.expressions.firstOrNull() as? PsiLiteralExpression
                val name = nameLit?.value as? String
                if (name != null) paramNames.add(name)
            }
            p = call.parent
        }

        val value = if (paramNames.isEmpty()) {
            "TODO_TRANSLATION"
        } else {
            paramNames.joinToString(", ") { "\${$it}" }
        }

        // Найти/создать файл ресурсов
        val files = FilenameIndex.getFilesByName(project, "messages.properties", GlobalSearchScope.projectScope(project))
            .filterIsInstance<PropertiesFile>()
            .filter { it.virtualFile.path.contains("/src/") || it.virtualFile.path.contains("\\src\\") }

        val targetFile = files.firstOrNull() ?: run {
            val anyProps = FilenameIndex.getAllFilesByExt(project, "properties", GlobalSearchScope.projectScope(project))
                .filter { vf ->
                    val pth = vf.path
                    (pth.contains("/src/") || pth.contains("\\src\\")) && !vf.name.equals("gradle.properties", true)
                }
            val vf = anyProps.firstOrNull() ?: createDefaultPropertiesFile(project) ?: return
            PsiManager.getInstance(project).findFile(vf) as? PropertiesFile ?: return
        }

        val newProperty = PropertiesElementFactory.createProperty(project, key, value, null)

        WriteCommandAction.runWriteCommandAction(project) {
            targetFile.addProperty(newProperty)
        }
    }

    private fun createDefaultPropertiesFile(project: Project): com.intellij.openapi.vfs.VirtualFile? {
        val baseDir = project.baseDir ?: return null
        return WriteCommandAction.writeCommandAction(project)
            .compute<com.intellij.openapi.vfs.VirtualFile?, RuntimeException> {
                val resourcesDir = VfsUtil.createDirectories(baseDir.path + "/src/main/resources")
                val existing = resourcesDir.findChild("messages.properties")
                if (existing != null) return@compute existing

                val created = resourcesDir.createChildData(this, "messages.properties")
                VfsUtil.saveText(created, "")
                created
            }
    }
} 