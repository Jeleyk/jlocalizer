package io.jlocalizer.plugin.lang;

import com.intellij.lexer.FlexLexer;
import com.intellij.psi.tree.IElementType;
import io.jlocalizer.plugin.lang.psi.LStringTypes;
import static com.intellij.psi.TokenType.BAD_CHARACTER;
import static com.intellij.psi.TokenType.WHITE_SPACE;

%%

%class LStringLexer
%implements FlexLexer
%unicode
%function advance
%type IElementType
%eof{  return;
%eof}

CRLF=[\\r\\n|\\r|\\n]
WHITE_SPACE=[ \\t]
IDENTIFIER=[a-zA-Z0-9_-]+

%state WAITING_VALUE

%%

<YYINITIAL> {IDENTIFIER} {
    yypushback(yylength());
    yybegin(WAITING_VALUE);
}

<WAITING_VALUE> {
    {IDENTIFIER}                { return LStringTypes.KEY_PART; }
    "."                         { return LStringTypes.SEPARATOR; }
}

{WHITE_SPACE}+ { return WHITE_SPACE; }
{CRLF}+ { return WHITE_SPACE; }

[^] { return BAD_CHARACTER; } 