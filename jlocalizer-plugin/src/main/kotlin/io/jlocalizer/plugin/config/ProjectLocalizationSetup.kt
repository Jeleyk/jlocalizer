package io.jlocalizer.plugin.config

import com.intellij.codeInsight.daemon.DaemonCodeAnalyzer
import com.intellij.codeInsight.folding.CodeFoldingManager
import com.intellij.codeInsight.hints.InlayHintsFactory
import com.intellij.lang.properties.PropertiesFileType
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity
import com.intellij.openapi.vfs.newvfs.BulkFileListener
import com.intellij.openapi.vfs.newvfs.events.VFileEvent
import io.jlocalizer.api.config.JLocalizerConfig
import io.jlocalizer.api.LocalizationContext
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.TextEditor
import com.intellij.openapi.application.ApplicationManager
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.PsiMethodCallExpression
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiManager
import com.intellij.psi.PsiTreeChangeAdapter
import com.intellij.psi.PsiTreeChangeEvent

class ProjectLocalizationSetup : ProjectActivity {
    override suspend fun execute(project: Project) {
        val storage = ProjectMessageStorage(project)
        JLocalizerConfig()
            .addStorage(storage)
            .fallback(LocalizationContext("en", null)) // Sensible fallback
            .installGlobal()

        fun refreshAllEditors() {
            storage.clearCaches()
            /* debug removed */

            @Suppress("UnstableApiUsage")
            InlayHintsFactory.forceHintsUpdateOnNextPass()
            DaemonCodeAnalyzer.getInstance(project).restart()
            /* debug removed */

            // Переустанавливаем глобальный провайдер, чтобы очистить кеши в DefaultLocalizationProvider
            JLocalizerConfig()
                .addStorage(storage)
                .fallback(LocalizationContext("en", null))
                .installGlobal()

            ApplicationManager.getApplication().invokeLater {
                ApplicationManager.getApplication().runWriteAction {
                    val fileEditorManager = FileEditorManager.getInstance(project)
                    for (editor in fileEditorManager.allEditors) {
                        if (editor is TextEditor) {
                            CodeFoldingManager.getInstance(project).updateFoldRegions(editor.editor)

                            val e = editor.editor
                            e.foldingModel.runBatchFoldingOperation {
                                for (region in e.foldingModel.allFoldRegions) {
                                    if (!region.isValid) continue
                                    if (region.group?.toString()?.contains("jlocalizer") != true) continue

                                    val psiFile = PsiDocumentManager.getInstance(project).getPsiFile(e.document) ?: continue
                                    val element = psiFile.findElementAt(region.startOffset) ?: continue
                                    val call = PsiTreeUtil.getParentOfType(element, PsiMethodCallExpression::class.java)
                                    val key = call?.let { io.jlocalizer.plugin.renderer.LStringRendererUtil.getKeyFromLCall(it) } ?: continue
                                    val translation = io.jlocalizer.plugin.renderer.LStringRendererUtil.getTranslation(key)
                                    val newText = if (translation == "l\"$key\"") translation else "\"$translation\""
                                    if (region.placeholderText != newText) {
                                        region.placeholderText = newText
                                        e.contentComponent.repaint()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // VFS listener – срабатывает при сохранении файла
        project.messageBus.connect().subscribe(
            com.intellij.openapi.vfs.VirtualFileManager.VFS_CHANGES,
            object : BulkFileListener {
                override fun after(events: List<VFileEvent>) {
                    val propertiesChanged = events.any { it.file?.fileType == PropertiesFileType.INSTANCE }
                    /* debug removed */
                    if (propertiesChanged) {
                        refreshAllEditors()
                    }
                }
            }
        )

        // Psi listener – реагирует на изменения содержимого .properties до сохранения
        PsiManager.getInstance(project).addPsiTreeChangeListener(object : PsiTreeChangeAdapter() {
            override fun childrenChanged(event: PsiTreeChangeEvent) {
                if (event.file?.fileType == PropertiesFileType.INSTANCE) {
                    /* debug removed */
                    refreshAllEditors()
                }
            }
        }, project)
    }
} 