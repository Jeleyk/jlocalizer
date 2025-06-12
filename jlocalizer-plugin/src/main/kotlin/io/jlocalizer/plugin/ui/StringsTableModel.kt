package io.jlocalizer.plugin.ui

import com.intellij.openapi.project.Project
import io.jlocalizer.plugin.index.LKeyIndexUtil
import io.jlocalizer.plugin.renderer.LStringRendererUtil
import javax.swing.table.AbstractTableModel
import com.intellij.openapi.project.DumbService
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ReadAction

/**
 * Табличная модель, отображающая все ключи локализации проекта и текущий перевод
 * (с учётом глобального контекста JLocalizer).
 */
class StringsTableModel(private val project: Project) : AbstractTableModel() {

    /** Текущий выбранный файл ресурсов; null = все файлы. */
    var currentPropertiesFile: com.intellij.lang.properties.psi.PropertiesFile? = null
        set(value) {
            field = value
            reload(lastFilter)
        }

    private val keys = mutableListOf<String>()
    private val filteredKeys = mutableListOf<String>()

    private var lastFilter: String = ""

    init {
        reload()
    }

    /**
     * Обновляет список ключей либо из выбранного файла, либо из всего индекса.
     */
    fun reload(filter: String = lastFilter) {
        lastFilter = filter
        keys.clear()

        val dumbService = DumbService.getInstance(project)
        if (dumbService.isDumb) {
            // Индексация идёт – отложим перезагрузку, чтобы избежать IndexNotReadyException
            dumbService.runWhenSmart {
                ApplicationManager.getApplication().invokeLater { reload(filter) }
            }
            // Пока показываем предыдущие данные
            fireTableDataChanged()
            return
        }

        if (currentPropertiesFile == null) {
            // Все файлы – используем индекс (под read action) асинхронно
            ApplicationManager.getApplication().executeOnPooledThread {
                val fetched = ReadAction.compute<List<String>, RuntimeException> {
                    LKeyIndexUtil.getAllKeys(project).toList()
                }
                ApplicationManager.getApplication().invokeLater {
                    keys.clear(); keys.addAll(fetched); applyFilter(filter)
                }
            }
            return
        } else {
            keys.addAll(currentPropertiesFile!!.properties.mapNotNull { it.key })
        }

        applyFilter(filter)
    }

    fun applyFilter(filter: String) {
        lastFilter = filter
        filteredKeys.clear()
        if (filter.isBlank()) {
            filteredKeys.addAll(keys)
        } else {
            val lower = filter.lowercase()
            filteredKeys.addAll(keys.filter { it.lowercase().contains(lower) })
        }
        fireTableDataChanged()
    }

    override fun getRowCount(): Int = filteredKeys.size

    override fun getColumnCount(): Int = 2

    override fun getColumnName(column: Int): String {
        return when (column) {
            0 -> "Key"
            1 -> "Translation"
            else -> super.getColumnName(column)
        }
    }

    override fun getValueAt(rowIndex: Int, columnIndex: Int): Any {
        val key = filteredKeys[rowIndex]
        return when (columnIndex) {
            0 -> key
            1 -> valueForKey(key)
            else -> ""
        }
    }

    private fun valueForKey(key: String): String {
        currentPropertiesFile?.let { pf ->
            return pf.findPropertyByKey(key)?.value ?: ""
        }
        return LStringRendererUtil.getTranslation(key)
    }

    fun getKeyAt(row: Int): String? = filteredKeys.getOrNull(row)

    /* ===== РЕДАКТИРОВАНИЕ ЯЧЕЕК ===== */
    override fun isCellEditable(rowIndex: Int, columnIndex: Int): Boolean {
        // Разрешаем редактирование перевода только если выбран конкретный файл.
        return columnIndex == 1 && currentPropertiesFile != null
    }

    override fun setValueAt(aValue: Any?, rowIndex: Int, columnIndex: Int) {
        if (columnIndex != 1 || currentPropertiesFile == null) return
        val key = filteredKeys[rowIndex]
        val newVal = aValue?.toString() ?: ""

        val propFile = currentPropertiesFile ?: return
        val project = propFile.project
        com.intellij.openapi.command.WriteCommandAction.runWriteCommandAction(project) {
            val property = propFile.findPropertyByKey(key)
            if (property != null) {
                property.setValue(newVal)
            } else {
                propFile.addProperty(key, newVal)
            }
        }
        // Обновляем отображение
        reload(lastFilter)
    }

    /* ===== СТАТИСТИКА ===== */
    fun stats(): Pair<Int, Int> {
        val total = keys.size
        val translated = when {
            currentPropertiesFile != null -> {
                keys.count { key ->
                    currentPropertiesFile!!.findPropertyByKey(key)?.value?.isNotBlank() == true
                }
            }
            else -> total // когда совокупный режим – считаем всё переведённым, так как перевод подтягивается с fallback
        }
        return total to translated
    }
} 