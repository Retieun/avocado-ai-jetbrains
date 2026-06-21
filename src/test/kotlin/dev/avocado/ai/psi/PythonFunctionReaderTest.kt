package dev.avocado.ai.psi

import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.jetbrains.python.PythonFileType
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals as junitAssertEquals

class PythonFunctionReaderTest : BasePlatformTestCase() {
    private val reader = PythonFunctionReader()

    fun testReadsDecoratedFunctionWithoutLosingSignature() {
        myFixture.configureByText(
            PythonFileType.INSTANCE,
            """
            import functools

            @functools.lru_cache(maxsize=32)
            def normalize(value: str = "  A  ") -> str:
                <caret>""" + "\"\"\"" + """Normalize text.""" + "\"\"\"" + """
                return value.strip().lower()
            """.trimIndent()
        )

        val context = readContext()

        junitAssertEquals("normalize", context.functionName)
        junitAssertEquals(listOf("value: str = \"  A  \""), context.parameters)
        junitAssertEquals("str", context.returnAnnotation)
        assertTrue(context.body.contains("@functools.lru_cache"))
    }

    fun testReadsAsyncMethodWithContainingClass() {
        myFixture.configureByText(
            PythonFileType.INSTANCE,
            """
            import httpx

            class Client:
                async def fetch(self, url: str, *, timeout: float = 3.0) -> dict:
                    <caret>response = await httpx.get(url, timeout=timeout)
                    return response.json()
            """.trimIndent()
        )

        val context = readContext()

        junitAssertEquals("fetch", context.functionName)
        junitAssertEquals("Client", context.containingClass)
        junitAssertEquals(listOf("self", "url: str", "*, timeout: float = 3.0"), context.parameters)
        junitAssertEquals("dict", context.returnAnnotation)
    }

    fun testReadsMultilineSignatureAndMultilineDocstring() {
        myFixture.configureByText(
            PythonFileType.INSTANCE,
            """
            from pathlib import Path

            def write_report(
                path: Path,
                title: str,
                *,
                overwrite: bool = False,
            ) -> None:
                <caret>""" + "\"\"\"" + """
                Write a report.

                Raises when the file exists and overwrite is false.
                """ + "\"\"\"" + """
                if path.exists() and not overwrite:
                    raise FileExistsError(path)
            """.trimIndent()
        )

        val context = readContext()

        junitAssertEquals("write_report", context.functionName)
        junitAssertEquals(listOf("path: Path", "title: str", "*, overwrite: bool = False"), context.parameters)
        junitAssertEquals("None", context.returnAnnotation)
        assertTrue(context.docstring!!.contains("Write a report."))
        assertTrue(context.docstring!!.contains("Raises when the file exists"))
        junitAssertEquals(listOf("from pathlib import Path"), context.imports)
    }

    private fun readContext() =
        when (val result = reader.read(project, myFixture.editor, myFixture.file)) {
            is ReadResult.Context -> result.context
            is ReadResult.Unsupported -> error(result.message)
        }
}
