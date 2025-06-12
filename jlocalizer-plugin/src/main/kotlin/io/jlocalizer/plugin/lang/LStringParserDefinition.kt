package io.jlocalizer.plugin.lang

import com.intellij.lang.ASTNode
import com.intellij.lang.ParserDefinition
import com.intellij.lang.PsiParser
import com.intellij.lexer.Lexer
import com.intellij.openapi.project.Project
import com.intellij.psi.FileViewProvider
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.tree.IFileElementType
import com.intellij.psi.tree.TokenSet
import io.jlocalizer.plugin.lang.parser.LStringParser
import io.jlocalizer.plugin.lang.psi.LStringFile
import io.jlocalizer.plugin.lang.psi.LStringTypes

class LStringParserDefinition : ParserDefinition {
    override fun createLexer(project: Project): Lexer = LStringLexerAdapter()

    override fun createParser(project: Project): PsiParser = LStringParser()

    override fun getFileNodeType(): IFileElementType = FILE

    override fun getCommentTokens(): TokenSet = TokenSet.EMPTY

    override fun getStringLiteralElements(): TokenSet = TokenSet.EMPTY

    override fun createElement(node: ASTNode): PsiElement {
        return LStringTypes.Factory.createElement(node)
    }

    override fun createFile(viewProvider: FileViewProvider): PsiFile = LStringFile(viewProvider)

    companion object {
        val FILE = IFileElementType(LStringLanguage)
    }
} 