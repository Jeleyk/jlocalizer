// This is a generated file. Not intended for manual editing.
package io.jlocalizer.plugin.lang.psi;

import com.intellij.psi.tree.IElementType;
import com.intellij.psi.PsiElement;
import com.intellij.lang.ASTNode;
import io.jlocalizer.plugin.lang.psi.impl.*;

public interface LStringTypes {

  IElementType FULL_KEY = new LStringElementType("FULL_KEY");

  IElementType KEY_PART = new LStringTokenType("KEY_PART");
  IElementType SEPARATOR = new LStringTokenType("SEPARATOR");

  class Factory {
    public static PsiElement createElement(ASTNode node) {
      IElementType type = node.getElementType();
      if (type == FULL_KEY) {
        return new LStringFullKeyImpl(node);
      }
      throw new AssertionError("Unknown element type: " + type);
    }
  }
}
