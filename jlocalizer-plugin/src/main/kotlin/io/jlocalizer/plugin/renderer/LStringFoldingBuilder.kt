package io.jlocalizer.plugin.renderer

import com.intellij.lang.ASTNode
import com.intellij.lang.folding.FoldingBuilderEx
import com.intellij.lang.folding.FoldingDescriptor
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.FoldingGroup
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.util.TextRange
import com.intellij.psi.JavaRecursiveElementWalkingVisitor
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiMethodCallExpression

class LStringFoldingBuilder : FoldingBuilderEx(), DumbAware {

    override fun buildFoldRegions(root: PsiElement, document: Document, quick: Boolean): Array<FoldingDescriptor> {
        val group = FoldingGroup.newGroup("jlocalizer")
        val descriptors = mutableListOf<FoldingDescriptor>()
        val processedStarts = mutableSetOf<Int>()

        root.accept(object : JavaRecursiveElementWalkingVisitor() {
            override fun visitMethodCallExpression(expression: PsiMethodCallExpression) {
                super.visitMethodCallExpression(expression)

                val chainInfo = LStringRendererUtil.getLChainInfo(expression) ?: return
                if (processedStarts.contains(chainInfo.lCall.textRange.startOffset)) {
                    return
                }
                processedStarts.add(chainInfo.lCall.textRange.startOffset)

                val range = TextRange(chainInfo.lCall.textRange.startOffset, chainInfo.foldEnd.textRange.endOffset)
                descriptors.add(FoldingDescriptor(chainInfo.lCall.node, range, group))
            }
        })
        return descriptors.toTypedArray()
    }

    override fun getPlaceholderText(node: ASTNode): String? {
        val lCall = node.psi as? PsiMethodCallExpression ?: return null
        val key = LStringRendererUtil.getKeyFromLCall(lCall) ?: return null
        val translation = LStringRendererUtil.getTranslation(key)
        return if (translation == "l\"$key\"") translation else "\"$translation\""
    }

    override fun isCollapsedByDefault(node: ASTNode): Boolean {
        return true
    }
} 