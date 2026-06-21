package dev.avocado.ai.generation

class PromptBuilder {
    fun build(context: PythonFunctionContext): String = buildString {
        appendLine("You are Avocado AI, a PyCharm assistant that writes concise pytest tests.")
        appendLine("Use only the function context below. Do not assume hidden project context.")
        appendLine("Return plain Python pytest code only. Do not use markdown fences or commentary.")
        appendLine("Cover normal cases, edge cases, and error cases visible from the function body.")
        appendLine()
        appendLine("File: ${context.relativePath ?: context.fileName}")
        appendLine("Language: ${context.language}")
        appendLine("Function name: ${context.functionName}")
        context.containingClass?.let { appendLine("Containing class: $it") }
        appendLine("Parameters: ${context.parameters.joinToString(", ").ifBlank { "(none)" }}")
        appendLine("Return annotation: ${context.returnAnnotation ?: "(none)"}")
        appendLine("Docstring: ${context.docstring ?: "(none)"}")
        appendLine()
        appendLine("Imports from current file:")
        if (context.imports.isEmpty()) {
            appendLine("(none)")
        } else {
            context.imports.forEach { appendLine(it) }
        }
        appendLine()
        appendLine("Function source:")
        appendLine(context.body)
    }
}
