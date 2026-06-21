package dev.avocado.ai.psi

import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ProjectFileIndex
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.python.psi.PyClass
import com.jetbrains.python.psi.PyFile
import com.jetbrains.python.psi.PyFunction
import dev.avocado.ai.generation.PythonFunctionContext

class PythonFunctionReader {
    fun read(project: Project, editor: Editor, psiFile: PsiFile): ReadResult {
        if (psiFile !is PyFile) {
            return ReadResult.Unsupported("Avocado AI supports Python files only.")
        }

        PsiDocumentManager.getInstance(project).commitDocument(editor.document)
        val offset = editor.caretModel.offset.coerceAtMost(editor.document.textLength)
        val element = psiFile.findElementAt(offset) ?: psiFile.findElementAt((offset - 1).coerceAtLeast(0))
        val function = PsiTreeUtil.getParentOfType(element, PyFunction::class.java, false)
            ?: return ReadResult.Unsupported("Place the caret inside a Python function.")

        val fileName = psiFile.virtualFile?.name ?: psiFile.name
        val relativePath = psiFile.virtualFile?.let {
            ProjectFileIndex.getInstance(project).getContentRootForFile(it)?.let { root ->
                it.path.removePrefix(root.path).trimStart('/', '\\')
            }
        }

        return ReadResult.Context(
            PythonFunctionContext(
                fileName = fileName,
                relativePath = relativePath,
                language = "Python",
                functionName = function.name ?: "(anonymous)",
                parameters = extractParameters(function),
                returnAnnotation = extractReturnAnnotation(function),
                docstring = extractDocstring(function),
                containingClass = PsiTreeUtil.getParentOfType(function, PyClass::class.java)?.name,
                imports = extractImports(psiFile),
                body = function.text,
            )
        )
    }

    private fun extractParameters(function: PyFunction): List<String> {
        val signature = extractSignature(function.text) ?: return emptyList()
        val start = signature.indexOf('(')
        val end = signature.lastIndexOf(')')
        if (start < 0 || end <= start) return emptyList()
        return splitTopLevelCommaSeparated(signature.substring(start + 1, end))
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }

    private fun extractReturnAnnotation(function: PyFunction): String? {
        val signature = extractSignature(function.text) ?: return null
        val end = signature.lastIndexOf(')')
        if (end < 0) return null
        val suffix = signature.substring(end + 1).trim()
        if (!suffix.startsWith("->")) return null
        return suffix.removePrefix("->").trim().removeSuffix(":").trim().takeIf { it.isNotBlank() }
    }

    private fun extractDocstring(function: PyFunction): String? {
        val afterSignature = function.text.substringAfterSignature() ?: return null
        val trimmed = afterSignature.trimStart()
        val quote = when {
            trimmed.startsWith("\"\"\"") -> "\"\"\""
            trimmed.startsWith("'''") -> "'''"
            else -> return null
        }
        val withoutStart = trimmed.removePrefix(quote)
        val end = withoutStart.indexOf(quote)
        if (end < 0) return null
        return withoutStart.substring(0, end).trim().takeIf { it.isNotBlank() }
    }

    private fun extractSignature(functionText: String): String? {
        val lines = functionText.lineSequence()
            .dropWhile { line ->
                val trimmed = line.trimStart()
                trimmed.startsWith("@") || trimmed.isBlank()
            }
        val builder = StringBuilder()
        var parenDepth = 0
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isBlank()) continue
            if (builder.isNotEmpty()) builder.append(' ')
            builder.append(trimmed)
            trimmed.forEach { char ->
                when (char) {
                    '(' -> parenDepth++
                    ')' -> parenDepth--
                }
            }
            if (parenDepth <= 0 && trimmed.endsWith(":")) {
                return builder.toString()
            }
        }
        return builder.toString().takeIf { it.isNotBlank() }
    }

    private fun String.substringAfterSignature(): String? {
        val lines = lineSequence().toList()
        var seenFunctionHeader = false
        var parenDepth = 0
        for ((index, line) in lines.withIndex()) {
            val trimmed = line.trimStart()
            if (!seenFunctionHeader) {
                if (trimmed.startsWith("def ") || trimmed.startsWith("async def ")) {
                    seenFunctionHeader = true
                } else {
                    continue
                }
            }
            line.forEach { char ->
                when (char) {
                    '(' -> parenDepth++
                    ')' -> parenDepth--
                }
            }
            if (seenFunctionHeader && parenDepth <= 0 && trimmed.trimEnd().endsWith(":")) {
                return lines.drop(index + 1).joinToString("\n")
            }
        }
        return null
    }

    private fun splitTopLevelCommaSeparated(text: String): List<String> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var bracketDepth = 0
        var quote: Char? = null
        var index = 0
        while (index < text.length) {
            val char = text[index]
            val previous = text.getOrNull(index - 1)
            if (quote != null) {
                current.append(char)
                if (char == quote && previous != '\\') quote = null
            } else {
                when (char) {
                    '\'', '"' -> {
                        quote = char
                        current.append(char)
                    }
                    '(', '[', '{' -> {
                        bracketDepth++
                        current.append(char)
                    }
                    ')', ']', '}' -> {
                        bracketDepth--
                        current.append(char)
                    }
                    ',' -> if (bracketDepth == 0) {
                        parts.add(current.toString())
                        current.clear()
                    } else {
                        current.append(char)
                    }
                    else -> current.append(char)
                }
            }
            index++
        }
        if (current.isNotBlank()) {
            parts.add(current.toString())
        }
        return parts
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .fold(mutableListOf()) { merged, part ->
                if (part == "*" || part == "/") {
                    merged.add(part)
                } else if (merged.lastOrNull() in setOf("*", "/")) {
                    val marker = merged.removeAt(merged.lastIndex)
                    merged.add("$marker, $part")
                } else {
                    merged.add(part)
                }
                merged
            }
    }

    private fun StringBuilder.isNotBlank(): Boolean = any { !it.isWhitespace() }

    private fun extractImports(file: PyFile): List<String> =
        file.text.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("import ") || it.startsWith("from ") }
            .toList()
}

sealed class ReadResult {
    data class Context(val context: PythonFunctionContext) : ReadResult()
    data class Unsupported(val message: String) : ReadResult()
}
