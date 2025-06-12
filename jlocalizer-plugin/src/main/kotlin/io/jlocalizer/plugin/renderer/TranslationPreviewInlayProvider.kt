package io.jlocalizer.plugin.renderer

import com.intellij.codeInsight.hints.*
import com.intellij.openapi.editor.Editor
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiMethodCallExpression
import javax.swing.JComponent
import javax.swing.JPanel

@Suppress("UnstableApiUsage")
class TranslationPreviewInlayProvider : InlayHintsProvider<NoSettings> {

    override val key: SettingsKey<NoSettings> = SettingsKey("jlocalizer.translation.preview")
    override val name: String = "Translation preview"
    override val previewText: String = """l("user.greeting").p("name", "User").toString() // -> Hello, User!"""

    override fun createSettings(): NoSettings = NoSettings()

    override fun getCollectorFor(file: PsiFile, editor: Editor, settings: NoSettings, sink: InlayHintsSink): InlayHintsCollector {
        return object : FactoryInlayHintsCollector(editor) {
            private val seenRoots = mutableSetOf<Int>()
            override fun collect(element: PsiElement, editor: Editor, sink: InlayHintsSink): Boolean {
                if (element !is PsiMethodCallExpression) {
                    return true
                }

                /* debug removed */

                val chainInfo = LStringRendererUtil.getLChainInfo(element) ?: run {
                    /* debug removed */
                    return true
                }

                // Only add the hint to the final element of the chain.
                if (element != chainInfo.foldEnd) {
                    /* debug removed */
                    return true
                }

                // Deduplicate: process once per root when we ARE at the foldEnd (только здесь добавляем).
                val rootOffset = chainInfo.lCall.textRange.startOffset
                if (!seenRoots.add(rootOffset)) {
                    /* debug removed */
                    return true
                }

                // Показываем подсказку, только если наша l-цепочка сейчас развёрнута. Проверяем
                // точное совпадение со свёрнутым регионом, созданным LStringFoldingBuilder.
                val region = editor.foldingModel.getCollapsedRegionAtOffset(chainInfo.lCall.textRange.startOffset)
                val isChainCollapsed = region != null &&
                        region.startOffset == chainInfo.lCall.textRange.startOffset &&
                        region.endOffset == chainInfo.foldEnd.textRange.endOffset

                /* debug removed */

                if (isChainCollapsed) {
                    return true
                }

                val key = LStringRendererUtil.getKeyFromLCall(chainInfo.lCall) ?: return true
                /* debug removed */
                val translation = LStringRendererUtil.getTranslation(key)
                /* debug removed */
                if (translation != "l\"$key\"") {
                    val presentation = factory.text("-> $translation")
                    sink.addInlineElement(element.textRange.endOffset, false, presentation, false)
                    /* debug removed */
                }
                return true
            }
        }
    }

    override fun createConfigurable(settings: NoSettings): ImmediateConfigurable {
        return object : ImmediateConfigurable {
            override fun createComponent(listener: ChangeListener): JComponent = JPanel()
        }
    }
} 