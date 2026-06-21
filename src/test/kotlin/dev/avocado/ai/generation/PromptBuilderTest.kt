package dev.avocado.ai.generation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptBuilderTest {
    @Test
    fun `prompt includes function context and asks for pytest code only`() {
        val context = PythonFunctionContext(
            fileName = "calculator.py",
            relativePath = "src/calculator.py",
            language = "Python",
            functionName = "divide",
            parameters = listOf("a", "b"),
            returnAnnotation = "float",
            docstring = "Divide a by b.",
            containingClass = null,
            imports = listOf("import pytest"),
            body = "def divide(a: float, b: float) -> float:\n    if b == 0:\n        raise ValueError('zero')\n    return a / b"
        )

        val prompt = PromptBuilder().build(context)

        assertTrue(prompt.contains("Return plain Python pytest code only"))
        assertTrue(prompt.contains("Function name: divide"))
        assertTrue(prompt.contains("def divide"))
        assertTrue(prompt.contains("import pytest"))
        assertFalse(prompt.contains("```"))
    }

    @Test
    fun `prompt does not invent repository context`() {
        val context = PythonFunctionContext(
            fileName = "service.py",
            relativePath = "service.py",
            language = "Python",
            functionName = "normalize",
            parameters = emptyList(),
            returnAnnotation = null,
            docstring = null,
            containingClass = null,
            imports = emptyList(),
            body = "def normalize(value):\n    return value.strip().lower()"
        )

        val prompt = PromptBuilder().build(context)

        assertTrue(prompt.contains("Use only the function context below"))
        assertFalse(prompt.contains("other files"))
        assertFalse(prompt.contains("whole project"))
    }
}
