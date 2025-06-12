// This is a generated file. Not intended for manual editing.
package io.jlocalizer.plugin.lang.parser;

import com.intellij.lang.PsiBuilder;
import com.intellij.lang.PsiBuilder.Marker;
import static io.jlocalizer.plugin.lang.psi.LStringTypes.*;
import static com.intellij.lang.parser.GeneratedParserUtilBase.*;
import com.intellij.psi.tree.IElementType;
import com.intellij.lang.ASTNode;
import com.intellij.psi.tree.TokenSet;
import com.intellij.lang.PsiParser;
import com.intellij.lang.LightPsiParser;

@SuppressWarnings({"SimplifiableIfStatement", "UnusedAssignment"})
public class LStringParser implements PsiParser, LightPsiParser {

  public ASTNode parse(IElementType root_, PsiBuilder builder_) {
    parseLight(root_, builder_);
    return builder_.getTreeBuilt();
  }

  public void parseLight(IElementType root_, PsiBuilder builder_) {
    boolean result_;
    builder_ = adapt_builder_(root_, builder_, this, null);
    Marker marker_ = enter_section_(builder_, 0, _COLLAPSE_, null);
    result_ = parse_root_(root_, builder_);
    exit_section_(builder_, 0, marker_, root_, result_, true, TRUE_CONDITION);
  }

  protected boolean parse_root_(IElementType root_, PsiBuilder builder_) {
    return parse_root_(root_, builder_, 0);
  }

  static boolean parse_root_(IElementType root_, PsiBuilder builder_, int level_) {
    return lstringFile(builder_, level_ + 1);
  }

  /* ********************************************************** */
  // (KEY_PART | SEPARATOR)+
  public static boolean full_key(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "full_key")) return false;
    if (!nextTokenIs(builder_, "<full key>", KEY_PART, SEPARATOR)) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_, level_, _NONE_, FULL_KEY, "<full key>");
    result_ = full_key_0(builder_, level_ + 1);
    while (result_) {
      int pos_ = current_position_(builder_);
      if (!full_key_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "full_key", pos_)) break;
    }
    exit_section_(builder_, level_, marker_, result_, false, null);
    return result_;
  }

  // KEY_PART | SEPARATOR
  private static boolean full_key_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "full_key_0")) return false;
    boolean result_;
    result_ = consumeToken(builder_, KEY_PART);
    if (!result_) result_ = consumeToken(builder_, SEPARATOR);
    return result_;
  }

  /* ********************************************************** */
  // (full_key)*
  static boolean lstringFile(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lstringFile")) return false;
    while (true) {
      int pos_ = current_position_(builder_);
      if (!lstringFile_0(builder_, level_ + 1)) break;
      if (!empty_element_parsed_guard_(builder_, "lstringFile", pos_)) break;
    }
    return true;
  }

  // (full_key)
  private static boolean lstringFile_0(PsiBuilder builder_, int level_) {
    if (!recursion_guard_(builder_, level_, "lstringFile_0")) return false;
    boolean result_;
    Marker marker_ = enter_section_(builder_);
    result_ = full_key(builder_, level_ + 1);
    exit_section_(builder_, marker_, null, result_);
    return result_;
  }

}
