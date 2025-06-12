package io.jlocalizer.plugin.tests

import com.intellij.testFramework.fixtures.BasePlatformTestCase
import io.jlocalizer.plugin.index.LKeyIndexUtil

class LKeyIndexTest : BasePlatformTestCase() {
    fun `test key from properties appears in index`() {
        // Arrange: создаём properties-файл в ресурсах проекта
        myFixture.addFileToProject(
            "src/main/resources/messages.properties",
            "hello=Hello world"
        )

        // Act
        val keys = LKeyIndexUtil.getAllKeys(project)

        // Assert
        assertTrue("Ключ 'hello' должен присутствовать в индексе", "hello" in keys)
    }
} 