// This is a generated file. Not intended for manual editing.
package io.jlocalizer.plugin.lang.psi.impl;

import java.util.List;
import org.jetbrains.annotations.*;
import com.intellij.lang.ASTNode;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.util.PsiTreeUtil;
import static io.jlocalizer.plugin.lang.psi.LStringTypes.*;
import io.jlocalizer.plugin.lang.psi.*;

public class LStringFullKeyImpl extends LStringKeyMixin implements LStringFullKey {

  public LStringFullKeyImpl(ASTNode node) {
    super(node);
  }

  public void accept(@NotNull LStringVisitor visitor) {
    visitor.visitFullKey(this);
  }

  @Override
  public void accept(@NotNull PsiElementVisitor visitor) {
    if (visitor instanceof LStringVisitor) accept((LStringVisitor)visitor);
    else super.accept(visitor);
  }

}
