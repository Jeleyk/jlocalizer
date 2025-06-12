package io.jlocalizer.plugin.util

import com.intellij.codeInsight.daemon.DaemonCodeAnalyzer
import com.intellij.codeInsight.hints.InlayHintsFactory
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.editor.FoldRegion
import com.intellij.openapi.editor.event.EditorFactoryEvent
import com.intellij.openapi.editor.event.EditorFactoryListener
import com.intellij.openapi.editor.ex.FoldingListener
import com.intellij.openapi.editor.ex.FoldingModelEx
import com.intellij.openapi.editor.ex.EditorEx
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity

/**
 * Следит за изменением состояния fold-регионов и форсирует пересчёт Inlay-подсказок,
 * чтобы стрелка «→ перевод» мгновенно появлялась/скрывалась при разворачивании/сворачивании.
 */
class FoldingInlaySync : ProjectActivity {
    override suspend fun execute(project: Project) {
        val editorFactory = EditorFactory.getInstance()

        fun attachToEditor(editor: com.intellij.openapi.editor.Editor) {
            val ex = editor as? EditorEx ?: return
            val foldingEx = ex.foldingModel as? FoldingModelEx ?: return

            // Подписываемся на изменения свёрнутых регионов в конкретном редакторе.
            foldingEx.addListener(object : FoldingListener {
                override fun onFoldRegionStateChange(region: FoldRegion) {
                    InlayHintsFactory.forceHintsUpdateOnNextPass()
                    DaemonCodeAnalyzer.getInstance(project).restart()
                }

                override fun onFoldProcessingEnd() {}
            }, project)
        }

        // Подключаемся к уже открытым редакторам.
        editorFactory.allEditors.forEach { attachToEditor(it) }

        // И к будущим.
        editorFactory.addEditorFactoryListener(object : EditorFactoryListener {
            override fun editorCreated(event: EditorFactoryEvent) {
                attachToEditor(event.editor)
            }
        }, project)
    }
} 