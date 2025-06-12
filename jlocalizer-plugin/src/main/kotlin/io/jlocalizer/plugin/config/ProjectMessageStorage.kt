package io.jlocalizer.plugin.config

import com.intellij.lang.properties.PropertiesFileType
import com.intellij.lang.properties.psi.PropertiesFile
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiManager
import com.intellij.psi.search.FileTypeIndex
import com.intellij.psi.search.GlobalSearchScope
import io.jlocalizer.api.spi.MessageStorage
import io.jlocalizer.api.LocalizationContext
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

class ProjectMessageStorage(private val project: Project) : MessageStorage {

    private val bundleCache = ConcurrentHashMap<LocalizationContext, Map<String, String>>()
    private val fileStructureCache = ConcurrentHashMap<String, Map<Locale, PropertiesFile>>()
    private val isCacheBuilt = AtomicBoolean(false)

    private val fileNameRegex = "(.+?)(_([a-z]{2})(_([A-Z]{2}))?)?\\.properties".toRegex()

    override fun loadBundle(ctx: LocalizationContext): Map<String, String> {
        return bundleCache.computeIfAbsent(ctx) {
            if (!isCacheBuilt.get()) {
                buildFileStructureCache()
            }

            val result = mutableMapOf<String, String>()
            fileStructureCache.keys.forEach { baseName ->
                result.putAll(loadBundleForBaseName(baseName, ctx))
            }
            Collections.unmodifiableMap(result)
        }
    }

    private fun loadBundleForBaseName(baseName: String, ctx: LocalizationContext): Map<String, String> {
        val result = mutableMapOf<String, String>()
        val localesForBaseName = fileStructureCache[baseName] ?: return emptyMap()

        val fallbackChain = getFallbackChain(ctx.asLocale())
        for (locale in fallbackChain.reversed()) { // from root to specific
            localesForBaseName[locale]?.let { propertiesFile ->
                propertiesFile.properties.forEach { prop ->
                    prop.key?.let { key ->
                        result[key] = prop.value ?: ""
                    }
                }
            }
        }
        return result
    }

    private fun getFallbackChain(locale: Locale): List<Locale> {
        val chain = mutableListOf<Locale>()
        var current = locale
        while (true) {
            chain.add(current)
            if (current.language.isEmpty()) break
            val next = Locale.forLanguageTag(current.toLanguageTag().substringBeforeLast('-', ""))
            if (next == current) break
            current = next
        }
        if (Locale.ROOT !in chain) {
            chain.add(Locale.ROOT)
        }
        return chain
    }

    @Synchronized
    private fun buildFileStructureCache() {
        fileStructureCache.clear()
        val psiManager = PsiManager.getInstance(project)
        val projectScope = GlobalSearchScope.projectScope(project)
        val propertiesVirtualFiles = FileTypeIndex.getFiles(PropertiesFileType.INSTANCE, projectScope)

        for (virtualFile in propertiesVirtualFiles) {
            val (baseName, locale) = parseFileName(virtualFile.name)
            if (baseName != null) {
                val propertiesFile = psiManager.findFile(virtualFile) as? PropertiesFile ?: continue
                val localesForBaseName = fileStructureCache.computeIfAbsent(baseName) { ConcurrentHashMap() }
                (localesForBaseName as MutableMap)[locale] = propertiesFile
            }
        }
        isCacheBuilt.set(true)
    }

    private fun parseFileName(fileName: String): Pair<String?, Locale> {
        val match = fileNameRegex.matchEntire(fileName) ?: return null to Locale.ROOT
        val baseName = match.groups[1]?.value
        val lang = match.groups[3]?.value
        val country = match.groups[5]?.value

        val locale = when {
            lang != null && country != null -> Locale(lang, country)
            lang != null -> Locale(lang)
            else -> Locale.ROOT
        }
        return baseName to locale
    }
    
    fun clearCaches() {
        isCacheBuilt.set(false)
        bundleCache.clear()
        fileStructureCache.clear()
    }
} 