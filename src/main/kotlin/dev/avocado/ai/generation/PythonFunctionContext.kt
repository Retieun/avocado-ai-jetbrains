package dev.avocado.ai.generation

data class PythonFunctionContext(
    val fileName: String,
    val relativePath: String?,
    val language: String,
    val functionName: String,
    val parameters: List<String>,
    val returnAnnotation: String?,
    val docstring: String?,
    val containingClass: String?,
    val imports: List<String>,
    val body: String,
)
