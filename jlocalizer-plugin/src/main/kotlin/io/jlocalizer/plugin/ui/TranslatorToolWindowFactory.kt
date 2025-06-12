package io.jlocalizer.plugin.ui

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.SimpleToolWindowPanel
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.util.indexing.FileBasedIndex
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextField
import com.intellij.ui.table.JBTable
import io.jlocalizer.plugin.index.LKeyIndex
import java.awt.BorderLayout
import javax.swing.JPanel
import javax.swing.ListSelectionModel
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.PsiManager
import javax.swing.JComboBox
import javax.swing.DefaultComboBoxModel
import javax.swing.JLabel
import javax.swing.JButton
import com.intellij.openapi.vfs.newvfs.BulkFileListener
import com.intellij.openapi.vfs.newvfs.events.VFileEvent
import com.intellij.openapi.application.runReadAction
import com.intellij.openapi.application.ReadAction

/**
 * Фабрика для панели "Translations" (окно локализатора).
 */
class TranslatorToolWindowFactory : ToolWindowFactory, DumbAware {

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val panel = SimpleToolWindowPanel(true, true)

        val model = StringsTableModel(project)
        val table = JBTable(model)
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION)
        table.tableHeader.reorderingAllowed = false

        // Навигация по двойному клику
        table.addMouseListener(object : java.awt.event.MouseAdapter() {
            override fun mouseClicked(e: java.awt.event.MouseEvent) {
                if (e.clickCount == 2) {
                    val row = table.selectedRow
                    if (row >= 0) {
                        val key = model.getKeyAt(row) ?: return
                        navigateToKey(project, key)
                    }
                }
            }
        })

        val searchField = JBTextField()
        searchField.emptyText.text = "Фильтр ключей…"
        searchField.document.addDocumentListener(object : javax.swing.event.DocumentListener {
            override fun insertUpdate(e: javax.swing.event.DocumentEvent?) = update()
            override fun removeUpdate(e: javax.swing.event.DocumentEvent?) = update()
            override fun changedUpdate(e: javax.swing.event.DocumentEvent?) = update()
            private fun update() { model.applyFilter(searchField.text) }
        })

        // ComboBox со списком resource-файлов
        val filesModel = DefaultComboBoxModel<Any>()
        filesModel.addElement("<Все файлы>")

        // Функция обновления списка файлов
        fun refreshFilesCombo() {
            ApplicationManager.getApplication().executeOnPooledThread {
                val files = ReadAction.compute<List<VirtualFile>, RuntimeException> {
                    collectResourcePropertiesFiles(project)
                }
                ApplicationManager.getApplication().invokeLater {
                    filesModel.removeAllElements()
                    filesModel.addElement("<Все файлы>")
                    files.sortedBy { it.name }.forEach { filesModel.addElement(it) }
                }
            }
        }

        // Заполняем при готовом индексе
        val dumbService = com.intellij.openapi.project.DumbService.getInstance(project)
        if (dumbService.isDumb) {
            dumbService.runWhenSmart { ApplicationManager.getApplication().invokeLater { refreshFilesCombo() } }
        } else {
            refreshFilesCombo()
        }

        // Слушаем VFS на появление новых .properties
        project.messageBus.connect().subscribe(
            com.intellij.openapi.vfs.VirtualFileManager.VFS_CHANGES,
            object : BulkFileListener {
                override fun after(events: List<VFileEvent>) {
                    val needRefresh = events.any { e ->
                        val vf = e.file ?: return@any false
                        vf.extension == "properties" && isResourcePath(vf.path)
                    }
                    if (needRefresh) {
                        ApplicationManager.getApplication().invokeLater { refreshFilesCombo() }
                    }
                }
            }
        )

        val filesCombo = JComboBox(filesModel)
        filesCombo.renderer = javax.swing.DefaultListCellRenderer().apply {
            this.horizontalAlignment = javax.swing.SwingConstants.LEFT
        }
        val syncButton = JButton("Синхронизировать…")
        syncButton.isEnabled = false

        val updateSyncButton: () -> Unit = { syncButton.isEnabled = (model.currentPropertiesFile != null) }

        filesCombo.addActionListener {
            val sel = filesCombo.selectedItem
            if (sel is com.intellij.openapi.vfs.VirtualFile) {
                val psi = PsiManager.getInstance(project).findFile(sel) as? com.intellij.lang.properties.psi.PropertiesFile
                model.currentPropertiesFile = psi
            } else {
                model.currentPropertiesFile = null
            }
            updateSyncButton()
        }

        syncButton.addActionListener {
            val targetFile = model.currentPropertiesFile ?: return@addActionListener
            val allFiles = collectResourcePropertiesFiles(project).filter { it != targetFile.virtualFile }
            if (allFiles.isEmpty()) {
                com.intellij.openapi.ui.Messages.showInfoMessage(project, "Нет других файлов ресурсов для сравнения.", "Синхронизация")
                return@addActionListener
            }

            val names = allFiles.map { it.name }.toTypedArray()
            val chosenIdx = com.intellij.openapi.ui.Messages.showChooseDialog(
                project,
                "Выберите источник ключей:",
                "Синхронизация",
                null,
                names,
                names.first()
            )
            if (chosenIdx < 0) return@addActionListener

            val sourceVF = allFiles[chosenIdx]
            val sourcePF = PsiManager.getInstance(project).findFile(sourceVF) as? com.intellij.lang.properties.psi.PropertiesFile ?: return@addActionListener

            val sourceKeys = sourcePF.properties.mapNotNull { it.key }.toSet()
            val targetKeys = targetFile.properties.mapNotNull { it.key }.toSet()
            val missing = sourceKeys - targetKeys

            if (missing.isEmpty()) {
                com.intellij.openapi.ui.Messages.showInfoMessage(project, "Все ключи уже присутствуют.", "Синхронизация")
                return@addActionListener
            }

            com.intellij.openapi.command.WriteCommandAction.runWriteCommandAction(project) {
                missing.forEach { key -> targetFile.addProperty(key, "") }
            }
            model.reload()
            com.intellij.openapi.ui.Messages.showInfoMessage(project, "Добавлено ${missing.size} ключей.", "Синхронизация завершена")
        }

        val rightTop = JPanel(BorderLayout())
        rightTop.add(filesCombo, BorderLayout.CENTER)
        rightTop.add(syncButton, BorderLayout.EAST)

        // начальное состояние кнопки
        updateSyncButton()

        val topPanel = JPanel(BorderLayout())
        topPanel.add(searchField, BorderLayout.CENTER)
        topPanel.add(rightTop, BorderLayout.EAST)

        panel.setContent(JBScrollPane(table))

        // Строка статистики
        val statsLabel = JLabel()
        fun refreshStats() {
            val (total, translated) = model.stats()
            statsLabel.text = "Переведено: $translated / $total"
        }

        model.addTableModelListener { refreshStats() }
        refreshStats()

        val bottomPanel = JPanel(BorderLayout())
        bottomPanel.add(statsLabel, BorderLayout.WEST)

        panel.add(topPanel, BorderLayout.NORTH)
        panel.add(bottomPanel, BorderLayout.SOUTH)

        val contentManager = toolWindow.contentManager
        val content = contentManager.factory.createContent(panel, "Translations", false)
        contentManager.addContent(content)
    }

    private fun navigateToKey(project: Project, key: String) {
        ApplicationManager.getApplication().runReadAction {
            val scope = GlobalSearchScope.projectScope(project)
            val files: Collection<VirtualFile> = FileBasedIndex.getInstance()
                .getContainingFiles(LKeyIndex.NAME, key, scope)
            val firstFile = files.firstOrNull() ?: return@runReadAction

            val psiFile = PsiManager.getInstance(project).findFile(firstFile)
            val propertiesFile = psiFile as? com.intellij.lang.properties.psi.PropertiesFile ?: return@runReadAction
            val prop = propertiesFile.findPropertyByKey(key) ?: return@runReadAction

            ApplicationManager.getApplication().invokeLater {
                FileEditorManager.getInstance(project).openTextEditor(
                    com.intellij.openapi.fileEditor.OpenFileDescriptor(project, firstFile, 0),
                    true
                )
            }
        }
    }

    override fun shouldBeAvailable(project: Project): Boolean = true

    /** Собирает .properties внутри src/.../resources или src/.../res */
    private fun collectResourcePropertiesFiles(project: Project): List<VirtualFile> {
        val allFiles = com.intellij.psi.search.FileTypeIndex.getFiles(
            com.intellij.lang.properties.PropertiesFileType.INSTANCE,
            GlobalSearchScope.projectScope(project)
        )
        return allFiles.filter { vf -> isResourcePath(vf.path) }
    }

    private fun isResourcePath(pathOriginal: String): Boolean {
        val path = pathOriginal.replace('\\', '/')
        return path.contains("/src/") && (path.contains("/resources/") || path.contains("/res/"))
    }
} 