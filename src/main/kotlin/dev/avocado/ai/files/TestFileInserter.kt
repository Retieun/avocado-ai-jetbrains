package dev.avocado.ai.files

import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VfsUtil
import com.intellij.openapi.vfs.VirtualFile
import java.nio.charset.StandardCharsets

class TestFileInserter {
    fun insert(project: Project, sourceFile: VirtualFile, generatedCode: String): TestFileTarget {
        val baseDir = project.basePath
            ?.let { LocalFileSystem.getInstance().findFileByPath(it) }
            ?: sourceFile.parent
        val sourceRelativePath = VfsUtil.getRelativePath(sourceFile, baseDir) ?: sourceFile.name
        val testFileName = "test_${sourceFile.name}"
        val testsDir = baseDir.findChild("tests")
        val existingTestsFile = testsDir?.findChild(testFileName)
        val adjacentTestsFile = sourceFile.parent.findChild(testFileName)

        val existing = buildSet {
            add(sourceRelativePath)
            existingTestsFile?.let { add("tests/${it.name}") }
            adjacentTestsFile?.let {
                VfsUtil.getRelativePath(it, baseDir)?.let(::add)
            }
            testsDir?.let { add("tests/.avocado-placeholder") }
        }
        val target = TestFileResolver().resolve(sourceRelativePath, existing)

        WriteCommandAction.runWriteCommandAction(project, "Insert Avocado AI Tests", null, Runnable {
            val targetFile = findOrCreate(baseDir, target.path)
            val existingText = String(targetFile.contentsToByteArray(), targetFile.charset)
            val separator = if (existingText.isBlank()) "" else "\n\n"
            val updated = existingText.trimEnd() + separator + generatedCode.trim() + "\n"
            targetFile.setBinaryContent(updated.toByteArray(StandardCharsets.UTF_8))
        })

        return target
    }

    private fun findOrCreate(baseDir: VirtualFile, relativePath: String): VirtualFile {
        val normalized = relativePath.replace('\\', '/')
        val dirPath = normalized.substringBeforeLast("/", missingDelimiterValue = "")
        val fileName = normalized.substringAfterLast("/")
        val dir = if (dirPath.isBlank()) baseDir else VfsUtil.createDirectories("${baseDir.path}/$dirPath")
        return dir.findChild(fileName) ?: dir.createChildData(this, fileName)
    }
}
