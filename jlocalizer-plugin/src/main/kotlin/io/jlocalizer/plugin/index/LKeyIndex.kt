package io.jlocalizer.plugin.index

import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.util.indexing.*
import com.intellij.util.io.DataExternalizer
import com.intellij.util.io.EnumeratorStringDescriptor
import com.intellij.util.io.KeyDescriptor
import java.io.DataInput
import java.io.DataOutput
import java.io.IOException
import java.util.*

class LKeyIndex : FileBasedIndexExtension<String, Void?>() {

    companion object {
        val NAME = ID.create<String, Void?>("jlocalizer.lkey.index")
    }

    override fun getName(): ID<String, Void?> = NAME

    override fun getIndexer(): DataIndexer<String, Void?, FileContent> {
        return DataIndexer { inputData ->
            val properties = Properties()
            try {
                properties.load(inputData.contentAsText.toString().reader())
            } catch (e: IOException) {
                // Ignore malformed properties files
                return@DataIndexer emptyMap()
            }
            val map = mutableMapOf<String, Void?>()
            properties.stringPropertyNames().forEach { key ->
                map[key] = null
            }
            map
        }
    }

    override fun getKeyDescriptor(): KeyDescriptor<String> = EnumeratorStringDescriptor.INSTANCE

    override fun getValueExternalizer(): DataExternalizer<Void?> {
        return object : DataExternalizer<Void?> {
            override fun save(out: DataOutput, value: Void?) {}
            override fun read(input: DataInput): Void? = null
        }
    }

    override fun getVersion(): Int = 1

    override fun getInputFilter(): FileBasedIndex.InputFilter {
        return FileBasedIndex.InputFilter { file ->
            if (file.extension != "properties") return@InputFilter false

            // Игнорируем gradle.properties и другие конфигурационные файлы в корне проекта.
            if (file.name.equals("gradle.properties", ignoreCase = true)) return@InputFilter false

            val path = file.path.replace('\\', '/') // унифицируем разделитель
            // Принимаем только файлы внутри src/.../resources или src/.../res
            path.contains("/src/")
        }
    }

    override fun dependsOnFileContent(): Boolean = true
}

object LKeyIndexUtil {
    fun getAllKeys(project: Project): Collection<String> {
        val keys = mutableListOf<String>()
        FileBasedIndex.getInstance().processAllKeys(
            LKeyIndex.NAME,
            { key ->
                keys.add(key)
                true
            },
            GlobalSearchScope.allScope(project),
            null
        )
        return keys
    }
} 