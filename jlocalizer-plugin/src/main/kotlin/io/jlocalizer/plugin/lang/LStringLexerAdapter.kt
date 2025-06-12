package io.jlocalizer.plugin.lang

import com.intellij.lexer.FlexAdapter

class LStringLexerAdapter : FlexAdapter(LStringLexer(null)) 