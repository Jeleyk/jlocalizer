package io.jlocalizer.plugin.tests

import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import io.jlocalizer.plugin.lang.psi.LStringFullKey
import com.intellij.psi.PsiFileFactory
import io.jlocalizer.plugin.lang.LStringLanguage

class LStringParsingTest : BasePlatformTestCase() {
    fun `test full key parsed`() {
        val psiFile = PsiFileFactory.getInstance(project)
            .createFileFromText("dummy.lstring", LStringLanguage, "greetings.hello")
        val key = PsiTreeUtil.findChildOfType(psiFile, LStringFullKey::class.java)
        assertNotNull("FULL_KEY node should be present", key)
        assertEquals("greetings.hello", key!!.text)
    }
} 